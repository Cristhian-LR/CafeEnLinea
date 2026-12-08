package com.example.cafeenlinea.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.example.cafeenlinea.ui.designsystem.ColoresEstadoClaro
import com.example.cafeenlinea.ui.designsystem.ColoresEstadoOscuro
import com.example.cafeenlinea.ui.designsystem.LocalColoresEstado
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = GreenLight,
    onPrimary = GreenDarkest,
    primaryContainer = GreenDark,
    onPrimaryContainer = GreenLightest,
    secondary = GreenLightest,
    onSecondary = GreenDarkest,
    secondaryContainer = GreenMedium,
    onSecondaryContainer = GreenLightest,
    tertiary = GreenLightest,
    onTertiary = GreenDarkest,
    tertiaryContainer = GreenDarkest,
    onTertiaryContainer = GreenLightest,
    background = GreenBlack,
    onBackground = GreenLightest,
    surface = GreenBlack,
    onSurface = GreenLightest,
    surfaceVariant = GreenDarkest,
    onSurfaceVariant = GreenLight,
    surfaceContainerLowest = GreenBlack,
    surfaceContainerLow = GreenDarkest,
    surfaceContainer = GreenDarkest,
    surfaceContainerHigh = GreenDarkest,
    surfaceContainerHighest = GreenDark,
    outline = GreenMedium,
    outlineVariant = GreenDark
)

private val LightColorScheme = lightColorScheme(
    primary = GreenDark,
    onPrimary = Color.White,
    primaryContainer = GreenLightest,
    onPrimaryContainer = GreenDarkest,
    secondary = GreenMedium,
    onSecondary = Color.White,
    secondaryContainer = GreenLight,
    onSecondaryContainer = GreenDarkest,
    tertiary = GreenDarkest,
    onTertiary = Color.White,
    tertiaryContainer = GreenLight,
    onTertiaryContainer = GreenDarkest,
    background = GreenWhite,
    onBackground = GreenDarkest,
    surface = GreenWhite,
    onSurface = GreenDarkest,
    surfaceVariant = GreenLightest,
    onSurfaceVariant = GreenMedium,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = GreenWhite,
    surfaceContainer = GreenLightest,
    surfaceContainerHigh = GreenLightest,
    surfaceContainerHighest = GreenLightest,
    outline = GreenLight,
    outlineVariant = GreenLightest
)

// Modo claro de las pantallas de adentro (inicio, pedidos, carrito, perfil):
// "petróleo y mandarina". Botones azul petróleo sobre fondo papel, texto tinta
// y mandarina como acento (pedido listo, código de recogida, avance).
private val SoftLightColorScheme = lightColorScheme(
    primary = Petroleo,
    onPrimary = Color.White,
    primaryContainer = PetroleoClaro,
    onPrimaryContainer = PetroleoProfundo,
    secondary = Pizarra,
    onSecondary = Color.White,
    secondaryContainer = Tinta,         // chips seleccionados y botón activo de la barra
    onSecondaryContainer = Color.White,
    tertiary = Mandarina,               // acento (listo, código, promociones)
    onTertiary = Color.White,
    // Etiquetas, promoción y pastillas de estado: petróleo claro (el durazno con
    // texto café se veía apagado)
    tertiaryContainer = PetroleoClaro,
    onTertiaryContainer = PetroleoProfundo,
    error = Rojo,
    onError = Color.White,
    background = Papel,
    onBackground = Tinta,
    surface = Color.White,
    onSurface = Tinta,
    surfaceVariant = Niebla100,
    onSurfaceVariant = TintaGris,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F1EC),
    surfaceContainer = Color(0xFFEEEDE7), // barra de abajo
    surfaceContainerHigh = Color(0xFFE8E8E2),
    surfaceContainerHighest = Color(0xFFE1E2DC),
    outline = Niebla300,
    outlineVariant = Niebla200
)

// Modo oscuro de las pantallas de adentro: azul noche, botones petróleo claro
// y mandarina clara de acento.
private val SoftDarkColorScheme = darkColorScheme(
    primary = PetroleoNoche,
    onPrimary = Color(0xFF003640),
    primaryContainer = Color(0xFF0B4C59),
    onPrimaryContainer = Color(0xFFBCEAF2),
    secondary = Color(0xFFB4C7CE),
    onSecondary = Color(0xFF1E333B),
    secondaryContainer = NieblaNoche,   // chips seleccionados y botón activo de la barra
    onSecondaryContainer = Tinta,
    tertiary = MandarinaNoche,
    onTertiary = Noche,                 // texto sobre mandarina: azul noche, no café
    tertiaryContainer = Color(0xFF0B4C59),
    onTertiaryContainer = Color(0xFFBCEAF2),
    error = RojoNoche,
    onError = Color(0xFF690005),
    background = Noche,
    onBackground = NieblaNoche,
    surface = Noche,
    onSurface = NieblaNoche,
    surfaceVariant = Noche4,
    onSurfaceVariant = GrisNoche,
    surfaceContainerLowest = Color(0xFF08141A),
    surfaceContainerLow = Noche1,
    surfaceContainer = Noche2,          // barra de abajo
    surfaceContainerHigh = Noche3,      // tarjetas
    surfaceContainerHighest = Noche4,
    outline = Color(0xFF7E9299),
    outlineVariant = Color(0xFF34474E)
)

/**
 * @param softLight usa la paleta "petróleo y mandarina" (pantallas de adentro), en claro y en oscuro.
 * El onboarding pasa false para conservar sus colores originales.
 */
@Composable
fun CafeEnLineaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    softLight: Boolean = true,
    // Dynamic color (Android 12+) is off so the app always uses its own palette
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme && softLight -> SoftDarkColorScheme
        darkTheme -> DarkColorScheme
        softLight -> SoftLightColorScheme
        else -> LightColorScheme
    }

    // Éxito y advertencia (lo que Material no trae) también cambian con el modo oscuro
    CompositionLocalProvider(LocalColoresEstado provides if (darkTheme) ColoresEstadoOscuro else ColoresEstadoClaro) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}