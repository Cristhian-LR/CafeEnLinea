package com.example.cafeenlinea.ui.home.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.home.model.iconoDeCategoria
import com.example.cafeenlinea.ui.home.model.inicialDeCategoria
import com.example.cafeenlinea.ui.home.model.tonoDeCategoria

private val TAMANO_BURBUJA = 64.dp

/**
 * Fila de categorías como en las apps de comida: un círculo de color con su ilustración
 * y el nombre debajo. Tocar una filtra el menú; tocarla otra vez quita el filtro.
 */
@Composable
internal fun CategoryBubbleRow(
    categorias: List<String>,
    seleccionada: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Espacio.l, vertical = Espacio.s),
        horizontalArrangement = Arrangement.spacedBy(Espacio.m),
        modifier = modifier
    ) {
        items(categorias, key = { it }) { nombre ->
            CategoryBubble(nombre = nombre, seleccionada = nombre == seleccionada, onClick = { onSelect(nombre) })
        }
    }
}

@Composable
private fun CategoryBubble(nombre: String, seleccionada: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val oscuro = colors.background.luminance() < 0.5f
    val tono = tonoDeCategoria(nombre)
    // Pastel en claro y tono profundo en oscuro: cada categoría con su color
    val fondo = Color.hsl(tono, saturation = 0.55f, lightness = if (oscuro) 0.28f else 0.87f)
    val tinta = Color.hsl(tono, saturation = 0.5f, lightness = if (oscuro) 0.85f else 0.30f)
    val icono = iconoDeCategoria(nombre)
    val descripcion = if (seleccionada) stringResource(R.string.home_category_selected_a11y, nombre) else nombre

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .clip(Formas.mediana)
            .clickable(onClick = onClick)
            .padding(vertical = Espacio.xs)
            .clearAndSetSemantics {
                contentDescription = descripcion
                role = Role.Tab
                selected = seleccionada
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(TAMANO_BURBUJA)
                .then(
                    if (seleccionada) Modifier.border(3.dp, colors.tertiary, CircleShape) else Modifier
                )
                .padding(if (seleccionada) 4.dp else 0.dp)
                .clip(CircleShape)
                .background(fondo)
        ) {
            if (icono != null) {
                Text(icono, fontSize = if (seleccionada) 26.sp else 30.sp)
            } else {
                Text(
                    inicialDeCategoria(nombre),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tinta
                )
            }
        }
        Spacer(Modifier.height(Espacio.s))
        Text(
            nombre,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
            color = if (seleccionada) colors.onBackground else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
