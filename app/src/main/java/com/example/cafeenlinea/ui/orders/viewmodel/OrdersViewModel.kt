package com.example.cafeenlinea.ui.orders.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.orders.model.OrdersUiState
import com.example.cafeenlinea.ui.orders.model.FiltroPedidos
import com.example.cafeenlinea.ui.orders.model.sePuedeCancelar
import com.example.cafeenlinea.ui.orders.model.separarPedidos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel del tab de Pedidos: pide al servidor los pedidos del usuario, los
 * separa en "en curso" e "historial" y permite cancelar los que siguen pendientes.
 *
 * @param usuarioId Devuelve el id del usuario de la sesión.
 * @param cancelarPedido Cancela un pedido por id (en la app, ApiClient::cancelarPedido).
 * @param cargarPedidos Pide los pedidos de un usuario (en la app, ApiClient::pedidosDelUsuario).
 *   Va al final para poder pasarlo como lambda.
 */
class OrdersViewModel(
    private val usuarioId: () -> String?,
    private val cancelarPedido: suspend (String) -> Pedido = { error("Sin cancelación") },
    private val cargarPedidos: suspend (String) -> List<Pedido>
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Carga con la animación de pantalla completa (primera vez o "Reintentar"). */
    fun load() = fetch(Modo.COMPLETA)

    /** Deslizar hacia abajo: mantiene la lista visible mientras actualiza. */
    fun refresh() = fetch(Modo.DESLIZAR)

    /**
     * Actualización automática mientras el tab está abierto. Solo pregunta si hay
     * pedidos en curso, y no muestra animación ni errores (lo intenta en la siguiente vuelta).
     */
    fun refreshSilently() {
        if (_uiState.value.enCurso.isEmpty()) return
        fetch(Modo.SILENCIOSA)
    }

    /** Llegó un push de un pedido: se actualiza aunque no hubiera pedidos en curso. */
    fun onPushRecibido() = fetch(Modo.SILENCIOSA)

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun onFiltro(filtro: FiltroPedidos) = _uiState.update { it.copy(filtro = filtro) }

    fun clearMensaje() {
        _uiState.update { it.copy(mensaje = null) }
    }

    /** Abre la confirmación de "¿Cancelar pedido?". */
    fun pedirCancelacion(pedido: Pedido) {
        if (!pedido.sePuedeCancelar() || pedido.id in _uiState.value.cancelando) return
        _uiState.update { it.copy(porCancelar = pedido) }
    }

    fun descartarCancelacion() {
        _uiState.update { it.copy(porCancelar = null) }
    }

    /** Cancela el pedido confirmado. Si sale bien, pasa al historial como cancelado. */
    fun confirmarCancelacion() {
        val pedido = _uiState.value.porCancelar ?: return
        _uiState.update { it.copy(porCancelar = null, cancelando = it.cancelando + pedido.id, error = null) }
        viewModelScope.launch {
            try {
                val cancelado = cancelarPedido(pedido.id)
                _uiState.update { s ->
                    val todos = (s.enCurso + s.historial).map { if (it.id == cancelado.id) cancelado else it }
                    val (enCurso, historial) = separarPedidos(todos)
                    s.copy(
                        enCurso = enCurso,
                        historial = historial,
                        cancelando = s.cancelando - pedido.id,
                        mensaje = R.string.orders_msg_cancelled
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cancelando = it.cancelando - pedido.id, error = mensajeDeError(e, "cancelar tu pedido"))
                }
                // Quizá la cafetería ya lo aceptó: se trae el estado real
                fetch(Modo.SILENCIOSA)
            }
        }
    }

    private enum class Modo { COMPLETA, DESLIZAR, SILENCIOSA }

    private fun fetch(modo: Modo) {
        val actual = _uiState.value
        if (actual.isLoading || actual.isRefreshing) return

        val id = usuarioId()
        if (id.isNullOrBlank()) {
            _uiState.update {
                it.copy(error = "No encontramos tu sesión. Cierra sesión e inicia de nuevo.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                when (modo) {
                    Modo.COMPLETA -> it.copy(isLoading = true, error = null)
                    Modo.DESLIZAR -> it.copy(isRefreshing = true, error = null)
                    Modo.SILENCIOSA -> it
                }
            }
            try {
                val (enCurso, historial) = separarPedidos(cargarPedidos(id))
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        enCurso = enCurso,
                        historial = historial,
                        loaded = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = if (modo == Modo.SILENCIOSA) it.error
                        else mensajeDeError(e, "cargar tus pedidos")
                    )
                }
            }
        }
    }
}
