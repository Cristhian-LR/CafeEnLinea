package com.example.cafeenlinea.ui.profile.view

import com.example.cafeenlinea.ui.designsystem.Formas

import androidx.compose.foundation.background

import androidx.annotation.StringRes

import com.example.cafeenlinea.ui.designsystem.BotonPeligro

import com.example.cafeenlinea.ui.designsystem.Espacio


import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import com.example.cafeenlinea.ui.reports.view.ReportsView
import com.example.cafeenlinea.ui.reports.viewmodel.ReportsViewModel
import com.example.cafeenlinea.ui.auth.viewmodel.LogoutViewModel
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.IconButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.SesionExpiradaException
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.auth.biometric.BiometricSettingRow
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.example.cafeenlinea.ui.profile.data.CloudinaryUploader
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.ui.res.stringResource
import com.example.cafeenlinea.R

private const val SUPPORT_EMAIL = "cafeonline.app4@gmail.com"
private const val SUPPORT_WHATSAPP_NUMBER = "526142426011" // código país + número, sin + ni espacios

@Composable
fun ProfileView(onLogout: () -> Unit) {
    val innerNavController = rememberNavController()
    val context = LocalContext.current
    val session = remember { SessionPreferences(context) }
    // El administrador de escuela ve aquí el reporte de ventas de su escuela
    val escuelaReporte = session.escuelaId().takeIf { session.isSchoolAdmin() }

    NavHost(navController = innerNavController, startDestination = "profile_main") {
        composable("profile_main") {
            ProfileMainContent(
                onLogout = onLogout,
                onNavigateToTerms = { innerNavController.navigate("terms") },
                onNavigateToPrivacy = { innerNavController.navigate("privacy") },
                onNavigateToSchoolReport = escuelaReporte?.let { { innerNavController.navigate("school_report") } }
            )
        }
        if (escuelaReporte != null) {
            composable("school_report") {
                val reportsViewModel: ReportsViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { ReportsViewModel(cargarResumen = { ApiClient.resumenEscuela(escuelaReporte) }) }
                    }
                )
                ReportsView(
                    viewModel = reportsViewModel,
                    title = stringResource(R.string.reports_school_title),
                    onBack = { innerNavController.popBackStack() }
                )
            }
        }
        composable("terms") {
            TermsView(onBack = { innerNavController.popBackStack() })
        }
        composable("privacy") {
            PrivacyView(onBack = { innerNavController.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileMainContent(
    onLogout: () -> Unit,
    onNavigateToTerms: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToSchoolReport: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sessionPreferences = remember { SessionPreferences(context) }
    // Cierra la sesión también en el servidor y quita el token de push de este teléfono
    val logoutViewModel: LogoutViewModel = viewModel()
    val nombrePorDefecto = stringResource(R.string.profile_default_username)
    var username by remember { mutableStateOf(sessionPreferences.username() ?: nombrePorDefecto) }
    var editandoNombre by remember { mutableStateOf(false) }
    var cambiandoPassword by remember { mutableStateOf(false) }

    if (editandoNombre) {
        EditarNombreDialog(
            nombreActual = sessionPreferences.username().orEmpty(),
            onDismiss = { editandoNombre = false },
            onGuardado = { nuevo ->
                sessionPreferences.saveUsername(nuevo)
                username = nuevo
                editandoNombre = false
            }
        )
    }
    if (cambiandoPassword) {
        CambiarPasswordDialog(onDismiss = { cambiandoPassword = false })
    }
    val coroutineScope = rememberCoroutineScope()

    // Ahora guarda una URL de Cloudinary, no una ruta local.
    var photoUrl by remember { mutableStateOf(sessionPreferences.profilePhotoPath()) }
    var isUploading by remember { mutableStateOf(false) }
    var showPhotoMenu by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Al abrir Perfil, recupera del backend la foto guardada para verla en cualquier dispositivo.
    LaunchedEffect(Unit) {
        runCatching { ApiClient.me().fotoPerfilUrl }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { urlRemota ->
                sessionPreferences.saveProfilePhotoPath(urlRemota)
                photoUrl = urlRemota
            }
    }

    /** Sube la imagen elegida/tomada a Cloudinary solicitando la firma al backend y guarda la URL resultante. */
    fun uploadAndSave(uri: Uri) {
        isUploading = true
        coroutineScope.launch {
            try {
                val url = CloudinaryUploader.uploadProfileImage(context, uri)
                ApiClient.actualizarFotoPerfil(url)
                sessionPreferences.saveProfilePhotoPath(url)
                photoUrl = url
            } catch (e: SesionExpiradaException) {
                Toast.makeText(context, mensajeDeError(e, "subir foto de perfil"), Toast.LENGTH_LONG).show()
            } catch (e: ApiException) {
                Toast.makeText(context, e.message ?: context.getString(R.string.profile_error_upload), Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: context.getString(R.string.profile_error_upload), Toast.LENGTH_SHORT).show()
            } finally {
                isUploading = false
            }
        }
    }

    // --- Galería: selector clásico, sí pide permiso explícito ---
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) uploadAndSave(uri)
    }

    val galleryPermission = if (android.os.Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            galleryLauncher.launch("image/*")
        } else {
            Toast.makeText(context, context.getString(R.string.profile_error_gallery_permission), Toast.LENGTH_SHORT).show()
        }
    }

    // --- Cámara ---
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = pendingCameraUri
        if (success && uri != null) uploadAndSave(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, context.getString(R.string.profile_error_camera_permission), Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.profile_title)) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Espacio.xl)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.l)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isUploading) { showPhotoMenu = true },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isUploading -> {
                        Surface(
                            modifier = Modifier.size(96.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    photoUrl != null -> {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = stringResource(R.string.cd_profile_photo),
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> {
                        Surface(
                            modifier = Modifier.size(96.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                modifier = Modifier.padding(20.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (!isUploading) {
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = stringResource(R.string.cd_change_photo),
                            modifier = Modifier.padding(Espacio.xs),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                DropdownMenu(
                    expanded = showPhotoMenu,
                    onDismissRequest = { showPhotoMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.profile_take_photo)) },
                        leadingIcon = { Icon(Icons.Filled.CameraAlt, contentDescription = null) },
                        onClick = {
                            showPhotoMenu = false
                            val hasPermission = context.checkSelfPermission(Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                val uri = createTempCameraUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.profile_pick_gallery)) },
                        leadingIcon = { Icon(Icons.Filled.Photo, contentDescription = null) },
                        onClick = {
                            showPhotoMenu = false
                            val hasPermission = context.checkSelfPermission(galleryPermission) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                galleryLauncher.launch("image/*")
                            } else {
                                galleryPermissionLauncher.launch(galleryPermission)
                            }
                        }
                    )
                }
            }

            // Nombre con lápiz para editarlo
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = username,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { editandoNombre = true }) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.account_edit_name),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            // Tipo de cuenta: solo se muestra al vendedor (el alumno no necesita la etiqueta)
            etiquetaVisibleDeRol(sessionPreferences.rol())?.let { rol ->
                Text(
                    text = stringResource(rol),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .clip(Formas.pequena)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = Espacio.m, vertical = Espacio.xs)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = Espacio.s))

            onNavigateToSchoolReport?.let { abrirReporte ->
                ProfileOptionRow(
                    icon = Icons.Filled.Insights,
                    label = stringResource(R.string.reports_school_title),
                    onClick = abrirReporte
                )
            }

            ProfileOptionRow(
                icon = Icons.Filled.Description,
                label = stringResource(R.string.profile_terms),
                onClick = onNavigateToTerms
            )

            ProfileOptionRow(
                icon = Icons.Filled.PrivacyTip,
                label = stringResource(R.string.profile_privacy),
                onClick = onNavigateToPrivacy
            )

            ProfileOptionRow(
                icon = Icons.Filled.Lock,
                label = stringResource(R.string.account_change_password),
                onClick = { cambiandoPassword = true }
            )

            BiometricSettingRow()

            ProfileOptionRow(
                icon = Icons.Filled.Email,
                label = stringResource(R.string.profile_support_email),
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$SUPPORT_EMAIL")
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.profile_support_email_subject))
                        }
                        context.startActivity(intent)
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, context.getString(R.string.profile_error_no_email_app), Toast.LENGTH_SHORT).show()
                    }
                }
            )

            ProfileOptionRow(
                icon = Icons.Filled.SupportAgent,
                label = stringResource(R.string.profile_support_whatsapp),
                onClick = {
                    try {
                        val message = Uri.encode(context.getString(R.string.profile_support_whatsapp_message))
                        val uri = Uri.parse("https://wa.me/$SUPPORT_WHATSAPP_NUMBER?text=$message")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, context.getString(R.string.profile_error_no_whatsapp), Toast.LENGTH_SHORT).show()
                    }
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = Espacio.s))

            BotonPeligro(
                onClick = { logoutViewModel.logout(onLogout) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.profile_logout))
            }
        }
    }
}

@Composable
private fun ProfileOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Espacio.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.l)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Crea un archivo temporal en cache y devuelve su Uri segura (vía FileProvider) para que la cámara escriba ahí. */
private fun createTempCameraUri(context: android.content.Context): Uri {
    val tempFile = File.createTempFile("camera_photo_", ".jpg", context.cacheDir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
}

/** La etiqueta del tipo de cuenta bajo el nombre solo aparece para el vendedor. */
@StringRes
internal fun etiquetaVisibleDeRol(rol: String?): Int? =
    if (rol == "VENDEDOR") etiquetaDeRol(rol) else null

/** Nombre del rol para mostrar; null si el servidor no lo mandó. */
@StringRes
internal fun etiquetaDeRol(rol: String?): Int? = when (rol) {
    "CLIENTE" -> R.string.role_client
    "VENDEDOR" -> R.string.role_vendor
    "JEFE" -> R.string.role_owner
    "ADMIN_ESCUELA" -> R.string.role_school_admin
    "ADMIN_PLATAFORMA" -> R.string.role_platform_admin
    else -> null
}

