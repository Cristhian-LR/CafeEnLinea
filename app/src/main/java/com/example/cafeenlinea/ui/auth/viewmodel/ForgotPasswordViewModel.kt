package com.example.cafeenlinea.ui.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.auth.model.PasswordNuevaErrores
import com.example.cafeenlinea.ui.auth.model.errorCorreoRecuperacion
import com.example.cafeenlinea.ui.auth.model.validarPasswordNueva
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PasoRecuperacion { CORREO, CODIGO, LISTO }

data class ForgotPasswordUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val codigo: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    val errorCorreo: Int? = null,
    val errores: PasswordNuevaErrores = PasswordNuevaErrores(),
    val cargando: Boolean = false,
    /** Error del servidor (código vencido, demasiados intentos, sin conexión...). */
    val error: String? = null
)

/**
 * "Olvidé mi contraseña" en dos pasos: 1) el correo recibe un código de 6 dígitos;
 * 2) con el código se pone la contraseña nueva. Las llamadas se inyectan para probarlo.
 */
class ForgotPasswordViewModel(
    private val solicitar: suspend (String) -> Unit = ApiClient::solicitarRecuperacionPassword,
    private val restablecer: suspend (String, String, String) -> Unit = ApiClient::restablecerPassword
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onCorreo(valor: String) = _uiState.update { it.copy(correo = valor, errorCorreo = null, error = null) }
    fun onCodigo(valor: String) = _uiState.update {
        it.copy(codigo = valor.filter(Char::isDigit).take(6), errores = it.errores.copy(codigo = null), error = null)
    }
    fun onNueva(valor: String) = _uiState.update { it.copy(nueva = valor, errores = it.errores.copy(nueva = null), error = null) }
    fun onConfirmar(valor: String) = _uiState.update { it.copy(confirmar = valor, errores = it.errores.copy(confirmar = null), error = null) }

    /** Paso 1 (y "reenviar código" en el paso 2). */
    fun enviarCodigo() {
        val estado = _uiState.value
        if (estado.cargando) return
        val errorCorreo = errorCorreoRecuperacion(estado.correo)
        if (errorCorreo != null) {
            _uiState.update { it.copy(errorCorreo = errorCorreo) }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                solicitar(estado.correo.trim())
                _uiState.update { it.copy(cargando = false, paso = PasoRecuperacion.CODIGO) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = mensaje(e, "mandar el código")) }
            }
        }
    }

    /** Paso 2: código + contraseña nueva. */
    fun restablecer() {
        val estado = _uiState.value
        if (estado.cargando) return
        val errores = validarPasswordNueva(estado.nueva, estado.confirmar, codigo = estado.codigo)
        if (errores.hayErrores) {
            _uiState.update { it.copy(errores = errores) }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                restablecer(estado.correo.trim(), estado.codigo.trim(), estado.nueva)
                _uiState.update { it.copy(cargando = false, paso = PasoRecuperacion.LISTO) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, error = mensaje(e, "cambiar la contraseña")) }
            }
        }
    }

    /** Regresa al paso del correo (por si lo escribió mal). */
    fun cambiarCorreo() = _uiState.update {
        it.copy(paso = PasoRecuperacion.CORREO, codigo = "", error = null, errores = PasswordNuevaErrores())
    }

    // El servidor ya manda mensajes claros (código vencido, demasiados intentos...)
    private fun mensaje(e: Exception, accion: String): String =
        if (e is ApiException && !e.message.isNullOrBlank() && e.codigo != "GRAPHQL_VALIDATION_FAILED") e.message!!
        else mensajeDeError(e, accion)
}
