package com.example.cafeenlinea.ui.notifications.model

import com.example.cafeenlinea.data.remote.Notificacion
import com.example.cafeenlinea.ui.orders.model.isoMillis

/** Avisos más nuevos que la última vez que el usuario abrió la lista. */
fun contarSinLeer(avisos: List<Notificacion>, ultimaVistaMillis: Long): Int =
    avisos.count { (isoMillis(it.fecha) ?: 0L) > ultimaVistaMillis }

/** Fecha del aviso más reciente (para marcar todo como leído); null si no hay avisos. */
fun masReciente(avisos: List<Notificacion>): Long? = avisos.mapNotNull { isoMillis(it.fecha) }.maxOrNull()

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val avisos: List<Notificacion> = emptyList(),
    /** Hasta dónde vio la lista el usuario (millis); lo más nuevo se resalta. */
    val ultimaVistaMillis: Long = 0L
) {
    val sinLeer: Int get() = contarSinLeer(avisos, ultimaVistaMillis)

    fun esNuevo(aviso: Notificacion): Boolean = (isoMillis(aviso.fecha) ?: 0L) > ultimaVistaMillis
}
