package com.example.cafeenlinea.ui.vendor.view

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import com.example.cafeenlinea.ui.designsystem.AppTopBar
import com.example.cafeenlinea.ui.designsystem.Formas

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.common.components.CafeLoading
import com.example.cafeenlinea.data.remote.Producto
import com.example.cafeenlinea.ui.vendor.viewmodel.VendorInventoryViewModel

/** Inventario: arriba lo que llegó a su punto de reorden, abajo el resto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorInventoryView(viewModel: VendorInventoryViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val mensaje = uiState.mensaje?.let { stringResource(it) }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.clearMensaje()
        }
    }
    LaunchedEffect(uiState.error, uiState.loaded) {
        val error = uiState.error
        if (error != null && uiState.loaded) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.vendor_tab_inventory)) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                uiState.isLoading && !uiState.loaded -> VendorLoading()
                uiState.error != null && !uiState.loaded -> VendorError(uiState.error!!, viewModel::load)
                uiState.productos.isEmpty() -> VendorMessage(
                    icon = Icons.Filled.Inventory2,
                    title = stringResource(R.string.vendor_menu_empty),
                    body = stringResource(R.string.vendor_menu_empty_hint)
                )
                else -> PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(contentPadding = PaddingValues(Espacio.l), modifier = Modifier.fillMaxSize()) {
                        item {
                            SectionTitle(
                                stringResource(R.string.vendor_inventory_low),
                                Modifier.padding(bottom = Espacio.s)
                            )
                        }
                        if (uiState.porReponer.isEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = Espacio.s)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(Modifier.width(Espacio.s))
                                    Text(
                                        stringResource(R.string.vendor_inventory_all_good),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                        items(uiState.porReponer, key = { "bajo_" + it.id }) { producto ->
                            StockRow(producto, bajo = true, enProceso = producto.id in uiState.enProceso) {
                                viewModel.abrirReponer(producto)
                            }
                        }

                        if (uiState.conStock.isNotEmpty()) {
                            item {
                                SectionTitle(
                                    stringResource(R.string.vendor_inventory_ok),
                                    Modifier.padding(top = Espacio.xl, bottom = Espacio.xs)
                                )
                            }
                            items(uiState.conStock, key = { "ok_" + it.id }) { producto ->
                                StockRow(producto, bajo = false, enProceso = producto.id in uiState.enProceso) {
                                    viewModel.abrirReponer(producto)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.reponiendo?.let { producto ->
        AlertDialog(
            onDismissRequest = viewModel::cerrarReponer,
            title = { Text(stringResource(R.string.vendor_restock_title, producto.nombre)) },
            text = {
                Column {
                    Text(stringResource(R.string.vendor_restock_current, producto.inventario.stock))
                    Spacer(Modifier.height(Espacio.m))
                    OutlinedTextField(
                        value = uiState.cantidad,
                        onValueChange = viewModel::onCantidadChanged,
                        label = { Text(stringResource(R.string.vendor_restock_quantity)) },
                        singleLine = true,
                        isError = uiState.cantidadError != null,
                        supportingText = uiState.cantidadError?.let { { Text(stringResource(it)) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                BotonTexto(onClick = viewModel::confirmarReponer) {
                    Text(stringResource(R.string.vendor_inventory_restock))
                }
            },
            dismissButton = {
                BotonTexto(onClick = viewModel::cerrarReponer) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun StockRow(producto: Producto, bajo: Boolean, enProceso: Boolean, onRestock: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Fila plana con divisoria; lo que falta reponer se marca con el stock en rojo
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = Espacio.m), verticalAlignment = Alignment.CenterVertically) {
            ProductThumb(producto.imagenUrl, Modifier.size(56.dp))
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Text(
                    producto.nombre,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(
                        R.string.vendor_inventory_stock,
                        producto.inventario.stock,
                        producto.inventario.puntoReorden
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (bajo) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (bajo) colors.error else colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(Espacio.s))
            // Botón secundario: gris con texto oscuro; el color fuerte si urge reponer
            BotonPrimario(
                onClick = onRestock,
                enabled = !enProceso,
                colors = if (bajo) ButtonDefaults.buttonColors()
                else ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant, contentColor = colors.onSurface)
            ) {
                if (enProceso) CafeLoading(size = 24.dp)
                else Text(stringResource(R.string.vendor_inventory_restock), fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}
