package com.example.cafeenlinea.ui.admin

import com.example.cafeenlinea.ui.designsystem.CargaBoton
import com.example.cafeenlinea.ui.designsystem.CargaAccion
import com.example.cafeenlinea.ui.designsystem.NotaObligatorios

import com.example.cafeenlinea.ui.designsystem.obligatorio

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonTexto

import com.example.cafeenlinea.ui.designsystem.AppSearchField
import com.example.cafeenlinea.ui.designsystem.appSwitchColors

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.data.remote.Moneda
import com.example.cafeenlinea.ui.vendor.view.VendorError
import com.example.cafeenlinea.ui.vendor.view.VendorLoading
import com.example.cafeenlinea.ui.vendor.view.VendorMessage

/** Muestra en el Snackbar los mensajes y errores de una sección (si ya cargó). */
@Composable
private fun AvisosSeccion(
    snackbar: SnackbarHostState,
    mensaje: Int?,
    error: String?,
    loaded: Boolean,
    clearMensaje: () -> Unit,
    clearError: () -> Unit
) {
    val texto = mensaje?.let { stringResource(it) }
    LaunchedEffect(texto) {
        if (texto != null) {
            snackbar.showSnackbar(texto)
            clearMensaje()
        }
    }
    LaunchedEffect(error, loaded) {
        if (error != null && loaded) {
            snackbar.showSnackbar(error)
            clearError()
        }
    }
}

// ---------------------------------------------------------------------------
// Escuelas
// ---------------------------------------------------------------------------

@Composable
internal fun EscuelasAdminContent(viewModel: EscuelasAdminViewModel, snackbar: SnackbarHostState) {
    val uiState by viewModel.uiState.collectAsState()
    AvisosSeccion(snackbar, uiState.mensaje, uiState.error, uiState.loaded, viewModel::clearMensaje, viewModel::clearError)

    when {
        uiState.isLoading && !uiState.loaded -> VendorLoading()
        uiState.error != null && !uiState.loaded -> VendorError(uiState.error!!, viewModel::load)
        else -> Column(Modifier.fillMaxSize()) {
            AppSearchField(
                value = uiState.busqueda,
                onValueChange = viewModel::onBusquedaChanged,
                placeholder = stringResource(R.string.admin_schools_search),
                modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.s)
            )
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                val escuelas = uiState.visibles
                if (escuelas.isEmpty()) {
                    VendorMessage(icon = Icons.Filled.School, title = stringResource(R.string.admin_schools_empty))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = Espacio.l, end = Espacio.l, bottom = Espacio.l),
                        verticalArrangement = Arrangement.spacedBy(Espacio.s),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                stringResource(R.string.admin_schools_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(escuelas, key = { it.id }) { escuela ->
                            EscuelaRow(
                                escuela = escuela,
                                enProceso = escuela.id in uiState.enProceso,
                                onToggle = { viewModel.alternar(escuela) }
                            )
                        }
                    }
                }
            }
        }
    }

    uiState.porSuspender?.let { escuela ->
        AlertDialog(
            onDismissRequest = viewModel::descartarSuspension,
            title = { Text(stringResource(R.string.admin_school_suspend_title, escuela.nombre)) },
            text = { Text(stringResource(R.string.admin_school_suspend_body)) },
            confirmButton = {
                BotonTexto(onClick = viewModel::confirmarSuspension) {
                    Text(stringResource(R.string.admin_school_suspend), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                BotonTexto(onClick = viewModel::descartarSuspension) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun EscuelaRow(escuela: Escuela, enProceso: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val activa = escuela.estaActiva
    Surface(shape = Formas.mediana, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = Espacio.l, vertical = Espacio.m), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    escuela.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (activa) colors.onSurface else colors.onSurfaceVariant
                )
                val detalle = listOf(escuela.clave, escuela.ciudad).filter { it.isNotBlank() }.joinToString(" · ")
                if (detalle.isNotEmpty()) {
                    Text(detalle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                escuela.cafeterias?.let {
                    Text(
                        pluralStringResource(R.plurals.admin_school_cafeterias, it.size, it.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (!activa) {
                    Text(
                        stringResource(R.string.admin_school_suspended),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.error
                    )
                }
            }
            Spacer(Modifier.width(Espacio.m))
            if (enProceso) {
                CargaAccion()
            } else {
                val descripcion = stringResource(
                    if (activa) R.string.admin_school_toggle_active else R.string.admin_school_toggle_suspended,
                    escuela.nombre
                )
                Switch(
                    checked = activa,
                    onCheckedChange = { onToggle() },
                    colors = appSwitchColors(),
                    modifier = Modifier.semantics { contentDescription = descripcion }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Monedas
// ---------------------------------------------------------------------------

@Composable
internal fun MonedasAdminContent(viewModel: MonedasAdminViewModel, snackbar: SnackbarHostState) {
    val uiState by viewModel.uiState.collectAsState()
    AvisosSeccion(snackbar, uiState.mensaje, uiState.error, uiState.loaded, viewModel::clearMensaje, viewModel::clearError)

    Box(Modifier.fillMaxSize()) {
        when {
            uiState.isLoading && !uiState.loaded -> VendorLoading()
            uiState.error != null && !uiState.loaded -> VendorError(uiState.error!!, viewModel::load)
            else -> PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    // Espacio abajo para que el botón flotante no tape la última moneda
                    contentPadding = PaddingValues(start = Espacio.l, end = Espacio.l, top = Espacio.s, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(Espacio.s),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            stringResource(R.string.admin_currencies_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(uiState.monedas, key = { it.id }) { MonedaRow(it) }
                }
            }
        }
        if (uiState.loaded) {
            ExtendedFloatingActionButton(
                onClick = viewModel::abrirFormulario,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.admin_currency_add)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Espacio.l)
            )
        }
    }

    uiState.form?.let { form -> MonedaFormDialog(form, viewModel) }
}

@Composable
private fun MonedaRow(moneda: Moneda) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = Formas.mediana, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = Espacio.l, vertical = Espacio.m), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Payments, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Text(
                    "${moneda.codigo} · ${moneda.nombre}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(R.string.admin_currency_detail, moneda.simbolo, moneda.decimales),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (moneda.activa == false) {
                Text(stringResource(R.string.admin_currency_inactive), style = MaterialTheme.typography.labelMedium, color = colors.error)
            }
        }
    }
}

@Composable
private fun MonedaFormDialog(form: MonedaForm, viewModel: MonedasAdminViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cerrarFormulario,
        title = { Text(stringResource(R.string.admin_currency_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                NotaObligatorios()
                OutlinedTextField(
                    value = form.codigo,
                    onValueChange = { v -> viewModel.actualizarForm { it.copy(codigo = v.uppercase().take(3)) } },
                    label = { Text(obligatorio(stringResource(R.string.admin_currency_code))) },
                    placeholder = { Text("USD") },
                    isError = form.codigoError != null,
                    supportingText = form.codigoError?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.nombre,
                    onValueChange = { v -> viewModel.actualizarForm { it.copy(nombre = v.take(60)) } },
                    label = { Text(obligatorio(stringResource(R.string.admin_currency_name))) },
                    placeholder = { Text(stringResource(R.string.admin_currency_name_hint)) },
                    isError = form.nombreError != null,
                    supportingText = form.nombreError?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    OutlinedTextField(
                        value = form.simbolo,
                        onValueChange = { v -> viewModel.actualizarForm { it.copy(simbolo = v.take(SIMBOLO_MAX)) } },
                        label = { Text(obligatorio(stringResource(R.string.admin_currency_symbol))) },
                        placeholder = { Text("$") },
                        isError = form.simboloError != null,
                        supportingText = form.simboloError?.let { { Text(stringResource(it)) } },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = form.decimales,
                        onValueChange = { v -> viewModel.actualizarForm { it.copy(decimales = v.filter(Char::isDigit).take(1)) } },
                        label = { Text(obligatorio(stringResource(R.string.admin_currency_decimals))) },
                        isError = form.decimalesError != null,
                        supportingText = form.decimalesError?.let { { Text(stringResource(it)) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                form.error?.let {
                    Spacer(Modifier.height(Espacio.xs))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            BotonTexto(onClick = viewModel::guardar, enabled = !form.guardando) {
                if (form.guardando) CargaBoton() else Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            BotonTexto(onClick = viewModel::cerrarFormulario, enabled = !form.guardando) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
