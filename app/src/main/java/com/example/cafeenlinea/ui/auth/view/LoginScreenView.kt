package com.example.cafeenlinea.ui.auth.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cafeenlinea.R
import com.example.cafeenlinea.common.components.CafeLoading
import com.example.cafeenlinea.ui.auth.viewmodel.LoginViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Row

/** Espacio entre los puntos de la contraseña oculta. Más negativo = más juntos. */
internal val PasswordDotSpacing = (-1).sp

@Composable
fun LoginScreenView(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onForgotPassword: () -> Unit = {},
    viewModel: LoginViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme
    var passwordVisible by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val passwordFocusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) onLoginSuccess()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
        // C01: tocar fuera cierra el teclado (lo hace la raíz de la app, ver MainActivity)
    ) {
        // Con el teclado abierto la pantalla se recorre: la contraseña y el botón
        // quedan a la vista (imePadding + scroll; centrado si cabe todo)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.xxl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.cafe_express),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(Formas.grande)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_display_name),
                color = colors.onBackground,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(Espacio.xs))

            Text(
                text = stringResource(R.string.login_tagline),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(36.dp))

            // --- CAMPO USUARIO ---
            OutlinedTextField(
                value = uiState.usernameText,
                onValueChange = { viewModel.onUsernameChanged(it) },
                label = { Text(stringResource(R.string.login_email_label)) },
                singleLine = true,
                enabled = !uiState.isLoading && !uiState.isLockedOut,
                isError = uiState.usernameError != null,
                supportingText = {
                    uiState.usernameError?.let { err ->
                        Text(text = err, color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocusRequester.requestFocus() }
                ),
                shape = Formas.mediana,
                colors = authFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Espacio.s))

            // --- CAMPO CONTRASEÑA ---
            OutlinedTextField(
                value = uiState.passwordText,
                onValueChange = { viewModel.onPasswordChanged(it) },
                label = { Text(stringResource(R.string.login_password_label)) },
                singleLine = true,
                enabled = !uiState.isLoading && !uiState.isLockedOut,
                isError = uiState.passwordError != null,
                supportingText = {
                    uiState.passwordError?.let { err ->
                        Text(text = err, color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        if (uiState.isButtonEnabled) {
                            viewModel.login()
                        }
                    }
                ),
                shape = Formas.mediana,
                colors = authFieldColors(),
                // Los puntos ocultos se veían muy separados por el letterSpacing del tema.
                textStyle = if (passwordVisible) {
                    LocalTextStyle.current
                } else {
                    LocalTextStyle.current.copy(letterSpacing = PasswordDotSpacing)
                },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (passwordVisible) stringResource(R.string.cd_hide_password) else stringResource(R.string.cd_show_password),
                            tint = colors.onSurfaceVariant
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
            )

            // ¿Olvidaste tu contraseña? (manda un código al correo)
            BotonTexto(
                onClick = onForgotPassword,
                enabled = !uiState.isLoading,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.forgot_link), style = MaterialTheme.typography.bodyMedium)
            }

            // Mensaje de error general o temporizador de bloqueo
            if (uiState.error != null) {
                Spacer(modifier = Modifier.height(Espacio.s))
                Text(
                    text = uiState.error!!,
                    color = colors.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(Espacio.xl))

            // --- BOTÓN INICIAR SESIÓN ---
            BotonPrimario(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    viewModel.login()
                },
                enabled = uiState.isButtonEnabled,
                colors = authButtonColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (uiState.isLoading) {
                    // C03: Animación Lottie dentro del botón
                    CafeLoading(size = 28.dp)
                } else {
                    val buttonText = if (uiState.isLockedOut) {
                        stringResource(R.string.login_button_locked, uiState.lockOutSeconds)
                    } else {
                        stringResource(R.string.login_button)
                    }
                    Text(buttonText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }
            }

            if (!uiState.isLoading) {
                Spacer(modifier = Modifier.height(Espacio.s))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.login_no_account), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    BotonTexto(onClick = onNavigateToRegister) {
                        Text(stringResource(R.string.login_go_register), color = colors.primary, fontWeight = FontWeight.Medium)
                    }
                }
            }

            if (uiState.isLoading) {
                Spacer(modifier = Modifier.height(Espacio.m))
                Text(
                    text = stringResource(R.string.login_connecting),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}