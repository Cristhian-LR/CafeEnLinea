package com.example.cafeenlinea.ui.notifications.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.data.remote.Notificacion
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.notifications.model.NotificationsUiState
import com.example.cafeenlinea.ui.notifications.model.masReciente
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Avisos de los pedidos del comprador (misNotificaciones). Lleva la cuenta de
 * los no leídos para la campanita de la pestaña Pedidos.
 *
 * @param cargar Pide los avisos al servidor (en la app, ApiClient::misNotificaciones).
 * @param leerUltimaVista Hasta dónde vio la lista (millis), guardado en el teléfono.
 * @param guardarUltimaVista Guarda hasta dónde la vio.
 */
class NotificationsViewModel(
    private val cargar: suspend () -> List<Notificacion>,
    private val leerUltimaVista: () -> Long,
    private val guardarUltimaVista: (Long) -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState(ultimaVistaMillis = leerUltimaVista()))
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() = fetch(refrescando = false)
    fun refresh() = fetch(refrescando = true)

    /** Al abrir la lista: lo que hay ya cuenta como leído (la campanita se limpia). */
    fun marcarLeidas() {
        val reciente = masReciente(_uiState.value.avisos) ?: return
        if (reciente <= _uiState.value.ultimaVistaMillis) return
        guardarUltimaVista(reciente)
        _uiState.update { it.copy(ultimaVistaMillis = reciente) }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    private fun fetch(refrescando: Boolean) {
        val actual = _uiState.value
        if (actual.isLoading || actual.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                if (refrescando) it.copy(isRefreshing = true, error = null) else it.copy(isLoading = true, error = null)
            }
            try {
                val avisos = cargar()
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, loaded = true, avisos = avisos) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, error = mensajeDeError(e, "cargar tus avisos"))
                }
            }
        }
    }
}
