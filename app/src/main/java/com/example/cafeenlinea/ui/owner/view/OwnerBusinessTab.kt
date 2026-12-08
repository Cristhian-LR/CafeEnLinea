package com.example.cafeenlinea.ui.owner.view

import com.example.cafeenlinea.ui.designsystem.Formas
import com.example.cafeenlinea.ui.designsystem.estado

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonSecundario

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.ui.reports.model.ApiReportesCafeteria
import com.example.cafeenlinea.ui.reports.model.CafeteriaOpcion
import com.example.cafeenlinea.ui.reports.view.ReportsView
import com.example.cafeenlinea.ui.reports.viewmodel.ReportsViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.CafeteriaNegocio
import com.example.cafeenlinea.data.remote.Usuario
import com.example.cafeenlinea.ui.owner.model.EstadoNegocio
import com.example.cafeenlinea.ui.owner.viewmodel.OwnerViewModel
import com.example.cafeenlinea.ui.profile.view.ProfileView
import com.example.cafeenlinea.ui.vendor.view.SectionTitle

/**
 * Pestaña "Negocio" del dueño: estado del negocio, sus cafeterías (y abrir otra),
 * sus vendedores (y dar de alta otro) y acceso a su perfil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OwnerBusinessTab(viewModel: OwnerViewModel, onLogout: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    var verPerfil by rememberSaveable { mutableStateOf(false) }
    var verReportes by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (verPerfil) {
        BackHandler { verPerfil = false }
        ProfileView(onLogout = onLogout)
        return
    }
    if (verReportes) {
        val cafeterias = uiState.cafeterias.map { CafeteriaOpcion(it.id, it.nombre) }
        val reportsViewModel: ReportsViewModel = viewModel(
            key = "reportes_" + cafeterias.joinToString(",") { it.id },
            factory = viewModelFactory {
                initializer {
                    ReportsViewModel(
                        cargarResumen = ApiClient::resumenNegocio,
                        cafeterias = cafeterias,
                        cafeteriaInicial = uiState.cafeteriaSeleccionadaId,
                        reportesCafeteria = ApiReportesCafeteria
                    )
                }
            }
        )
        ReportsView(
            viewModel = reportsViewModel,
            title = stringResource(R.string.reports_business_title),
            onBack = { verReportes = false }
        )
        return
    }

    val mensaje = uiState.mensaje?.let { stringResource(it) }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.clearMensaje()
        }
    }

    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = { TopAppBar(title = { Text(uiState.negocio?.nombre ?: stringResource(R.string.owner_tab_business)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(Espacio.l),
            verticalArrangement = Arrangement.spacedBy(Espacio.s),
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            item { EstadoCard(uiState.estado) }

            // --- Reportes (ventas, horas pico, más vendidos y tiempos) ---
            if (uiState.cafeterias.isNotEmpty()) {
                item {
                    NavRow(
                        icon = Icons.Filled.Insights,
                        text = stringResource(R.string.reports_business_title),
                        subtitle = stringResource(R.string.reports_business_subtitle),
                        onClick = { verReportes = true },
                        modifier = Modifier.padding(top = Espacio.s)
                    )
                }
            }

            // --- Cafeterías ---
            item {
                SectionTitle(stringResource(R.string.owner_section_cafeterias), Modifier.padding(top = Espacio.l))
            }
            items(uiState.cafeterias, key = { "caf_" + it.id }) { cafeteria ->
                CafeteriaRow(cafeteria, vendedores = uiState.vendedoresDe(cafeteria.id).size)
            }
            item {
                BotonSecundario(onClick = viewModel::nuevaCafeteria, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Espacio.s))
                    Text(stringResource(R.string.owner_add_cafeteria))
                }
            }

            // --- Vendedores ---
            item {
                SectionTitle(stringResource(R.string.owner_section_vendors), Modifier.padding(top = Espacio.l))
            }
            if (uiState.vendedores.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.owner_no_vendors),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            items(uiState.vendedores, key = { "ven_" + it.id }) { vendedor ->
                VendedorRow(vendedor, uiState.cafeterias.firstOrNull { it.id == vendedor.cafeteriaId }?.nombre)
            }
            item {
                BotonSecundario(
                    onClick = viewModel::nuevoVendedor,
                    enabled = uiState.cafeterias.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Espacio.s))
                    Text(stringResource(R.string.owner_add_vendor))
                }
            }

            // --- Perfil ---
            item {
                Spacer(Modifier.height(Espacio.l))
                NavRow(
                    icon = Icons.Filled.Person,
                    text = stringResource(R.string.owner_my_profile),
                    onClick = { verPerfil = true }
                )
            }
        }
    }

    uiState.vendedorForm?.let { form ->
        VendedorFormSheet(
            form = form,
            cafeterias = uiState.cafeterias,
            onChange = viewModel::actualizarVendedor,
            onSave = viewModel::guardarVendedor,
            onDismiss = viewModel::cerrarVendedor,
            onReenviarCodigo = viewModel::enviarCodigoVendedor,
            onEditarDatos = viewModel::editarDatosVendedor
        )
    }
    uiState.cafeteriaForm?.let { form ->
        CafeteriaFormSheet(
            form = form,
            viewModel = viewModel
        )
    }
}

@Composable
private fun EstadoCard(estado: String) {
    val colors = MaterialTheme.colorScheme
    val (titulo, cuerpo) = when (estado) {
        EstadoNegocio.EN_REVISION -> R.string.owner_status_pending to R.string.owner_status_pending_body
        else -> R.string.owner_status_approved to R.string.owner_status_approved_body
    }
    Surface(
        shape = Formas.grande,
        color = if (estado == EstadoNegocio.EN_REVISION) MaterialTheme.estado.advertenciaContenedor else colors.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(Espacio.l)) {
            Text(
                stringResource(titulo),
                fontWeight = FontWeight.SemiBold,
                color = if (estado == EstadoNegocio.EN_REVISION) MaterialTheme.estado.onAdvertenciaContenedor else colors.onPrimaryContainer
            )
            Spacer(Modifier.height(Espacio.xs))
            Text(
                stringResource(cuerpo),
                style = MaterialTheme.typography.bodyMedium,
                color = if (estado == EstadoNegocio.EN_REVISION) MaterialTheme.estado.onAdvertenciaContenedor else colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun CafeteriaRow(cafeteria: CafeteriaNegocio, vendedores: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = Formas.mediana, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(Espacio.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Storefront, null, tint = colors.primary)
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Text(cafeteria.nombre, fontWeight = FontWeight.Medium, color = colors.onSurface)
                val lugar = listOfNotNull(cafeteria.escuela?.nombre, cafeteria.ubicacion?.takeIf { it.isNotBlank() })
                if (lugar.isNotEmpty()) {
                    Text(lugar.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Text(
                    stringResource(R.string.owner_vendor_count, vendedores),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Surface(shape = RoundedCornerShape(50), color = if (cafeteria.activa) colors.secondaryContainer else colors.surfaceVariant) {
                Text(
                    stringResource(if (cafeteria.activa) R.string.owner_cafeteria_visible else R.string.owner_cafeteria_hidden),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cafeteria.activa) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Espacio.m, vertical = Espacio.xs)
                )
            }
        }
    }
}

@Composable
private fun VendedorRow(vendedor: Usuario, cafeteria: String?) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = Formas.mediana, color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(Espacio.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Badge, null, tint = colors.primary)
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Text(vendedor.nombre, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text(vendedor.correo, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                cafeteria?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            }
        }
    }
}

/** Renglón que abre otra pantalla (reportes, perfil). */
@Composable
private fun NavRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = Formas.mediana,
        color = colors.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .clip(Formas.mediana)
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(Espacio.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.primary)
            Spacer(Modifier.width(Espacio.m))
            Column(Modifier.weight(1f)) {
                Text(text, color = colors.onSurface, fontWeight = if (subtitle != null) FontWeight.SemiBold else null)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

