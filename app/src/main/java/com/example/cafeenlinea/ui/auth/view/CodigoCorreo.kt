package com.example.cafeenlinea.ui.auth.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.designsystem.BotonTexto
import com.example.cafeenlinea.ui.designsystem.Espacio
import com.example.cafeenlinea.ui.designsystem.Formas
import com.example.cafeenlinea.ui.designsystem.obligatorio

/**
 * Paso de "confirma tu correo" que comparten los registros de alumno, dueño y
 * vendedor: a qué correo se mandó, el campo del código de 6 dígitos y los
 * botones para reenviarlo o regresar a cambiar los datos.
 */
@Composable
internal fun CodigoCorreoPaso(
    textoEnviado: String,
    codigo: String,
    codigoError: String?,
    cargando: Boolean,
    onCodigo: (String) -> Unit,
    onReenviar: () -> Unit,
    onEditarDatos: () -> Unit,
    onListo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Text(text = textoEnviado, color = colors.onBackground, style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = codigo,
            onValueChange = { onCodigo(it.filter(Char::isDigit).take(6)) },
            label = { Text(obligatorio(stringResource(R.string.forgot_code_label))) },
            singleLine = true,
            enabled = !cargando,
            isError = codigoError != null,
            supportingText = {
                if (codigoError != null) FieldError(codigoError) else FieldHint(stringResource(R.string.forgot_spam_hint))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onListo() }),
            shape = Formas.mediana,
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BotonTexto(onClick = onReenviar, enabled = !cargando) {
                Text(stringResource(R.string.forgot_resend), color = colors.primary)
            }
            BotonTexto(onClick = onEditarDatos, enabled = !cargando) {
                Text(stringResource(R.string.register_edit_data), color = colors.primary)
            }
        }
    }
}
