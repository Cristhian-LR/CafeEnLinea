package com.example.cafeenlinea.ui.admin

import androidx.annotation.StringRes
import com.example.cafeenlinea.R
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.data.remote.Moneda

/** Escuelas y monedas: lo demás que administra el equipo de la plataforma. */
interface PlataformaRepository {
    suspend fun escuelas(): List<Escuela>
    suspend fun cambiarEstadoEscuela(escuelaId: String, activa: Boolean): Escuela
    suspend fun monedas(): List<Moneda>
    suspend fun registrarMoneda(codigo: String, nombre: String, simbolo: String, decimales: Int): Moneda
}

object ApiPlataformaRepository : PlataformaRepository {
    override suspend fun escuelas() = ApiClient.escuelasPlataforma()
    override suspend fun cambiarEstadoEscuela(escuelaId: String, activa: Boolean) =
        ApiClient.cambiarEstadoEscuela(escuelaId, activa)
    override suspend fun monedas() = ApiClient.monedas()
    override suspend fun registrarMoneda(codigo: String, nombre: String, simbolo: String, decimales: Int) =
        ApiClient.registrarMoneda(codigo, nombre, simbolo, decimales)
}

/** Secciones de la pantalla del administrador (barra de abajo). */
enum class SeccionAdmin(@StringRes val titulo: Int) {
    NEGOCIOS(R.string.admin_section_businesses),
    ESCUELAS(R.string.admin_section_schools),
    MONEDAS(R.string.admin_section_currencies)
}

// ---------------------------------------------------------------------------
// Escuelas
// ---------------------------------------------------------------------------

/** Una escuela es "activa" si el servidor no dice lo contrario (las de antes no traían el campo). */
val Escuela.estaActiva: Boolean get() = activa != false

/** Busca por nombre, clave o ciudad, sin importar mayúsculas ni acentos. */
fun filtrarEscuelas(escuelas: List<Escuela>, busqueda: String): List<Escuela> {
    val texto = sinAcentos(busqueda.trim())
    val filtradas = if (texto.isEmpty()) escuelas else escuelas.filter { e ->
        listOf(e.nombre, e.clave, e.ciudad).any { sinAcentos(it).contains(texto) }
    }
    // Activas primero, luego por nombre
    return filtradas.sortedWith(compareBy<Escuela> { !it.estaActiva }.thenBy { sinAcentos(it.nombre) })
}

private fun sinAcentos(texto: String): String =
    java.text.Normalizer.normalize(texto.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

data class EscuelasUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val escuelas: List<Escuela> = emptyList(),
    val busqueda: String = "",
    val enProceso: Set<String> = emptySet(),
    /** Escuela a la que se le confirma la suspensión. */
    val porSuspender: Escuela? = null,
    @StringRes val mensaje: Int? = null
) {
    val visibles: List<Escuela> get() = filtrarEscuelas(escuelas, busqueda)
}

// ---------------------------------------------------------------------------
// Monedas
// ---------------------------------------------------------------------------

/** Mismos límites que valida el servidor. */
const val DECIMALES_MAX = 4
const val SIMBOLO_MAX = 5

data class MonedaForm(
    val codigo: String = "",
    val nombre: String = "",
    val simbolo: String = "",
    val decimales: String = "2",
    @StringRes val codigoError: Int? = null,
    @StringRes val nombreError: Int? = null,
    @StringRes val simboloError: Int? = null,
    @StringRes val decimalesError: Int? = null,
    val guardando: Boolean = false,
    val error: String? = null
) {
    /** Marca los errores; devuelve el formulario con errores y si se puede enviar. */
    fun validado(existentes: List<Moneda>): Pair<MonedaForm, Boolean> {
        val codigoLimpio = codigo.trim().uppercase()
        val codigoError = when {
            !Regex("^[A-Z]{3}$").matches(codigoLimpio) -> R.string.admin_currency_error_code
            existentes.any { it.codigo.equals(codigoLimpio, ignoreCase = true) } -> R.string.admin_currency_error_duplicate
            else -> null
        }
        val nombreError = if (nombre.isBlank()) R.string.admin_currency_error_name else null
        val simboloError = if (simbolo.isBlank()) R.string.admin_currency_error_symbol else null
        val dec = decimales.trim().toIntOrNull()
        val decimalesError = if (dec == null || dec !in 0..DECIMALES_MAX) R.string.admin_currency_error_decimals else null
        val conErrores = copy(
            codigo = codigoLimpio,
            codigoError = codigoError,
            nombreError = nombreError,
            simboloError = simboloError,
            decimalesError = decimalesError
        )
        return conErrores to listOf(codigoError, nombreError, simboloError, decimalesError).all { it == null }
    }
}

data class MonedasUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val monedas: List<Moneda> = emptyList(),
    /** Formulario de "Agregar moneda" abierto. */
    val form: MonedaForm? = null,
    @StringRes val mensaje: Int? = null
)
