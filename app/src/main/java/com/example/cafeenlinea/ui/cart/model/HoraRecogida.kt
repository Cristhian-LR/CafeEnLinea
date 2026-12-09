package com.example.cafeenlinea.ui.cart.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Milisegundos a fecha ISO en UTC, como la espera el servidor ("2026-12-01T18:00:00.000Z"). */
fun millisAIso(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))

/**
 * La hora del reloj que eligió el alumno ([hora]:[minuto] de hoy) en milisegundos.
 * null si esa hora de hoy ya pasó: los pedidos se programan para el mismo día.
 */
fun horaDeHoy(
    hora: Int,
    minuto: Int,
    ahora: Long = System.currentTimeMillis(),
    zona: TimeZone = TimeZone.getDefault()
): Long? {
    val calendario = Calendar.getInstance(zona).apply {
        timeInMillis = ahora
        set(Calendar.HOUR_OF_DAY, hora)
        set(Calendar.MINUTE, minuto)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendario.timeInMillis.takeIf { it > ahora }
}
