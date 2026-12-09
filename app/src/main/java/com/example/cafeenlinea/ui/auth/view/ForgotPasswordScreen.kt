package com.example.cafeenlinea.ui.auth.view

import com.example.cafeenlinea.ui.designsystem.CargaBoton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.auth.model.PASSWORD_MIN_LENGTH
import com.example.cafeenlinea.ui.auth.viewmodel.ForgotPasswordViewModel
import com.example.cafeenlinea.ui.auth.viewmodel.PasoRecuperacion
import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto
import com.example.cafeenlinea.ui.designsystem.Espacio
import com.example.cafeenlinea.ui.designsystem.Formas

/**
 * "Olvidé mi contraseña": 1) escribe su correo y le llega un código de 6 dígitos;
 * 2) escribe el código y su contraseña nueva. Al terminar regresa al login.
 */
@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: ForgotPasswordViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme
    var verPassword by remember { mutableStateOf(false) }

    LaunchedEffect(state.paso) {
        if (state.paso == PasoRecuperacion.LISTO) onDone()
    }

    @Composable
    fun error(id: Int?) = id?.let { Text(stringResource(it, PASSWORD_MIN_LENGTH), color = colors.error) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.xxl, vertical = Espacio.l)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = colors.onBackground)
        }
        Spacer(Modifier.height(Espacio.s))
        Text(
            stringResource(R.string.forgot_title),
            color = colors.onBackground,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(Espacio.xs))
        Text(
            if (state.paso == PasoRecuperacion.CORREO) stringResource(R.string.forgot_subtitle_email)
            else stringResource(R.string.forgot_subtitle_code, state.correo.trim()),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(Espacio.xl))

        if (state.paso == PasoRecuperacion.CORREO) {
            OutlinedTextField(
                value = state.correo,
                onValueChange = viewModel::onCorreo,
                label = { Text(stringResource(R.string.login_email_label)) },
                singleLine = true,
                enabled = !state.cargando,
                isError = state.errorCorreo != null,
                supportingText = { error(state.errorCorreo) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Send),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { viewModel.enviarCodigo() }),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = state.codigo,
                onValueChange = viewModel::onCodigo,
                label = { Text(stringResource(R.string.forgot_code_label)) },
                singleLine = true,
                enabled = !state.cargando,
                isError = state.errores.codigo != null,
                supportingText = { error(state.errores.codigo) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            val transformacion = if (verPassword) VisualTransformation.None else PasswordVisualTransformation()
            val ojo: @Composable () -> Unit = {
                IconButton(onClick = { verPassword = !verPassword }) {
                    Icon(
                        if (verPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        stringResource(if (verPassword) R.string.cd_hide_password else R.string.cd_show_password),
                        tint = colors.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = state.nueva,
                onValueChange = viewModel::onNueva,
                label = { Text(stringResource(R.string.account_new_password)) },
                singleLine = true,
                enabled = !state.cargando,
                isError = state.errores.nueva != null,
                supportingText = {
                    error(state.errores.nueva)
                        ?: RequisitosPasswordVista(state.nueva)
                },
                visualTransformation = transformacion,
                trailingIcon = ojo,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.confirmar,
                onValueChange = viewModel::onConfirmar,
                label = { Text(stringResource(R.string.register_confirm_password_label)) },
                singleLine = true,
                enabled = !state.cargando,
                isError = state.errores.confirmar != null,
                supportingText = { error(state.errores.confirmar) },
                visualTransformation = transformacion,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { viewModel.restablecer() }),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.error?.let {
            Spacer(Modifier.height(Espacio.s))
            Text(it, color = colors.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(Espacio.l))

        BotonPrimario(
            onClick = { if (state.paso == PasoRecuperacion.CORREO) viewModel.enviarCodigo() else viewModel.restablecer() },
            enabled = !state.cargando,
            colors = authButtonColors(),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (state.cargando) CargaBoton()
            else Text(
                stringResource(if (state.paso == PasoRecuperacion.CORREO) R.string.forgot_send_code else R.string.forgot_save),
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (state.paso == PasoRecuperacion.CODIGO) {
            Spacer(Modifier.height(Espacio.s))
            Text(
                stringResource(R.string.forgot_spam_hint),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            BotonTexto(onClick = viewModel::enviarCodigo, enabled = !state.cargando) {
                Text(stringResource(R.string.forgot_resend))
            }
            BotonTexto(onClick = viewModel::cambiarCorreo, enabled = !state.cargando) {
                Text(stringResource(R.string.forgot_change_email))
            }
        }
    }
}
