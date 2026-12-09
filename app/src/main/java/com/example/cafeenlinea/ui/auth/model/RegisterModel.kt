package com.example.cafeenlinea.ui.auth.model

/**
 * Estado de la pantalla de registro de alumnos. Mismo patrón que [LoginUiState].
 * La escuela se escribe con sugerencias del catálogo (ver [EscuelaSeleccion]).
 */
data class RegisterUiState(
    val nombre: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmPassword: String = "",

    val nombreError: String? = null,
    val correoError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,

    /** Alumno: solo escuelas del catálogo que ya tienen cafeterías. */
    val escuela: EscuelaSeleccion = EscuelaSeleccion(soloCatalogo = true),

    /** Sin aceptar los términos y el aviso de privacidad no se puede crear la cuenta. */
    val aceptaTerminos: Boolean = false,
    val terminosError: Boolean = false,

    /** Después de llenar los datos se confirma el correo con un código de 6 dígitos. */
    val esperandoCodigo: Boolean = false,
    val codigo: String = "",
    val codigoError: String? = null,

    val isLoading: Boolean = false,
    val error: String? = null,
    val isRegistered: Boolean = false
) {
    val isButtonEnabled: Boolean
        get() = if (esperandoCodigo) codigo.length == 6 && !isLoading
        else nombre.isNotBlank() && correo.isNotBlank() && password.isNotBlank() &&
            confirmPassword.isNotBlank() && escuela.completa && aceptaTerminos && !isLoading
}
