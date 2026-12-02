package com.example.cafeenlinea.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.data.remote.mensajeDeError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Escuelas de la plataforma. Suspender una escuela deja a sus alumnos sin poder
 * registrarse ni pedir (por eso se confirma); reactivarla no pregunta.
 */
class EscuelasAdminViewModel(private val repo: PlataformaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(EscuelasUiState())
    val uiState: StateFlow<EscuelasUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() = fetch(refrescando = false)
    fun refresh() = fetch(refrescando = true)

    fun onBusquedaChanged(texto: String) = _uiState.update { it.copy(busqueda = texto) }
    fun clearMensaje() = _uiState.update { it.copy(mensaje = null) }
    fun clearError() = _uiState.update { it.copy(error = null) }

    /** El interruptor de la escuela. */
    fun alternar(escuela: Escuela) {
        if (escuela.id in _uiState.value.enProceso) return
        if (escuela.estaActiva) {
            _uiState.update { it.copy(porSuspender = escuela) }
        } else {
            cambiar(escuela, activa = true)
        }
    }

    fun confirmarSuspension() {
        val escuela = _uiState.value.porSuspender ?: return
        _uiState.update { it.copy(porSuspender = null) }
        cambiar(escuela, activa = false)
    }

    fun descartarSuspension() = _uiState.update { it.copy(porSuspender = null) }

    private fun cambiar(escuela: Escuela, activa: Boolean) {
        _uiState.update { it.copy(enProceso = it.enProceso + escuela.id, error = null) }
        viewModelScope.launch {
            try {
                val actualizada = repo.cambiarEstadoEscuela(escuela.id, activa)
                _uiState.update { s ->
                    s.copy(
                        // El servidor puede no mandar las cafeterías: se conservan las que ya había
                        escuelas = s.escuelas.map {
                            if (it.id == escuela.id) actualizada.copy(cafeterias = actualizada.cafeterias ?: it.cafeterias) else it
                        },
                        enProceso = s.enProceso - escuela.id,
                        mensaje = if (activa) R.string.admin_school_msg_activated else R.string.admin_school_msg_suspended
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(enProceso = it.enProceso - escuela.id, error = mensajeDeError(e, "guardar el cambio"))
                }
            }
        }
    }

    private fun fetch(refrescando: Boolean) {
        val actual = _uiState.value
        if (actual.isLoading || actual.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                if (refrescando) it.copy(isRefreshing = true, error = null) else it.copy(isLoading = true, error = null)
            }
            try {
                val escuelas = repo.escuelas()
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, loaded = true, escuelas = escuelas) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, error = mensajeDeError(e, "cargar las escuelas"))
                }
            }
        }
    }
}

/** Catálogo de monedas: se ven todas y se agregan nuevas (código ISO de 3 letras). */
class MonedasAdminViewModel(private val repo: PlataformaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MonedasUiState())
    val uiState: StateFlow<MonedasUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() = fetch(refrescando = false)
    fun refresh() = fetch(refrescando = true)

    fun clearMensaje() = _uiState.update { it.copy(mensaje = null) }
    fun clearError() = _uiState.update { it.copy(error = null) }

    fun abrirFormulario() = _uiState.update { it.copy(form = MonedaForm()) }
    fun cerrarFormulario() = _uiState.update { if (it.form?.guardando == true) it else it.copy(form = null) }

    /** Cada cambio del formulario limpia el error de ese campo. */
    fun actualizarForm(cambio: (MonedaForm) -> MonedaForm) = _uiState.update { s ->
        val form = s.form ?: return@update s
        val nuevo = cambio(form)
        s.copy(
            form = nuevo.copy(
                codigoError = if (nuevo.codigo != form.codigo) null else nuevo.codigoError,
                nombreError = if (nuevo.nombre != form.nombre) null else nuevo.nombreError,
                simboloError = if (nuevo.simbolo != form.simbolo) null else nuevo.simboloError,
                decimalesError = if (nuevo.decimales != form.decimales) null else nuevo.decimalesError,
                error = null
            )
        )
    }

    fun guardar() {
        val state = _uiState.value
        val form = state.form ?: return
        if (form.guardando) return
        val (validado, ok) = form.validado(state.monedas)
        if (!ok) {
            _uiState.update { it.copy(form = validado) }
            return
        }
        _uiState.update { it.copy(form = validado.copy(guardando = true, error = null)) }
        viewModelScope.launch {
            try {
                val moneda = repo.registrarMoneda(
                    validado.codigo, validado.nombre.trim(), validado.simbolo.trim(), validado.decimales.trim().toInt()
                )
                _uiState.update { s ->
                    s.copy(
                        monedas = (s.monedas + moneda).sortedBy { it.codigo },
                        form = null,
                        mensaje = R.string.admin_currency_msg_added
                    )
                }
            } catch (e: Exception) {
                _uiState.update { s ->
                    s.copy(form = s.form?.copy(guardando = false, error = mensajeDeError(e, "guardar la moneda")))
                }
            }
        }
    }

    private fun fetch(refrescando: Boolean) {
        val actual = _uiState.value
        if (actual.isLoading || actual.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                if (refrescando) it.copy(isRefreshing = true, error = null) else it.copy(isLoading = true, error = null)
            }
            try {
                val monedas = repo.monedas().sortedBy { it.codigo }
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, loaded = true, monedas = monedas) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, error = mensajeDeError(e, "cargar las monedas"))
                }
            }
        }
    }
}
