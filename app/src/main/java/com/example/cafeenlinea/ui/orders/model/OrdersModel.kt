package com.example.cafeenlinea.ui.orders.model

import androidx.annotation.StringRes
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.ui.vendor.model.isoAMillis

/**
 * Estados del pedido según el catálogo del servidor:
 * PENDIENTE -> ACEPTADO -> EN_PREPARACION -> LISTO -> ENTREGADO, y CANCELADO.
 * [paso] sirve para dibujar el avance: 1 = recibido ... 5 = entregado (0 = no aplica).
 */
enum class OrderStatus(val clave: String, @StringRes val etiqueta: Int, val paso: Int, val enCurso: Boolean) {
    PENDIENTE("PENDIENTE", R.string.order_status_pending, 1, true),
    ACEPTADO("ACEPTADO", R.string.order_status_accepted, 2, true),
    EN_PREPARACION("EN_PREPARACION", R.string.order_status_preparing, 3, true),
    LISTO("LISTO", R.string.order_status_ready, 4, true),
    ENTREGADO("ENTREGADO", R.string.order_status_delivered, 5, false),
    CANCELADO("CANCELADO", R.string.order_status_cancelled, 0, false),

    /** Un estado que la app todavía no conoce. Se muestra en el historial con su clave. */
    DESCONOCIDO("", 0, 0, false);

    companion object {
        /** Pasos de la barra de avance (sin contar CANCELADO). */
        const val TOTAL_PASOS = 5

        fun from(clave: String): OrderStatus =
            entries.firstOrNull { it != DESCONOCIDO && it.clave.equals(clave.trim(), ignoreCase = true) }
                ?: DESCONOCIDO
    }
}

/** El servidor solo deja cancelar mientras la cafetería no lo acepta. */
fun Pedido.sePuedeCancelar(): Boolean = OrderStatus.from(estado) == OrderStatus.PENDIENTE

/** El código se muestra mientras el pedido sigue vivo (al entregarlo o cancelarlo ya no sirve). */
fun Pedido.codigoVisible(): String? =
    codigoRecogida?.takeIf { it.isNotBlank() && OrderStatus.from(estado).enCurso }

/** Pedidos antes que el tuyo en la cocina (posición 1 = eres el siguiente = 0 antes). */
fun Pedido.pedidosAntes(): Int? =
    posicionEnCola?.takeIf { it >= 1 && OrderStatus.from(estado).enCurso }?.minus(1)

/** Número corto para mostrar: los últimos 6 caracteres del id, ej. "#3F9A1C". */
fun Pedido.numeroCorto(): String = "#" + id.takeLast(6).uppercase()

/** Fecha ISO 8601 del servidor en milisegundos; null si no se puede leer. */
fun isoMillis(iso: String?): Long? = isoAMillis(iso)

/**
 * Fecha de creación. Usa creadoEn si viene; si no, el id de Mongo (ObjectId)
 * empieza con la fecha en segundos (8 dígitos hex). null si no hay forma de saberla.
 */
fun Pedido.creadoEnMillis(): Long? {
    isoMillis(creadoEn)?.let { return it }
    if (id.length != 24 || !id.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return id.substring(0, 8).toLongOrNull(16)?.times(1000)
}

/** Minutos que faltan para la hora de recogida (0 si ya pasó); null sin hora. */
fun Pedido.minutosParaRecoger(ahoraMillis: Long = System.currentTimeMillis()): Long? {
    val hora = isoMillis(horaRecogida) ?: return null
    return ((hora - ahoraMillis).coerceAtLeast(0) + 59_999) / 60_000
}

/** Separa en "en curso" e "historial", los más nuevos primero. */
fun separarPedidos(pedidos: List<Pedido>): Pair<List<Pedido>, List<Pedido>> {
    val ordenados = pedidos.sortedByDescending { it.creadoEnMillis() ?: Long.MIN_VALUE }
    return ordenados.partition { OrderStatus.from(it.estado).enCurso }
}

/** Filtros de "Mis pedidos". */
enum class FiltroPedidos(@StringRes val etiqueta: Int) {
    TODOS(R.string.orders_filter_all),
    EN_PROCESO(R.string.orders_filter_active),
    COMPLETADOS(R.string.orders_filter_completed),
    CANCELADOS(R.string.orders_filter_cancelled)
}

/** Aplica el filtro a las dos secciones (en curso e historial). */
fun filtrarPedidos(
    enCurso: List<Pedido>,
    historial: List<Pedido>,
    filtro: FiltroPedidos
): Pair<List<Pedido>, List<Pedido>> = when (filtro) {
    FiltroPedidos.TODOS -> enCurso to historial
    FiltroPedidos.EN_PROCESO -> enCurso to emptyList()
    FiltroPedidos.COMPLETADOS -> emptyList<Pedido>() to historial.filter { OrderStatus.from(it.estado) == OrderStatus.ENTREGADO }
    FiltroPedidos.CANCELADOS -> emptyList<Pedido>() to historial.filter { OrderStatus.from(it.estado) == OrderStatus.CANCELADO }
}

/** Estado de la pantalla de Pedidos. */
data class OrdersUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val enCurso: List<Pedido> = emptyList(),
    val historial: List<Pedido> = emptyList(),
    /** true después de la primera carga correcta (para no confundir "sin pedidos" con "no ha cargado"). */
    val loaded: Boolean = false,
    /** Pedido que el usuario quiere cancelar (se muestra el diálogo de confirmación). */
    val porCancelar: Pedido? = null,
    /** Pedidos con una cancelación en camino. */
    val cancelando: Set<String> = emptySet(),
    /** Mensaje corto de una acción que salió bien (ej. "Pedido cancelado"). */
    @StringRes val mensaje: Int? = null,
    val filtro: FiltroPedidos = FiltroPedidos.TODOS
) {
    val isEmpty: Boolean get() = enCurso.isEmpty() && historial.isEmpty()

    /** Lo que se ve con el filtro elegido. */
    val visibles: Pair<List<Pedido>, List<Pedido>> get() = filtrarPedidos(enCurso, historial, filtro)
}
