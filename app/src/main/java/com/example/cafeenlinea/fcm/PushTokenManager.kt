package com.example.cafeenlinea.fcm

import android.content.Context
import android.util.Log
import com.example.cafeenlinea.common.preferences.AppPreferences
import com.example.cafeenlinea.data.remote.ApiClient
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val TAG = "FCM_TOKEN"
private const val KEY_FCM_TOKEN = "fcm_token"

/**
 * Registra el token de FCM de este teléfono en el servidor para que le lleguen
 * los push de la cuenta con sesión iniciada. Todo es "best-effort": si falla
 * (sin internet, servidor sin la función todavía), la app sigue funcionando y
 * los avisos se ven en la lista de notificaciones.
 */
object PushTokenManager {

    /** Vive todo el proceso: el registro no se corta al cambiar de pantalla. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Lo llama la app al entrar con sesión y cada vez que Firebase da un token nuevo. */
    fun registrar(context: Context, tokenNuevo: String? = null) {
        val prefs = AppPreferences(context.applicationContext)
        scope.launch {
            val token = tokenNuevo ?: obtenerToken() ?: return@launch
            prefs.putString(KEY_FCM_TOKEN, token)
            if (ApiClient.token == null) return@launch // sin sesión: se registra al iniciarla
            try {
                ApiClient.registrarDispositivo(token)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo registrar el token en el servidor: ${e.message}")
            }
        }
    }

    /**
     * Antes del logout: el servidor deja de mandar push de esta cuenta a este
     * teléfono. Se llama mientras ApiClient todavía tiene el token de la sesión.
     */
    suspend fun quitar(context: Context) {
        val token = AppPreferences(context.applicationContext).getString(KEY_FCM_TOKEN) ?: return
        try {
            ApiClient.quitarDispositivo(token)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo quitar el token del servidor: ${e.message}")
        }
    }

    private suspend fun obtenerToken(): String? = suspendCancellableCoroutine { cont ->
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!cont.isActive) return@addOnCompleteListener
                if (task.isSuccessful) {
                    cont.resume(task.result)
                } else {
                    Log.w(TAG, "Error al obtener el token", task.exception)
                    cont.resume(null)
                }
            }
        } catch (e: IllegalStateException) {
            // Firebase no está inicializado (ej. en pruebas)
            cont.resume(null)
        }
    }
}
