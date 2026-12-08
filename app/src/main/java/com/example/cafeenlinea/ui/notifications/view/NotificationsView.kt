package com.example.cafeenlinea.ui.notifications.view

import com.example.cafeenlinea.ui.designsystem.CargaPantalla
import com.example.cafeenlinea.ui.designsystem.estado

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.Notificacion
import com.example.cafeenlinea.ui.orders.model.OrderStatus
import com.example.cafeenlinea.ui.orders.model.isoMillis
import com.example.cafeenlinea.ui.orders.view.formatDate
import com.example.cafeenlinea.ui.orders.view.statusText
import com.example.cafeenlinea.ui.notifications.viewmodel.NotificationsViewModel
import com.example.cafeenlinea.ui.vendor.view.VendorError
import com.example.cafeenlinea.ui.vendor.view.VendorMessage

/**
 * Lista de avisos de los pedidos (los mismos que llegan como push). Lo nuevo
 * desde la última visita lleva un punto; al salir, todo queda como leído.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsView(viewModel: NotificationsViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(onBack = onBack)
    // Se marcan como leídas al salir: así el usuario alcanza a ver cuáles eran nuevas
    DisposableEffect(Unit) {
        onDispose { viewModel.marcarLeidas() }
    }
    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(uiState.error, uiState.loaded) {
        val error = uiState.error
        if (error != null && uiState.loaded) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                uiState.isLoading && !uiState.loaded -> CargaPantalla(stringResource(R.string.carga_avisos))
                uiState.error != null && !uiState.loaded -> VendorError(uiState.error!!, viewModel::load)
                else -> PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.avisos.isEmpty()) {
                        VendorMessage(
                            icon = Icons.Filled.NotificationsNone,
                            title = stringResource(R.string.notifications_empty_title),
                            body = stringResource(R.string.notifications_empty_body)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(Espacio.l),
                            verticalArrangement = Arrangement.spacedBy(Espacio.s),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(uiState.avisos, key = { i, a -> "${a.pedidoId}_${a.fecha}_$i" }) { _, aviso ->
                                AvisoRow(aviso, nuevo = uiState.esNuevo(aviso))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvisoRow(aviso: Notificacion, nuevo: Boolean) {
    val colors = MaterialTheme.colorScheme
    val status = OrderStatus.from(aviso.estado)
    val (icono, color) = iconoDe(status)

    Surface(
        shape = Formas.mediana,
        color = if (nuevo) colors.surfaceContainer else colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(Espacio.l), verticalAlignment = Alignment.Top) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        statusText(aviso.estado),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (nuevo) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.tertiary)
                        )
                        Spacer(Modifier.width(Espacio.xs))
                        Text(
                            stringResource(R.string.notifications_new),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.tertiary
                        )
                    }
                }
                Text(aviso.mensaje, style = MaterialTheme.typography.bodyMedium)
                isoMillis(aviso.fecha)?.let {
                    Text(
                        stringResource(R.string.notifications_order_and_date, "#" + aviso.pedidoId.takeLast(6).uppercase(), formatDate(it)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun iconoDe(status: OrderStatus): Pair<ImageVector, Color> {
    val colors = MaterialTheme.colorScheme
    return when (status) {
        OrderStatus.ACEPTADO -> Icons.Filled.ThumbUp to colors.onSurfaceVariant
        OrderStatus.EN_PREPARACION -> Icons.Filled.Restaurant to colors.onSurfaceVariant
        OrderStatus.LISTO -> Icons.Filled.ShoppingBag to colors.tertiary
        OrderStatus.ENTREGADO -> Icons.Filled.CheckCircle to MaterialTheme.estado.exito
        OrderStatus.CANCELADO -> Icons.Filled.Cancel to colors.error
        else -> Icons.Filled.NotificationsNone to colors.onSurfaceVariant
    }
}
