package com.example.cafeenlinea.ui.auth.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.data.remote.SinConexionException
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.example.cafeenlinea.ui.auth.model.PASSWORD_MIN_LENGTH
import com.example.cafeenlinea.ui.auth.model.RegisterUiState
import com.example.cafeenlinea.ui.auth.model.validarCuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Registro de alumnos contra el backend GraphQL. Si sale bien, el servidor ya
 * devuelve la sesión, así que se guarda igual que en el login y se entra directo.
 */
class RegisterViewModel(application: Application) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private fun str(@StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    private fun str(@StringRes id: Int?): String? = id?.let { str(it, PASSWORD_MIN_LENGTH) }

    init {
        loadEscuelas()
    }

    // ---- Campos ----

    fun onNombreChanged(value: String) =
        _uiState.update { it.copy(nombre = value, nombreError = null, error = null) }

    fun onCorreoChanged(value: String) =
        _uiState.update { it.copy(correo = value, correoError = null, error = null) }

    fun onPasswordChanged(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }

    fun onConfirmPasswordChanged(value: String) =
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, error = null) }

    // ---- Escuela (escrita a mano, con sugerencias del catálogo) ----

    fun loadEscuelas() {
        viewModelScope.launch {
            _uiState.update { it.copy(escuela = it.escuela.cargandoCatalogo()) }
            try {
                val escuelas = ApiClient.escuelasConCafeterias()
                _uiState.update { it.copy(escuela = it.escuela.conCatalogo(escuelas)) }
            } catch (e: Exception) {
                _uiState.update { it.copy(escuela = it.escuela.conErrorCatalogo(mensajeCatalogos(e))) }
            }
        }
    }

    fun onEscuelaTextoChanged(value: String) =
        _uiState.update { it.copy(escuela = it.escuela.conTexto(value), error = null) }

    fun onEscuelaSugeridaSelected(escuela: Escuela) =
        _uiState.update { it.copy(escuela = it.escuela.conSugerencia(escuela), error = null) }

    fun onCiudadChanged(value: String) =
        _uiState.update { it.copy(escuela = it.escuela.conCiudad(value), error = null) }

    fun onAceptaTerminosChanged(value: Boolean) =
        _uiState.update { it.copy(aceptaTerminos = value, terminosError = false, error = null) }

    // ---- Registro: 1) datos y código al correo  2) código y se crea la cuenta ----

    fun onCodigoChanged(value: String) =
        _uiState.update { it.copy(codigo = value.filter(Char::isDigit).take(6), codigoError = null, error = null) }

    /** Regresa a los datos (por ejemplo, si escribió mal el correo). */
    fun editarDatos() = _uiState.update { it.copy(esperandoCodigo = false, codigo = "", codigoError = null, error = null) }

    /** Botón principal: en el primer paso manda el código; en el segundo crea la cuenta. */
    fun register() {
        if (_uiState.value.esperandoCodigo) confirmarCodigo() else enviarCodigo()
    }

    /** Valida los datos y manda el código al correo. También sirve para "reenviar código". */
    fun enviarCodigo() {
        val state = _uiState.value
        if (state.isLoading) return

        val cuenta = validarCuenta(state.nombre, state.correo, state.password, state.confirmPassword)
        val (escuela, escuelaValida) = state.escuela.validada()

        if (cuenta.hayErrores || !escuelaValida || !state.aceptaTerminos) {
            _uiState.update {
                it.copy(
                    nombreError = str(cuenta.nombre),
                    correoError = str(cuenta.correo),
                    passwordError = str(cuenta.password),
                    confirmPasswordError = str(cuenta.confirmPassword),
                    escuela = escuela,
                    terminosError = !state.aceptaTerminos
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                ApiClient.solicitarCodigoRegistro(state.correo.trim(), state.nombre.trim())
                _uiState.update { it.copy(isLoading = false, esperandoCodigo = true, codigo = "", codigoError = null) }
            } catch (e: Exception) {
                manejarError(e)
            }
        }
    }

    /** Con el código del correo se crea la cuenta y se entra directo. */
    private fun confirmarCodigo() {
        val state = _uiState.value
        if (state.isLoading) return
        val escuelaId = state.escuela.seleccionada?.id ?: return editarDatos()
        if (state.codigo.length != 6) {
            _uiState.update { it.copy(codigoError = str(R.string.forgot_error_code)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val sesion = ApiClient.registroAlumno(
                    nombre = state.nombre.trim(),
                    correo = state.correo.trim(),
                    password = state.password,
                    escuelaId = escuelaId,
                    codigo = state.codigo,
                    aceptaTerminos = state.aceptaTerminos
                )
                session.saveSession(sesion.token, sesion.expiraEn, sesion.usuario)
                _uiState.update { it.copy(isLoading = false, isRegistered = true) }
            } catch (e: Exception) {
                manejarError(e)
            }
        }
    }

    private fun manejarError(e: Exception) {
        when (e) {
            is SinConexionException -> {
                _uiState.update { it.copy(isLoading = false, error = str(R.string.error_no_connection)) }
            }
            is ApiException -> when (e.codigo) {
                // El correo ya tiene cuenta: se regresa a los datos para cambiarlo
                "CORREO_DUPLICADO" -> _uiState.update {
                    it.copy(
                        isLoading = false, esperandoCodigo = false,
                        correoError = str(R.string.register_error_email_taken)
                    )
                }
                "CODIGO_INVALIDO", "CODIGO_REQUERIDO" -> _uiState.update {
                    it.copy(isLoading = false, codigoError = e.message)
                }
                else -> _uiState.update { it.copy(isLoading = false, error = mensajeDeError(e, "crear la cuenta")) }
            }
            else -> _uiState.update { it.copy(isLoading = false, error = str(R.string.register_error_generic)) }
        }
    }

    private fun mensajeCatalogos(e: Exception): String =
        if (e is SinConexionException) str(R.string.error_no_connection) else str(R.string.register_error_catalogs)
}
