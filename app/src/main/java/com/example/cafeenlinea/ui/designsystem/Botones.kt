package com.example.cafeenlinea.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/*
 * Los cuatro botones de la app. Todos miden al menos 48 dp de alto (área táctil
 * de Android), tienen la misma forma (Formas.mediana), muestran un estado
 * deshabilitado distinto y el efecto al presionarlos lo pone Material.
 *
 *   BotonPrimario   la acción principal de la pantalla (una por pantalla)
 *   BotonSecundario acciones complementarias
 *   BotonTexto      acciones menores ("Ver más", "Cancelar" en diálogos)
 *   BotonPeligro    acciones destructivas (cerrar sesión, cancelar pedido)
 */

private val PaddingBoton = PaddingValues(horizontal = Espacio.xl, vertical = Espacio.m)

@Composable
fun BotonPrimario(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Tamanos.areaTactil),
        enabled = enabled,
        shape = Formas.mediana,
        colors = colors,
        contentPadding = PaddingBoton,
        content = content
    )
}

@Composable
fun BotonSecundario(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Tamanos.areaTactil),
        enabled = enabled,
        shape = Formas.mediana,
        colors = colors,
        border = border,
        contentPadding = PaddingBoton,
        content = content
    )
}

@Composable
fun BotonTexto(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Tamanos.areaTactil),
        enabled = enabled,
        shape = Formas.mediana,
        colors = colors,
        content = content
    )
}

/** Rojo de error: solo para lo que borra, cancela o cierra. */
@Composable
fun BotonPeligro(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Tamanos.areaTactil),
        enabled = enabled,
        shape = Formas.mediana,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.error,
            contentColor = colors.onError,
            disabledContainerColor = colors.error.copy(alpha = 0.4f),
            disabledContentColor = colors.onError.copy(alpha = 0.7f)
        ),
        contentPadding = PaddingBoton,
        content = content
    )
}
