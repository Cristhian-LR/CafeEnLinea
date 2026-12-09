package com.example.cafeenlinea.fcm

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tipos de push que manda el servidor (campo "tipo" de los datos). */
object TipoPush {
    /** Al comprador: su pedido cambió de estado. */
    const val PEDIDO_ESTADO = "PEDIDO_ESTADO"

    /** Al vendedor y al dueño: entró un pedido a su cafetería. */
    const val PEDIDO_NUEVO = "PEDIDO_NUEVO"

    /** Al vendedor y al dueño: un pedido sigue sin aceptar o ya casi hay que empezar uno programado. */
    const val RECORDATORIO_COCINA = "RECORDATORIO_COCINA"
}

data class PushEvento(val tipo: String, val pedidoId: String?, val estado: String?)

/**
 * Conecta el servicio de Firebase con las pantallas:
 * - [eventos]: llegó un push con la app abierta; las listas se actualizan al momento
 *   en vez de esperar a su actualización automática.
 * - [abrirDesdeNotificacion]: el usuario tocó una notificación; la pantalla principal
 *   abre la pestaña de pedidos y lo marca como atendido.
 */
object PushEvents {
    private val _eventos = MutableSharedFlow<PushEvento>(extraBufferCapacity = 16)
    val eventos: SharedFlow<PushEvento> = _eventos.asSharedFlow()

    private val _abrirDesdeNotificacion = MutableStateFlow<String?>(null)
    val abrirDesdeNotificacion: StateFlow<String?> = _abrirDesdeNotificacion.asStateFlow()

    fun emitir(evento: PushEvento) {
        _eventos.tryEmit(evento)
    }

    fun notificacionTocada(tipo: String) {
        _abrirDesdeNotificacion.value = tipo
    }

    fun consumirNotificacionTocada() {
        _abrirDesdeNotificacion.value = null
    }
}
