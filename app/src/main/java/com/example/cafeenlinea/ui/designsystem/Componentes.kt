package com.example.cafeenlinea.ui.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.cafeenlinea.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * Componentes compartidos de CafeEnLinea: encabezado, barra de abajo, buscador,
 * chips, botón "+" e interruptor. Toman colores, letras y medidas del tema y de
 * los tokens (Espacio, Formas, Tamanos), así que funcionan en claro y en oscuro.
 */

/** Encabezado de pantalla: título grande alineado a la izquierda, sin color de fondo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val background = MaterialTheme.colorScheme.background
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            scrolledContainerColor = background
        )
    )
}

/** Barra de abajo plana: fondo del tema, línea fina arriba y sin la "píldora" de Material. */
@Composable
fun AppNavigationBar(content: @Composable RowScope.() -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            content = content
        )
    }
}

/**
 * Colores de cada pestaña: la activa en petróleo con su "píldora" de fondo (se
 * distingue de un vistazo); las demás en gris.
 */
@Composable
fun appNavigationBarItemColors(): NavigationBarItemColors {
    val colors = MaterialTheme.colorScheme
    return NavigationBarItemDefaults.colors(
        selectedIconColor = colors.onPrimaryContainer,
        selectedTextColor = colors.primary,
        indicatorColor = colors.primaryContainer,
        unselectedIconColor = colors.onSurfaceVariant,
        unselectedTextColor = colors.onSurfaceVariant
    )
}

/** Buscador relleno en forma de píldora, sin borde. */
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = colors.onSurface,
            focusedLeadingIconColor = colors.onSurface,
            unfocusedLeadingIconColor = colors.onSurface
        )
    )
}

/** Chip de filtro en píldora: seleccionado en negro (blanco en modo oscuro), los demás en gris. */
@Composable
fun AppChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        shape = CircleShape,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceVariant,
            labelColor = colors.onSurface,
            selectedContainerColor = colors.secondaryContainer,
            selectedLabelColor = colors.onSecondaryContainer
        )
    )
}

/** Botón redondo "+" que va encima de la foto del producto, como en las apps de comida. */
@Composable
fun AddButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Al tocarlo: rebota, se pone del color principal, cambia a ✓ un momento y vibra un poco
    var agregado by remember { mutableStateOf(false) }
    val escala = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val fondo by animateColorAsState(if (agregado) colors.primary else colors.surface, label = "fondoAgregar")
    val contenido by animateColorAsState(if (agregado) colors.onPrimary else colors.onSurface, label = "iconoAgregar")
    LaunchedEffect(agregado) {
        if (agregado) {
            delay(1_100)
            agregado = false
        }
    }
    val descripcion = if (agregado) stringResource(R.string.cart_added) else contentDescription

    Surface(
        onClick = {
            onClick()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            agregado = true
            scope.launch {
                escala.snapTo(1f)
                escala.animateTo(1.3f, tween(durationMillis = 90))
                escala.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
            }
        },
        shape = CircleShape,
        color = fondo,
        contentColor = contenido,
        shadowElevation = 4.dp,
        modifier = modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            }
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = agregado,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                label = "iconoAgregar"
            ) { listo ->
                Icon(
                    if (listo) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = descripcion,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Interruptor con el color de acento cuando está encendido. */
@Composable
fun appSwitchColors(): SwitchColors {
    val colors = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = colors.surface,
        checkedTrackColor = colors.tertiary,
        checkedBorderColor = colors.tertiary,
        uncheckedThumbColor = colors.surface,
        uncheckedTrackColor = colors.outline,
        uncheckedBorderColor = colors.outline
    )
}

