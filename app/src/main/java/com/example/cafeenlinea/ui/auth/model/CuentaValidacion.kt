package com.example.cafeenlinea.ui.auth.model

import androidx.annotation.StringRes
import com.example.cafeenlinea.R

/** Mismas reglas que valida el servidor: mínimo 8 caracteres, con al menos una letra y un número. */
const val PASSWORD_MIN_LENGTH = 8

/** Cada requisito de la contraseña, para mostrarlos con palomita mientras se escribe. */
data class RequisitosPassword(val largo: Boolean, val letra: Boolean, val numero: Boolean) {
    val cumple: Boolean get() = largo && letra && numero
}

fun requisitosPassword(password: String) = RequisitosPassword(
    largo = password.length >= PASSWORD_MIN_LENGTH,
    letra = password.any(Char::isLetter),
    numero = password.any(Char::isDigit)
)

/** Error de una contraseña nueva; null si cumple las reglas. */
@StringRes
fun errorPasswordNueva(password: String): Int? = when {
    password.isBlank() -> R.string.login_error_password_required
    password.length < PASSWORD_MIN_LENGTH -> R.string.register_error_password_short
    !requisitosPassword(password).cumple -> R.string.register_error_password_weak
    else -> null
}

/** Mismo formato de correo que valida el servidor. */
private val FORMATO_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

fun esCorreoValido(correo: String): Boolean = correo.length <= 254 && FORMATO_CORREO.matches(correo)

/** Errores de los datos de una cuenta (textos de strings.xml). */
data class CuentaErrores(
    @StringRes val nombre: Int? = null,
    @StringRes val correo: Int? = null,
    @StringRes val password: Int? = null,
    @StringRes val confirmPassword: Int? = null
) {
    val hayErrores: Boolean get() = listOf(nombre, correo, password, confirmPassword).any { it != null }
}

/**
 * Valida nombre, correo y contraseña de una cuenta nueva (alumno, dueño o vendedor).
 * [confirmPassword] null = el formulario no pide confirmarla.
 */
fun validarCuenta(nombre: String, correo: String, password: String, confirmPassword: String?): CuentaErrores {
    val correoLimpio = correo.trim()
    return CuentaErrores(
        nombre = if (nombre.isBlank()) R.string.register_error_name_required else null,
        correo = when {
            correoLimpio.isBlank() -> R.string.login_error_email_required
            !esCorreoValido(correoLimpio) -> R.string.register_error_email_invalid
            else -> null
        },
        password = errorPasswordNueva(password),
        confirmPassword = if (confirmPassword != null && confirmPassword != password)
            R.string.register_error_password_mismatch else null
    )
}
