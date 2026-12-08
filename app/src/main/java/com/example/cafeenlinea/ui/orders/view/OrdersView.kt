package com.example.cafeenlinea.ui.orders.view

import com.example.cafeenlinea.ui.designsystem.CargaBoton
import com.example.cafeenlinea.ui.designsystem.EsqueletoPedidos
import com.example.cafeenlinea.ui.designsystem.estado

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonSecundario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import com.example.cafeenlinea.ui.designsystem.AppTopBar
import com.example.cafeenlinea.ui.designsystem.Formas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.CambioEstado
import com.example.cafeenlinea.data.remote.Dinero
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.ui.orders.model.OrderStatus
import com.example.cafeenlinea.ui.orders.model.FiltroPedidos
import com.example.cafeenlinea.ui.designsystem.AppChip
import com.example.cafeenlinea.ui.orders.model.codigoVisible
import com.example.cafeenlinea.ui.orders.model.creadoEnMillis
import com.example.cafeenlinea.ui.orders.model.isoMillis
import com.example.cafeenlinea.ui.orders.model.minutosParaRecoger
import com.example.cafeenlinea.ui.orders.model.numeroCorto
import com.example.cafeenlinea.ui.orders.model.pedidosAntes
import com.example.cafeenlinea.ui.orders.model.sePuedeCancelar
import com.example.cafeenlinea.ui.orders.viewmodel.OrdersViewModel
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Cada cuánto se actualiza solo el tab mientras hay pedidos en curso. */
private const val AUTO_REFRESH_MS = 15_000L

/**
 * Tab de Pedidos: "En curso" arriba e "Historial" abajo. Cada pedido en curso
 * muestra su código de recogida, la hora estimada y cuántos van antes en la
 * cocina. Los pendientes se pueden cancelar. Se actualiza solo y con push.
 *
 * @param avisosSinLeer Número para la campanita de notificaciones.
 * @param onOpenNotifications Abre la lista de avisos.
 * @param onGoToMenu Lo usa el botón de la pantalla vacía para ir al Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersView(
    viewModel: OrdersViewModel,
    onGoToMenu: () -> Unit,
    avisosSinLeer: Int = 0,
    onOpenNotifications: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Solo corre mientras este tab está en pantalla; al cambiar de tab se detiene.
    LaunchedEffect(Unit) {
        while (true) {
            delay(AUTO_REFRESH_MS)
            viewModel.refreshSilently()
        }
    }

    // Si ya hay pedidos en pantalla, el error va al Snackbar y se conserva la lista
    LaunchedEffect(uiState.error) {
        val mensaje = uiState.error ?: return@LaunchedEffect
        if (uiState.loaded) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.clearError()
        }
    }
    val mensaje = uiState.mensaje?.let { stringResource(it) }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.clearMensaje()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.orders_title)) {
                NotificationsButton(avisosSinLeer, onOpenNotifications)
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading && !uiState.loaded -> EsqueletoPedidos()

                !uiState.loaded && uiState.error != null -> CenteredMessage(
                    title = stringResource(R.string.orders_error_title),
                    body = uiState.error!!,
                    buttonText = stringResource(R.string.action_retry),
                    onClick = viewModel::load,
                    primaryButton = true
                )

                else -> PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.isEmpty) {
                        // LazyColumn para que también se pueda deslizar con la lista vacía
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                CenteredMessage(
                                    title = stringResource(R.string.orders_empty_title),
                                    body = stringResource(R.string.orders_empty_body),
                                    buttonText = stringResource(R.string.orders_go_to_menu),
                                    onClick = onGoToMenu,
                                    modifier = Modifier.padding(top = 96.dp)
                                )
                            }
                        }
                    } else {
                        val (enCurso, historial) = uiState.visibles
                        Column(Modifier.fillMaxSize()) {
                            FiltrosPedidos(uiState.filtro, viewModel::onFiltro)
                            if (enCurso.isEmpty() && historial.isEmpty()) {
                                // Hay pedidos, pero ninguno con este filtro
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    item {
                                        Text(
                                            stringResource(R.string.orders_filter_empty),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(top = 64.dp, start = Espacio.xl, end = Espacio.xl)
                                        )
                                    }
                                }
                            } else {
                                OrdersList(
                                    enCurso = enCurso,
                                    historial = historial,
                                    cancelando = uiState.cancelando,
                                    onCancel = viewModel::pedirCancelacion
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.porCancelar?.let { pedido ->
        AlertDialog(
            onDismissRequest = viewModel::descartarCancelacion,
            title = { Text(stringResource(R.string.orders_cancel_title, pedido.numeroCorto())) },
            text = { Text(stringResource(R.string.orders_cancel_body)) },
            confirmButton = {
                BotonTexto(onClick = viewModel::confirmarCancelacion) {
                    Text(stringResource(R.string.orders_cancel_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                BotonTexto(onClick = viewModel::descartarCancelacion) {
                    Text(stringResource(R.string.orders_cancel_keep))
                }
            }
        )
    }
}

/** Todos, En proceso, Completados y Cancelados. */
@Composable
private fun FiltrosPedidos(elegido: FiltroPedidos, onElegir: (FiltroPedidos) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
        contentPadding = PaddingValues(horizontal = Espacio.l, vertical = Espacio.s)
    ) {
        items(FiltroPedidos.entries) { filtro ->
            AppChip(
                selected = filtro == elegido,
                onClick = { onElegir(filtro) },
                label = { Text(stringResource(filtro.etiqueta)) }
            )
        }
    }
}

@Composable
private fun NotificationsButton(sinLeer: Int, onClick: () -> Unit) {
    val descripcion = if (sinLeer > 0) {
        pluralStringResource(R.plurals.notifications_unread, sinLeer, sinLeer)
    } else {
        stringResource(R.string.notifications_title)
    }
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = descripcion }) {
        if (sinLeer > 0) {
            BadgedBox(badge = { Badge { Text(if (sinLeer > 9) "9+" else sinLeer.toString()) } }) {
                Icon(Icons.Filled.Notifications, contentDescription = null)
            }
        } else {
            Icon(Icons.Filled.Notifications, contentDescription = null)
        }
    }
}

@Composable
private fun OrdersList(
    enCurso: List<Pedido>,
    historial: List<Pedido>,
    cancelando: Set<String>,
    onCancel: (Pedido) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(Espacio.l),
        verticalArrangement = Arrangement.spacedBy(Espacio.m),
        modifier = Modifier.fillMaxSize()
    ) {
        if (enCurso.isNotEmpty()) {
            item(key = "titulo_en_curso") { SectionTitle(stringResource(R.string.orders_section_active)) }
            items(enCurso, key = { "curso_${it.id}" }) {
                OrderCard(it, cancelando = it.id in cancelando, onCancel = { onCancel(it) })
            }
        }
        if (historial.isNotEmpty()) {
            item(key = "titulo_historial") {
                SectionTitle(
                    stringResource(R.string.orders_section_history),
                    Modifier.padding(top = if (enCurso.isNotEmpty()) 12.dp else 0.dp)
                )
            }
            items(historial, key = { "hist_${it.id}" }) { OrderCard(it, cancelando = false, onCancel = {}) }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
private fun OrderCard(pedido: Pedido, cancelando: Boolean, onCancel: () -> Unit) {
    val status = OrderStatus.from(pedido.estado)
    val colors = MaterialTheme.colorScheme
    var verHistorial by rememberSaveable(pedido.id) { mutableStateOf(false) }

    Surface(
        shape = Formas.mediana,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Espacio.l),
            verticalArrangement = Arrangement.spacedBy(Espacio.m)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orders_number, pedido.numeroCorto()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    pedido.creadoEnMillis()?.let { millis ->
                        Text(
                            text = formatDate(millis),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                StatusChip(status = status, clave = pedido.estado)
            }

            if (status.enCurso) {
                StatusProgress(paso = status.paso)
                PickupInfo(pedido, status)
            }

            HorizontalDivider()

            pedido.items.forEach { item ->
                Text(
                    text = stringResource(R.string.orders_item_line, item.cantidad, item.nombreProducto),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            pedido.notas?.takeIf { it.isNotBlank() }?.let { notas ->
                Text(
                    text = stringResource(R.string.orders_notes, notas),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            pedido.total?.let { total ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.cart_total),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMoney(total),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
            }

            val historial = pedido.historial.orEmpty()
            if (historial.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Formas.pequena)
                        .clickable { verHistorial = !verHistorial }
                        .padding(vertical = Espacio.xs)
                ) {
                    Text(
                        stringResource(if (verHistorial) R.string.orders_hide_timeline else R.string.orders_show_timeline),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        if (verHistorial) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = colors.tertiary
                    )
                }
                if (verHistorial) Timeline(historial)
            }

            if (pedido.sePuedeCancelar()) {
                BotonSecundario(
                    onClick = onCancel,
                    enabled = !cancelando,
                    border = BorderStroke(1.dp, colors.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (cancelando) {
                        CargaBoton(color = colors.error)
                    } else {
                        Text(stringResource(R.string.orders_cancel), color = colors.error)
                    }
                }
            }
        }
    }
}

/** Código grande para enseñarlo en la caja, la hora de recogida y la fila de la cocina. */
@Composable
private fun PickupInfo(pedido: Pedido, status: OrderStatus) {
    val colors = MaterialTheme.colorScheme
    val codigo = pedido.codigoVisible()
    val hora = isoMillis(pedido.horaRecogida)

    if (codigo != null) {
        val listo = status == OrderStatus.LISTO
        Surface(
            shape = Formas.mediana,
            color = if (listo) colors.tertiary else colors.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = Espacio.m, horizontal = Espacio.l)
            ) {
                val textoColor = if (listo) colors.onTertiary else colors.onSurfaceVariant
                Text(
                    stringResource(if (listo) R.string.orders_code_ready else R.string.orders_code_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = textoColor,
                    textAlign = TextAlign.Center
                )
                val descripcion = stringResource(R.string.orders_code_a11y, codigo.toList().joinToString(" "))
                Text(
                    codigo,
                    // Números grandes y parejos para leerlos de lejos en la caja
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = 8.sp),
                    color = if (listo) colors.onTertiary else colors.onSurface,
                    modifier = Modifier.semantics { contentDescription = descripcion }
                )
            }
        }
    }

    if (status == OrderStatus.PENDIENTE) {
        // Todavía no cuenta: el tiempo empieza cuando la cafetería acepta el pedido
        pedido.tiempoEstimadoMin?.takeIf { it > 0 }?.let { minutos ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Espacio.s))
                Text(
                    stringResource(R.string.orders_pending_estimate, minutos),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    } else if (hora != null && status != OrderStatus.LISTO) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Espacio.s))
            val minutos = pedido.minutosParaRecoger() ?: 0
            Text(
                if (minutos > 0) {
                    stringResource(R.string.orders_pickup_at_in, formatTime(hora), minutos)
                } else {
                    stringResource(R.string.orders_pickup_at, formatTime(hora))
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    pedido.pedidosAntes()?.let { antes ->
        if (status != OrderStatus.LISTO) {
            Text(
                if (antes == 0) stringResource(R.string.orders_queue_next)
                else pluralStringResource(R.plurals.orders_queue_ahead, antes, antes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

/** Cada cambio de estado con su hora. */
@Composable
private fun Timeline(historial: List<CambioEstado>) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        historial.forEach { cambio ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.tertiary)
                )
                Spacer(Modifier.width(Espacio.m))
                Text(
                    statusText(cambio.estado),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                isoMillis(cambio.fecha)?.let {
                    Text(formatTime(it), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

/** Texto del estado; si la app no lo conoce, la clave tal cual viene del servidor. */
@Composable
internal fun statusText(clave: String): String {
    val status = OrderStatus.from(clave)
    return if (status == OrderStatus.DESCONOCIDO) clave else stringResource(status.etiqueta)
}

@Composable
private fun StatusChip(status: OrderStatus, clave: String) {
    val colors = MaterialTheme.colorScheme
    val (fondo, texto) = when (status) {
        // Pendiente amarillo, aceptado azul, preparando naranja, listo verde,
        // entregado verde oscuro y cancelado rojo
        OrderStatus.PENDIENTE -> MaterialTheme.estado.advertenciaContenedor to MaterialTheme.estado.onAdvertenciaContenedor
        OrderStatus.ACEPTADO -> colors.primaryContainer to colors.onPrimaryContainer
        OrderStatus.EN_PREPARACION -> colors.tertiary to colors.onTertiary
        OrderStatus.LISTO -> MaterialTheme.estado.exito to MaterialTheme.estado.onExito
        OrderStatus.CANCELADO -> colors.errorContainer to colors.onErrorContainer
        OrderStatus.ENTREGADO -> MaterialTheme.estado.exitoContenedor to MaterialTheme.estado.onExitoContenedor
        OrderStatus.DESCONOCIDO -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Text(
        text = statusText(clave),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = texto,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = Espacio.m, vertical = Espacio.xs)
    )
}

/** Barra de avance: recibido → aceptado → preparando → listo → entregado. */
@Composable
private fun StatusProgress(paso: Int) {
    val descripcion = stringResource(R.string.orders_progress_a11y, paso, OrderStatus.TOTAL_PASOS)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = descripcion }
    ) {
        repeat(OrderStatus.TOTAL_PASOS) { i ->
            val lleno = i < paso
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (lleno) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun CenteredMessage(
    title: String,
    body: String,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryButton: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(Espacio.xxl)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(Espacio.l))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Espacio.xs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (primaryButton) {
            BotonPrimario(onClick = onClick) { Text(buttonText) }
        } else {
            BotonSecundario(onClick = onClick) { Text(buttonText) }
        }
    }
}

internal fun formatDate(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
        .format(Date(millis))

internal fun formatTime(millis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(millis))

private fun formatMoney(d: Dinero): String =
    if (d.moneda == "MXN") String.format(Locale.US, "$%.2f", d.monto)
    else String.format(Locale.US, "%.2f %s", d.monto, d.moneda)
