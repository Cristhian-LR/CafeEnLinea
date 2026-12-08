package com.example.cafeenlinea.ui.profile.view

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.auth.model.NOMBRE_MAX_LENGTH
import com.example.cafeenlinea.ui.auth.model.PASSWORD_MIN_LENGTH
import com.example.cafeenlinea.ui.auth.model.PasswordNuevaErrores
import com.example.cafeenlinea.ui.auth.model.errorNombrePerfil
import com.example.cafeenlinea.ui.auth.model.validarPasswordNueva
import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto
import com.example.cafeenlinea.ui.designsystem.Espacio
import kotlinx.coroutines.launch

/** El servidor ya manda mensajes claros (contraseña actual incorrecta, nombre muy largo...). */
private fun mensaje(e: Exception, accion: String): String =
    if (e is ApiException && !e.message.isNullOrBlank() && e.codigo != "GRAPHQL_VALIDATION_FAILED") e.message!!
    else mensajeDeError(e, accion)

/** Cambia el nombre de la cuenta. [onGuardado] recibe el nombre como quedó en el servidor. */
@Composable
fun EditarNombreDialog(nombreActual: String, onDismiss: () -> Unit, onGuardado: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(nombreActual) }
    var errorCampo by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    fun guardar() {
        errorCampo = errorNombrePerfil(nombre)
        if (errorCampo != null || guardando) return
        guardando = true
        error = null
        scope.launch {
            try {
                val usuario = ApiClient.actualizarMiNombre(nombre.trim())
                Toast.makeText(context, R.string.account_name_saved, Toast.LENGTH_SHORT).show()
                onGuardado(usuario.nombre)
            } catch (e: Exception) {
                error = mensaje(e, "cambiar el nombre")
            } finally {
                guardando = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text(stringResource(R.string.account_edit_name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it.take(NOMBRE_MAX_LENGTH + 10); errorCampo = null; error = null },
                    label = { Text(stringResource(R.string.account_name_label)) },
                    singleLine = true,
                    enabled = !guardando,
                    isError = errorCampo != null,
                    supportingText = { errorCampo?.let { Text(stringResource(it, NOMBRE_MAX_LENGTH)) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done)
                )
                error?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            BotonPrimario(onClick = ::guardar, enabled = !guardando) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            BotonTexto(onClick = onDismiss, enabled = !guardando) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

/** Cambia la contraseña pidiendo la actual. El servidor cierra las otras sesiones. */
@Composable
fun CambiarPasswordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var errores by remember { mutableStateOf(PasswordNuevaErrores()) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    fun guardar() {
        if (guardando) return
        errores = validarPasswordNueva(nueva, confirmar, actual = actual)
        if (errores.hayErrores) return
        guardando = true
        error = null
        scope.launch {
            try {
                ApiClient.cambiarPassword(actual, nueva)
                Toast.makeText(context, R.string.account_password_changed, Toast.LENGTH_LONG).show()
                onDismiss()
            } catch (e: Exception) {
                error = mensaje(e, "cambiar la contraseña")
            } finally {
                guardando = false
            }
        }
    }

    @Composable
    fun campo(valor: String, alCambiar: (String) -> Unit, etiqueta: Int, errorId: Int?, accion: ImeAction) =
        OutlinedTextField(
            value = valor,
            onValueChange = { alCambiar(it); error = null },
            label = { Text(stringResource(etiqueta)) },
            singleLine = true,
            enabled = !guardando,
            isError = errorId != null,
            supportingText = { errorId?.let { Text(stringResource(it, PASSWORD_MIN_LENGTH)) } },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = accion)
        )

    AlertDialog(
        onDismissRequest = { if (!guardando) onDismiss() },
        title = { Text(stringResource(R.string.account_change_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                campo(actual, { actual = it; errores = errores.copy(actual = null) }, R.string.account_current_password, errores.actual, ImeAction.Next)
                campo(nueva, { nueva = it; errores = errores.copy(nueva = null) }, R.string.account_new_password, errores.nueva, ImeAction.Next)
                campo(confirmar, { confirmar = it; errores = errores.copy(confirmar = null) }, R.string.register_confirm_password_label, errores.confirmar, ImeAction.Done)
                error?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            BotonPrimario(onClick = ::guardar, enabled = !guardando) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            BotonTexto(onClick = onDismiss, enabled = !guardando) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
