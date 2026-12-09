package com.example.cafeenlinea.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.cafeenlinea.MainActivity
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Recibe los push del servidor:
 * - al comprador cuando su pedido cambia de estado (PEDIDO_ESTADO),
 * - al vendedor y al dueño cuando entra un pedido (PEDIDO_NUEVO) y para recordarles
 *   un pedido sin aceptar o uno programado que ya casi hay que empezar (RECORDATORIO_COCINA).
 *
 * Con la app cerrada, Android muestra la notificación solo (usa el canal
 * [CHANNEL_ID] que indica el servidor). Con la app abierta llega aquí: se muestra
 * igual y además se avisa a las pantallas para que se actualicen al momento.
 */
class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCM_SERVICE"
        const val CHANNEL_ID = "pedidos_channel"

        /** Extras del Intent con el que se abre la app al tocar la notificación. */
        const val EXTRA_TIPO = "tipo"
        const val EXTRA_PEDIDO_ID = "pedidoId"

        /** Crea el canal (Android 8+). Se llama al iniciar la app para que exista antes del primer push. */
        fun crearCanal(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Nuevo token de FCM")
        // Si hay sesión guardada, el token nuevo se registra con ella
        val session = SessionPreferences(this)
        if (ApiClient.token == null && session.isLoggedIn()) ApiClient.token = session.accessToken()
        PushTokenManager.registrar(this, token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val datos = remoteMessage.data
        val tipo = datos["tipo"] ?: TipoPush.PEDIDO_ESTADO
        val titulo = remoteMessage.notification?.title ?: datos["title"]
            ?: getString(R.string.notification_order_update_title)
        val mensaje = remoteMessage.notification?.body ?: datos["body"]
            ?: getString(R.string.notification_order_update_body)

        // Las pantallas abiertas se actualizan sin esperar
        PushEvents.emitir(PushEvento(tipo, datos["pedidoId"], datos["estado"]))
        mostrarNotificacion(titulo, mensaje, tipo, datos["pedidoId"])
    }

    private fun mostrarNotificacion(titulo: String, mensaje: String, tipo: String, pedidoId: String?) {
        crearCanal(this)
        val abrirApp = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TIPO, tipo)
            putExtra(EXTRA_PEDIDO_ID, pedidoId)
        }
        // Un id por pedido: un aviso nuevo del mismo pedido reemplaza al anterior
        val idNotificacion = (pedidoId ?: System.currentTimeMillis().toString()).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this, idNotificacion, abrirApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(idNotificacion, notification)
    }
}
