package com.example.cafeenlinea.ui.reports.model

import androidx.annotation.StringRes
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.ProductoMasVendido
import com.example.cafeenlinea.data.remote.ResumenCafeteria
import com.example.cafeenlinea.data.remote.TiemposCafeteria
import com.example.cafeenlinea.data.remote.VentaPorHora
import com.example.cafeenlinea.ui.vendor.model.PedidosPorHora
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Reportes de UNA cafetería (permiso REPORTE_VENTAS_LEER: el dueño). */
interface ReportesCafeteriaRepository {
    suspend fun tiempos(cafeteriaId: String): TiemposCafeteria
    suspend fun horasPico(cafeteriaId: String, dia: String?): List<VentaPorHora>
    suspend fun masVendidos(cafeteriaId: String): List<ProductoMasVendido>
}

object ApiReportesCafeteria : ReportesCafeteriaRepository {
    override suspend fun tiempos(cafeteriaId: String) = ApiClient.tiemposCafeteria(cafeteriaId)
    override suspend fun horasPico(cafeteriaId: String, dia: String?) = ApiClient.horasPico(cafeteriaId, dia)
    override suspend fun masVendidos(cafeteriaId: String) = ApiClient.productosMasVendidos(cafeteriaId)
}

/** Una parte del reporte: cada una carga y falla por su cuenta. */
data class Seccion<T>(val cargando: Boolean = false, val dato: T? = null, val error: String? = null)

enum class DiaReporte(@StringRes val titulo: Int) {
    HOY(R.string.reports_today),
    AYER(R.string.reports_yesterday);

    /** null = hoy (el servidor usa la fecha de la escuela); ayer como AAAA-MM-DD. */
    fun parametro(ahora: Calendar = Calendar.getInstance()): String? = when (this) {
        HOY -> null
        AYER -> {
            val ayer = (ahora.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ayer.timeZone }.format(ayer.time)
        }
    }
}

/** Cafetería que se puede elegir en los reportes. */
data class CafeteriaOpcion(val id: String, val nombre: String)

/** Suma de todas las cafeterías. Los ingresos se separan por moneda (no se mezclan). */
data class TotalesVentas(
    val pedidos: Int,
    val entregados: Int,
    val cancelados: Int,
    val ingresosPorMoneda: Map<String, Double>
)

fun totales(resumen: List<ResumenCafeteria>): TotalesVentas = TotalesVentas(
    pedidos = resumen.sumOf { it.pedidos },
    entregados = resumen.sumOf { it.entregados },
    cancelados = resumen.sumOf { it.cancelados },
    ingresosPorMoneda = resumen.groupBy { it.ingresos.moneda }
        .mapValues { (_, lista) -> lista.sumOf { it.ingresos.monto } }
        .toSortedMap()
)

/** Cafeterías ordenadas de la que más vende a la que menos. */
fun ordenarPorIngresos(resumen: List<ResumenCafeteria>): List<ResumenCafeteria> =
    resumen.sortedWith(compareByDescending<ResumenCafeteria> { it.ingresos.monto }.thenByDescending { it.pedidos })

/** Horas con datos, rellenando con 0 las de en medio, para la gráfica. */
fun barrasPorHora(horas: List<VentaPorHora>): List<PedidosPorHora> {
    val conDatos = horas.filter { it.pedidos > 0 || it.entregados > 0 }
    if (conDatos.isEmpty()) return emptyList()
    val porHora = horas.associate { it.hora to it.pedidos }
    return (conDatos.minOf { it.hora }..conDatos.maxOf { it.hora }).map { PedidosPorHora(it, porHora[it] ?: 0) }
}

fun horaPico(horas: List<VentaPorHora>): VentaPorHora? =
    horas.filter { it.pedidos > 0 }.maxWithOrNull(compareBy<VentaPorHora> { it.pedidos }.thenBy { it.ingresos })

data class ReportsUiState(
    val resumen: Seccion<List<ResumenCafeteria>> = Seccion(),
    /** Vacío si no hay reportes por cafetería (administrador de escuela). */
    val cafeterias: List<CafeteriaOpcion> = emptyList(),
    val cafeteriaId: String? = null,
    val dia: DiaReporte = DiaReporte.HOY,
    val horas: Seccion<List<VentaPorHora>> = Seccion(),
    val masVendidos: Seccion<List<ProductoMasVendido>> = Seccion(),
    val tiempos: Seccion<TiemposCafeteria> = Seccion(),
    val isRefreshing: Boolean = false
) {
    val porCafeteria: Boolean get() = cafeterias.isNotEmpty()
}
