package com.example.cafeenlinea.ui.auth.view

import com.example.cafeenlinea.ui.designsystem.NotaObligatorios

import com.example.cafeenlinea.ui.designsystem.obligatorio

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cafeenlinea.R
import com.example.cafeenlinea.common.components.CafeLoading
import com.example.cafeenlinea.ui.auth.model.PASSWORD_MIN_LENGTH
import com.example.cafeenlinea.ui.auth.viewmodel.RegisterViewModel

/**
 * Crear cuenta: nombre, correo, contraseña (dos veces) y escuela. La escuela se
 * escribe a mano con sugerencias del catálogo; si es nueva se pide su ciudad.
 * Al terminar, el usuario ya queda con la sesión iniciada.
 */
@Composable
fun RegisterScreenView(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    onRegisterBusiness: () -> Unit,
    viewModel: RegisterViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Mientras se espera el código del correo, los datos quedan fijos (se pueden editar con "Cambiar mis datos")
    val enabled = !uiState.isLoading && !uiState.esperandoCodigo

    LaunchedEffect(uiState.isRegistered) {
        if (uiState.isRegistered) onRegisterSuccess()
    }

    fun submit() {
        keyboardController?.hide()
        focusManager.clearFocus()
        viewModel.register()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.xxl, vertical = Espacio.l)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = colors.onBackground
                )
            }

            Spacer(modifier = Modifier.height(Espacio.s))

            Text(
                text = stringResource(R.string.register_title),
                color = colors.onBackground,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(Espacio.xs))
            Text(
                text = stringResource(R.string.register_subtitle),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(28.dp))

            // --- NOMBRE ---
            NotaObligatorios()
            OutlinedTextField(
                value = uiState.nombre,
                onValueChange = viewModel::onNombreChanged,
                label = { Text(obligatorio(stringResource(R.string.register_name_label))) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.nombreError != null,
                supportingText = uiState.nombreError?.let { { FieldError(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Espacio.s))

            // --- CORREO ---
            OutlinedTextField(
                value = uiState.correo,
                onValueChange = viewModel::onCorreoChanged,
                label = { Text(obligatorio(stringResource(R.string.login_email_label))) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.correoError != null,
                supportingText = uiState.correoError?.let { { FieldError(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Espacio.s))

            // --- CONTRASEÑA y CONFIRMACIÓN ---
            val passwordTextStyle = if (passwordVisible) {
                LocalTextStyle.current
            } else {
                LocalTextStyle.current.copy(letterSpacing = PasswordDotSpacing)
            }
            val passwordTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
            val passwordKeyboard = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next
            )

            OutlinedTextField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChanged,
                label = { Text(obligatorio(stringResource(R.string.login_password_label))) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.passwordError != null,
                supportingText = {
                    val error = uiState.passwordError
                    if (error != null) {
                        FieldError(error)
                    } else {
                        FieldHint(stringResource(R.string.register_password_hint, PASSWORD_MIN_LENGTH))
                    }
                },
                keyboardOptions = passwordKeyboard,
                textStyle = passwordTextStyle,
                visualTransformation = passwordTransformation,
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = stringResource(
                                if (passwordVisible) R.string.cd_hide_password else R.string.cd_show_password
                            ),
                            tint = colors.onSurfaceVariant
                        )
                    }
                },
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Espacio.s))

            OutlinedTextField(
                value = uiState.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChanged,
                label = { Text(obligatorio(stringResource(R.string.register_confirm_password_label))) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.confirmPasswordError != null,
                supportingText = uiState.confirmPasswordError?.let { { FieldError(it) } },
                keyboardOptions = passwordKeyboard,
                textStyle = passwordTextStyle,
                visualTransformation = passwordTransformation,
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Espacio.s))

            // --- ESCUELA (con sugerencias) y CIUDAD si es nueva ---
            EscuelaField(
                label = obligatorio(stringResource(R.string.register_school_label)),
                seleccion = uiState.escuela,
                enabled = enabled,
                onTextChanged = viewModel::onEscuelaTextoChanged,
                onSuggestionSelected = viewModel::onEscuelaSugeridaSelected,
                onCiudadChanged = viewModel::onCiudadChanged,
                onRetryCatalog = viewModel::loadEscuelas,
                onDone = ::submit
            )

            // --- CONFIRMAR EL CORREO: código de 6 dígitos ---
            if (uiState.esperandoCodigo) {
                Spacer(modifier = Modifier.height(Espacio.l))
                Text(
                    text = stringResource(R.string.register_code_sent, uiState.correo.trim()),
                    color = colors.onBackground,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(Espacio.s))
                OutlinedTextField(
                    value = uiState.codigo,
                    onValueChange = viewModel::onCodigoChanged,
                    label = { Text(obligatorio(stringResource(R.string.forgot_code_label))) },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    isError = uiState.codigoError != null,
                    supportingText = {
                        val error = uiState.codigoError
                        if (error != null) FieldError(error) else FieldHint(stringResource(R.string.forgot_spam_hint))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = Formas.mediana,
                    colors = authFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BotonTexto(onClick = viewModel::enviarCodigo, enabled = !uiState.isLoading) {
                        Text(stringResource(R.string.forgot_resend), color = colors.primary)
                    }
                    BotonTexto(onClick = viewModel::editarDatos, enabled = !uiState.isLoading) {
                        Text(stringResource(R.string.register_edit_data), color = colors.primary)
                    }
                }
            }

            if (uiState.error != null) {
                Spacer(modifier = Modifier.height(Espacio.s))
                Text(text = uiState.error!!, color = colors.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(Espacio.xl))

            // --- BOTÓN: CONTINUAR (manda el código) o CREAR CUENTA ---
            BotonPrimario(
                onClick = ::submit,
                enabled = uiState.isButtonEnabled,
                colors = authButtonColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (uiState.isLoading) {
                    CafeLoading(size = 28.dp)
                } else {
                    Text(
                        stringResource(if (uiState.esperandoCodigo) R.string.register_button else R.string.register_continue),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(Espacio.s))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.register_have_account), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                BotonTexto(onClick = onBack, enabled = enabled) {
                    Text(stringResource(R.string.register_go_login), color = colors.primary, fontWeight = FontWeight.Medium)
                }
            }

            // Los dueños de cafeterías se registran por otro camino (como en las apps de comida a domicilio)
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(vertical = Espacio.s))
            BotonTexto(
                onClick = onRegisterBusiness,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Storefront, contentDescription = null, tint = colors.primary)
                Spacer(modifier = Modifier.width(Espacio.s))
                Text(stringResource(R.string.register_go_business), color = colors.primary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun FieldError(message: String) {
    Text(text = message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun FieldHint(message: String) {
    Text(text = message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}
