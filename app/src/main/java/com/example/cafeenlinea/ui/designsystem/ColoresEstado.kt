package com.example.cafeenlinea.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores con significado que Material no trae: éxito (verde) y advertencia
 * (ámbar). El error (rojo) ya está en MaterialTheme.colorScheme.error.
 * Se usan así: `MaterialTheme.estado.exito`.
 */
@Immutable
data class ColoresEstado(
    val exito: Color,
    val onExito: Color,
    val exitoContenedor: Color,
    val onExitoContenedor: Color,
    val advertencia: Color,
    val onAdvertencia: Color,
    val advertenciaContenedor: Color,
    val onAdvertenciaContenedor: Color
)

val ColoresEstadoClaro = ColoresEstado(
    exito = Color(0xFF2E7D32),
    onExito = Color.White,
    exitoContenedor = Color(0xFFDCEFDF),
    onExitoContenedor = Color(0xFF0D3B12),
    advertencia = Color(0xFF9A5B00),
    onAdvertencia = Color.White,
    advertenciaContenedor = Color(0xFFFFE8C2),
    onAdvertenciaContenedor = Color(0xFF14232B) // tinta, no café
)

val ColoresEstadoOscuro = ColoresEstado(
    exito = Color(0xFF7DD38A),
    onExito = Color(0xFF0B3912),
    exitoContenedor = Color(0xFF1E4D26),
    onExitoContenedor = Color(0xFFC3EFC9),
    advertencia = Color(0xFFFFC266),
    onAdvertencia = Color(0xFF3D2500),
    advertenciaContenedor = Color(0xFF5C3B00),
    onAdvertenciaContenedor = Color(0xFFFFE0B0)
)

val LocalColoresEstado = staticCompositionLocalOf { ColoresEstadoClaro }

/** Colores de éxito y advertencia del tema actual (claro u oscuro). */
val MaterialTheme.estado: ColoresEstado
    @Composable
    @ReadOnlyComposable
    get() = LocalColoresEstado.current
