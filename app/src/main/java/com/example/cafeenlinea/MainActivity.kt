package com.example.cafeenlinea

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.fcm.MyFirebaseMessagingService
import com.example.cafeenlinea.fcm.PushEvents
import com.example.cafeenlinea.fcm.SolicitarPermisoFCM
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.example.cafeenlinea.ui.designsystem.cerrarTecladoAlTocarFuera
import com.example.cafeenlinea.ui.navigation.AppNavHost
import com.example.cafeenlinea.ui.theme.CafeEnLineaTheme
import com.example.cafeenlinea.ui.arranque.ArranqueScreen
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Lo más que se espera al servidor en el arranque; después la app sigue igual. */
private const val ESPERA_MAXIMA_ARRANQUE_MS = 3_000L
private const val ESPERA_MINIMA_ARRANQUE_MS = 600L

/**
 * Entry point activity. Hosts [AppNavHost] inside [CafeEnLineaTheme].
 *
 * Extiende [FragmentActivity] (que a su vez extiende ComponentActivity) porque
 * BiometricPrompt necesita un FragmentManager para mostrar su diálogo.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Si hay una sesión guardada, cargamos su token para que ApiClient lo envíe.
        val session = SessionPreferences(this)
        if (session.isLoggedIn()) ApiClient.token = session.accessToken()

        // El canal tiene que existir antes del primer push para que Android lo use con la app cerrada
        MyFirebaseMessagingService.crearCanal(this)
        if (savedInstanceState == null) revisarNotificacionTocada(intent)

        enableEdgeToEdge()
        setContent {
            CafeEnLineaTheme {
                // Solicita el permiso POST_NOTIFICATIONS en Android 13+
                SolicitarPermisoFCM()

                // Arranque: logo con barra mientras se despierta el servidor (máx. 3 s)
                var listo by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (listo) return@LaunchedEffect
                    val inicio = System.currentTimeMillis()
                    withTimeoutOrNull(ESPERA_MAXIMA_ARRANQUE_MS) { ApiClient.despertarServidor() }
                    // Un mínimo para que la barra no parpadee si el servidor ya estaba despierto
                    val transcurrido = System.currentTimeMillis() - inicio
                    if (transcurrido < ESPERA_MINIMA_ARRANQUE_MS) delay(ESPERA_MINIMA_ARRANQUE_MS - transcurrido)
                    listo = true
                }
                Crossfade(targetState = listo, label = "arranque") { yaListo ->
                    if (!yaListo) {
                        ArranqueScreen()
                    } else {
                        // Tocar fuera de un campo cierra el teclado en toda la app
                        Box(Modifier.fillMaxSize().cerrarTecladoAlTocarFuera()) {
                            AppNavHost()
                        }
                    }
                }
            }
        }
    }

    /** La app ya estaba abierta y se tocó una notificación. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        revisarNotificacionTocada(intent)
    }

    /**
     * Las notificaciones (las que muestra la app y las que muestra Android con la
     * app cerrada) traen el "tipo" del push en los extras: se abre la pestaña de pedidos.
     */
    private fun revisarNotificacionTocada(intent: Intent?) {
        val tipo = intent?.getStringExtra(MyFirebaseMessagingService.EXTRA_TIPO) ?: return
        PushEvents.notificacionTocada(tipo)
        intent.removeExtra(MyFirebaseMessagingService.EXTRA_TIPO)
    }
}
