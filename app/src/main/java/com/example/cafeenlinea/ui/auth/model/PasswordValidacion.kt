package com.example.cafeenlinea.ui.auth.model

import androidx.annotation.StringRes
import com.example.cafeenlinea.R

/** Errores al poner una contraseña nueva (recuperar o cambiar desde el Perfil). */
data class PasswordNuevaErrores(
    @StringRes val actual: Int? = null,
    @StringRes val codigo: Int? = null,
    @StringRes val nueva: Int? = null,
    @StringRes val confirmar: Int? = null
) {
    val hayErrores: Boolean get() = listOf(actual, codigo, nueva, confirmar).any { it != null }
}

/** El código que llega por correo: exactamente 6 dígitos. */
fun esCodigoValido(codigo: String): Boolean = codigo.trim().let { it.length == 6 && it.all(Char::isDigit) }

/** Correo para pedir el código. null si está bien. */
@StringRes
fun errorCorreoRecuperacion(correo: String): Int? = when {
    correo.isBlank() -> R.string.login_error_email_required
    !esCorreoValido(correo.trim()) -> R.string.register_error_email_invalid
    else -> null
}

/**
 * Valida la contraseña nueva. [codigo] solo al recuperar con el correo; [actual]
 * solo al cambiarla desde el Perfil (null = ese campo no está en el formulario).
 */
fun validarPasswordNueva(
    nueva: String,
    confirmar: String,
    codigo: String? = null,
    actual: String? = null
): PasswordNuevaErrores = PasswordNuevaErrores(
    actual = if (actual != null && actual.isBlank()) R.string.account_error_current_required else null,
    codigo = if (codigo != null && !esCodigoValido(codigo)) R.string.forgot_error_code else null,
    nueva = when {
        nueva.isBlank() -> R.string.login_error_password_required
        nueva.length < PASSWORD_MIN_LENGTH -> R.string.register_error_password_short
        actual != null && nueva == actual -> R.string.account_error_same_password
        else -> null
    },
    confirmar = if (confirmar != nueva) R.string.register_error_password_mismatch else null
)

/** Mismo máximo que valida el servidor para el nombre. */
const val NOMBRE_MAX_LENGTH = 80

/** Nombre nuevo desde el Perfil. null si está bien. */
@StringRes
fun errorNombrePerfil(nombre: String): Int? = when {
    nombre.isBlank() -> R.string.register_error_name_required
    nombre.trim().replace(Regex("\\s+"), " ").length > NOMBRE_MAX_LENGTH -> R.string.account_error_name_long
    else -> null
}
