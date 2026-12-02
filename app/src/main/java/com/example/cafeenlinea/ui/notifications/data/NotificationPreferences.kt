package com.example.cafeenlinea.ui.notifications.data

import android.content.Context
import com.example.cafeenlinea.common.preferences.AppPreferences

private const val KEY_ULTIMA_VISTA = "avisos_ultima_vista_"

/** Hasta dónde vio cada usuario su lista de avisos (para la campanita de no leídos). */
class NotificationPreferences(context: Context, private val usuarioId: String?) {

    private val prefs = AppPreferences(context.applicationContext)
    private val clave get() = KEY_ULTIMA_VISTA + (usuarioId ?: "anonimo")

    fun ultimaVista(): Long = prefs.getString(clave)?.toLongOrNull() ?: 0L

    fun guardarUltimaVista(millis: Long) {
        prefs.putString(clave, millis.toString())
    }
}
