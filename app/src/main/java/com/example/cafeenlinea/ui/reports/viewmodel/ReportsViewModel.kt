package com.example.cafeenlinea.ui.reports.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.data.remote.ResumenCafeteria
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.reports.model.CafeteriaOpcion
import com.example.cafeenlinea.ui.reports.model.DiaReporte
import com.example.cafeenlinea.ui.reports.model.ReportesCafeteriaRepository
import com.example.cafeenlinea.ui.reports.model.ReportsUiState
import com.example.cafeenlinea.ui.reports.model.Seccion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Reportes de ventas que calcula el servidor:
 * - Dueño: ventas de cada cafetería de su negocio y, de la que elija, horas pico
 *   (por día), lo más vendido y los tiempos de preparación y entrega.
 * - Administrador de escuela: solo las ventas de cada cafetería de su escuela.
 *
 * Cada sección carga por separado: si una falla (ej. el servidor de métricas no
 * responde) las demás se siguen viendo.
 *
 * @param cargarResumen resumenNegocio o resumenEscuela.
 * @param reportesCafeteria null si el rol no ve reportes por cafetería.
 */
class ReportsViewModel(
    private val cargarResumen: suspend () -> List<ResumenCafeteria>,
    cafeterias: List<CafeteriaOpcion> = emptyList(),
    cafeteriaInicial: String? = null,
    private val reportesCafeteria: ReportesCafeteriaRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ReportsUiState(
            cafeterias = if (reportesCafeteria != null) cafeterias else emptyList(),
            cafeteriaId = cafeteriaInicial?.takeIf { id -> cafeterias.any { it.id == id } } ?: cafeterias.firstOrNull()?.id
        )
    )
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    private var cargaCafeteria: Job? = null
    private var cargaHoras: Job? = null

    init {
        cargarTodo()
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            coroutineScope {
                launch { cargarResumenSeccion() }
                launch { cargarDeCafeteria() }
            }
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun seleccionarCafeteria(id: String) {
        if (id == _uiState.value.cafeteriaId) return
        // Los datos de la cafetería anterior no se quedan en pantalla mientras carga la nueva
        _uiState.update {
            it.copy(cafeteriaId = id, horas = Seccion(cargando = true), masVendidos = Seccion(cargando = true), tiempos = Seccion(cargando = true))
        }
        cargaHoras?.cancel()
        cargaCafeteria?.cancel()
        cargaCafeteria = viewModelScope.launch { cargarDeCafeteria() }
    }

    fun seleccionarDia(dia: DiaReporte) {
        if (dia == _uiState.value.dia) return
        _uiState.update { it.copy(dia = dia) }
        val id = _uiState.value.cafeteriaId ?: return
        cargaHoras?.cancel()
        cargaHoras = viewModelScope.launch { cargarHoras(id) }
    }

    private fun cargarTodo() {
        viewModelScope.launch { cargarResumenSeccion() }
        cargaCafeteria = viewModelScope.launch { cargarDeCafeteria() }
    }

    private suspend fun cargarResumenSeccion() {
        _uiState.update { it.copy(resumen = it.resumen.copy(cargando = true, error = null)) }
        val seccion = intentar("cargar las ventas") { cargarResumen() }
        _uiState.update { it.copy(resumen = seccion) }
    }

    private suspend fun cargarDeCafeteria() {
        val repo = reportesCafeteria ?: return
        val id = _uiState.value.cafeteriaId ?: return
        _uiState.update {
            it.copy(
                masVendidos = it.masVendidos.copy(cargando = true, error = null),
                tiempos = it.tiempos.copy(cargando = true, error = null)
            )
        }
        coroutineScope {
            val horas = async { cargarHoras(id) }
            val masVendidos = async { intentar("cargar lo más vendido") { repo.masVendidos(id) } }
            val tiempos = async { intentar("cargar los tiempos") { repo.tiempos(id) } }
            val mv = masVendidos.await()
            val t = tiempos.await()
            horas.await()
            // Si mientras tanto eligió otra cafetería, esto ya no se muestra
            if (_uiState.value.cafeteriaId == id) {
                _uiState.update { it.copy(masVendidos = mv, tiempos = t) }
            }
        }
    }

    private suspend fun cargarHoras(cafeteriaId: String) {
        val repo = reportesCafeteria ?: return
        val dia = _uiState.value.dia
        _uiState.update { it.copy(horas = it.horas.copy(cargando = true, error = null)) }
        val seccion = intentar("cargar las horas pico") { repo.horasPico(cafeteriaId, dia.parametro()) }
        if (_uiState.value.cafeteriaId == cafeteriaId && _uiState.value.dia == dia) {
            _uiState.update { it.copy(horas = seccion) }
        }
    }

    private suspend fun <T> intentar(accion: String, llamada: suspend () -> T): Seccion<T> =
        try {
            Seccion(dato = llamada())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Seccion(error = mensajeDeError(e, accion))
        }
}
