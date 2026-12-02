package com.example.cafeenlinea.ui.auth.biometric

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cafeenlinea.R
import androidx.compose.ui.res.stringResource


/**
 * Candado que aparece al abrir la app cuando hay sesión y la biometría está
 * activa. Lanza el diálogo de huella/rostro en cuanto se muestra.
 *
 * - Éxito → [onUnlocked] (ir al Home).
 * - "Usar contraseña" → [onUsePassword] (ir al Login).
 * - Cancelar o error → se queda aquí con el mensaje, y desde aquí puede
 *   reintentar o entrar con contraseña.
 */
@Composable
fun BiometricLockView(
    onUnlocked: () -> Unit,
    onUsePassword: () -> Unit
) {
    val activity = LocalContext.current.findFragmentActivity()
    var error by remember { mutableStateOf<String?>(null) }

    fun authenticate() {
        if (activity == null) {
            onUsePassword()
            return
        }
        error = null
        showBiometricPrompt(
            activity = activity,
            title = activity.getString(R.string.biometric_lock_prompt_title),
            subtitle = activity.getString(R.string.biometric_lock_prompt_subtitle)
        ) { result ->
            when (result) {
                BiometricResult.Success -> onUnlocked()
                BiometricResult.UsePassword -> onUsePassword()
                is BiometricResult.Error -> error = result.message
            }
        }
    }

    LaunchedEffect(Unit) { authenticate() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(Espacio.xs))

        Text(
            text = stringResource(R.string.biometric_lock_message),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(Espacio.xxxl))

        Icon(
            imageVector = Icons.Filled.Fingerprint,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(Espacio.l))
            Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(Espacio.xxl))

        BotonPrimario(
            onClick = { authenticate() },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(stringResource(R.string.biometric_lock_button), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }

        Spacer(modifier = Modifier.height(Espacio.s))

        BotonTexto(onClick = onUsePassword) {
            Text(stringResource(R.string.biometric_lock_use_password), color = MaterialTheme.colorScheme.primary)
        }
    }
}
