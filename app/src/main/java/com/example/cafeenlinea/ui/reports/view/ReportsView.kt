package com.example.cafeenlinea.ui.reports.view

import com.example.cafeenlinea.ui.designsystem.CargaAccion
import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.AppChip

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ProductoMasVendido
import com.example.cafeenlinea.data.remote.ResumenCafeteria
import com.example.cafeenlinea.data.remote.TiemposCafeteria
import com.example.cafeenlinea.data.remote.VentaPorHora
import com.example.cafeenlinea.ui.reports.model.DiaReporte
import com.example.cafeenlinea.ui.reports.model.ReportsUiState
import com.example.cafeenlinea.ui.reports.model.Seccion
import com.example.cafeenlinea.ui.reports.model.barrasPorHora
import com.example.cafeenlinea.ui.reports.model.horaPico
import com.example.cafeenlinea.ui.reports.model.ordenarPorIngresos
import com.example.cafeenlinea.ui.reports.model.totales
import com.example.cafeenlinea.ui.reports.viewmodel.ReportsViewModel
import com.example.cafeenlinea.ui.vendor.view.HourBars
import com.example.cafeenlinea.ui.vendor.view.SectionNote
import com.example.cafeenlinea.ui.vendor.view.Stat
import com.example.cafeenlinea.ui.vendor.view.SummaryCard
import com.example.cafeenlinea.ui.vendor.view.dineroTexto
import com.example.cafeenlinea.ui.vendor.view.horaDelDia
import com.example.cafeenlinea.ui.vendor.view.texto
import java.util.Locale

/**
 * Reportes de ventas del servidor. El dueño ve todas sus cafeterías y el detalle
 * de la que elija; el administrador de escuela, las ventas de las cafeterías de su escuela.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsView(viewModel: ReportsViewModel, title: String, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Espacio.l),
                verticalArrangement = Arrangement.spacedBy(Espacio.l)
            ) {
                SalesCard(uiState.resumen)
                if (uiState.porCafeteria) {
                    CafeteriaSelector(uiState, viewModel::seleccionarCafeteria)
                    PeakHoursCard(uiState, viewModel::seleccionarDia)
                    TopSellersCard(uiState.masVendidos)
                    TimesCard(uiState.tiempos)
                }
            }
        }
    }
}

/** Carga, error o el contenido de una sección. */
@Composable
private fun <T> SeccionContenido(seccion: Seccion<T>, content: @Composable (T) -> Unit) {
    val dato = seccion.dato
    when {
        dato != null -> content(dato)
        seccion.error != null -> SectionNote(seccion.error)
        else -> Box(Modifier.fillMaxWidth().padding(Espacio.s), contentAlignment = Alignment.Center) { CargaAccion(tamano = 32.dp) }
    }
}

@Composable
private fun SalesCard(seccion: Seccion<List<ResumenCafeteria>>) {
    SummaryCard(stringResource(R.string.reports_sales_title)) {
        SeccionContenido(seccion) { resumen ->
            if (resumen.isEmpty()) {
                SectionNote(stringResource(R.string.reports_no_cafeterias))
                return@SeccionContenido
            }
            val total = totales(resumen)
            Row(Modifier.fillMaxWidth()) {
                Stat(stringResource(R.string.vendor_summary_orders), total.pedidos.toString(), Modifier.weight(1f))
                Stat(stringResource(R.string.vendor_summary_delivered), total.entregados.toString(), Modifier.weight(1f))
                Stat(stringResource(R.string.reports_cancelled), total.cancelados.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(Espacio.s))
            total.ingresosPorMoneda.forEach { (moneda, monto) ->
                Text(
                    stringResource(R.string.reports_income_total, dineroTexto(monto, moneda)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            SectionNote(stringResource(R.string.reports_income_note))

            if (resumen.size > 1 || resumen.first().pedidos > 0) {
                Spacer(Modifier.height(Espacio.m))
                val ordenadas = ordenarPorIngresos(resumen)
                val maximo = ordenadas.maxOf { it.ingresos.monto }.takeIf { it > 0 } ?: 1.0
                ordenadas.forEachIndexed { index, cafeteria ->
                    if (index > 0) HorizontalDivider(Modifier.padding(vertical = Espacio.m))
                    CafeteriaSalesRow(cafeteria, (cafeteria.ingresos.monto / maximo).toFloat())
                }
            }
        }
    }
}

@Composable
private fun CafeteriaSalesRow(cafeteria: ResumenCafeteria, fraccion: Float) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                cafeteria.nombreCafeteria,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(cafeteria.ingresos.texto(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(Espacio.xs))
        Bar(fraccion)
        Spacer(Modifier.height(Espacio.xs))
        Text(
            stringResource(
                R.string.reports_cafeteria_line,
                cafeteria.pedidos, cafeteria.entregados, cafeteria.cancelados, cafeteria.ticketPromedio.texto()
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun Bar(fraccion: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.tertiary)
        )
    }
}

@Composable
private fun CafeteriaSelector(uiState: ReportsUiState, onSelect: (String) -> Unit) {
    if (uiState.cafeterias.size < 2) return
    Column {
        SectionNote(stringResource(R.string.reports_choose_cafeteria))
        Spacer(Modifier.height(Espacio.s))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Espacio.s),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            uiState.cafeterias.forEach { cafeteria ->
                AppChip(
                    selected = cafeteria.id == uiState.cafeteriaId,
                    onClick = { onSelect(cafeteria.id) },
                    label = { Text(cafeteria.nombre) }
                )
            }
        }
    }
}

@Composable
private fun PeakHoursCard(uiState: ReportsUiState, onDia: (DiaReporte) -> Unit) {
    SummaryCard(stringResource(R.string.reports_peak_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
            DiaReporte.entries.forEach { dia ->
                AppChip(selected = dia == uiState.dia, onClick = { onDia(dia) }, label = { Text(stringResource(dia.titulo)) })
            }
        }
        Spacer(Modifier.height(Espacio.m))
        SeccionContenido(uiState.horas) { horas -> PeakHoursContent(horas) }
    }
}

@Composable
private fun PeakHoursContent(horas: List<VentaPorHora>) {
    val pico = horaPico(horas)
    if (pico == null) {
        SectionNote(stringResource(R.string.reports_peak_empty))
        return
    }
    Row(Modifier.fillMaxWidth()) {
        Stat(stringResource(R.string.vendor_summary_orders), horas.sumOf { it.pedidos }.toString(), Modifier.weight(1f))
        Stat(stringResource(R.string.reports_pieces), horas.sumOf { it.piezas }.toString(), Modifier.weight(1f))
        Stat(stringResource(R.string.vendor_summary_income), dineroTexto(horas.sumOf { it.ingresos }), Modifier.weight(1.3f))
    }
    Spacer(Modifier.height(Espacio.m))
    Text(
        stringResource(R.string.vendor_summary_peak, horaDelDia(pico.hora), pico.pedidos),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.tertiary
    )
    Spacer(Modifier.height(Espacio.m))
    HourBars(barrasPorHora(horas))
}

@Composable
private fun TopSellersCard(seccion: Seccion<List<ProductoMasVendido>>) {
    SummaryCard(stringResource(R.string.reports_top_title)) {
        SeccionContenido(seccion) { lista ->
            if (lista.isEmpty()) {
                SectionNote(stringResource(R.string.vendor_summary_top_empty))
                return@SeccionContenido
            }
            val top = lista.take(10)
            val maximo = top.maxOf { it.unidadesVendidas }.coerceAtLeast(1)
            top.forEachIndexed { index, producto ->
                if (index > 0) Spacer(Modifier.height(Espacio.m))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${index + 1}. ${producto.nombreProducto}",
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(producto.ingresosTotales.texto(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(Espacio.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Bar(producto.unidadesVendidas.toFloat() / maximo) }
                    Spacer(Modifier.width(Espacio.s))
                    Text(
                        stringResource(R.string.vendor_summary_units, producto.unidadesVendidas),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(Espacio.s))
            SectionNote(stringResource(R.string.reports_top_note))
        }
    }
}

@Composable
private fun TimesCard(seccion: Seccion<TiemposCafeteria>) {
    SummaryCard(stringResource(R.string.vendor_summary_times)) {
        SeccionContenido(seccion) { tiempos ->
            if (tiempos.pedidosMedidos == 0) {
                SectionNote(stringResource(R.string.vendor_summary_no_data))
                return@SeccionContenido
            }
            Row(Modifier.fillMaxWidth()) {
                Stat(stringResource(R.string.vendor_summary_prep), minutos(tiempos.promedioPreparacionMin), Modifier.weight(1f))
                Stat(stringResource(R.string.vendor_summary_total_time), minutos(tiempos.promedioTotalMin), Modifier.weight(1f))
            }
            Spacer(Modifier.height(Espacio.s))
            SectionNote(stringResource(R.string.vendor_summary_measured, tiempos.pedidosMedidos))
        }
    }
}

@Composable
private fun minutos(valor: Double?): String =
    if (valor == null) "—"
    else stringResource(R.string.vendor_summary_minutes, String.format(Locale.getDefault(), "%.0f", valor))
