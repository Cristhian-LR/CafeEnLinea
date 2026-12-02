package com.example.cafeenlinea.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cafeenlinea.ui.home.model.iconoDeCategoria
import com.example.cafeenlinea.ui.home.model.tonoDeCategoria

/** Para lo que no se reconoce ni por nombre ni por categoría. */
private const val ICONO_GENERICO = "🍽️"

/** Ilustración del producto: primero por su nombre ("Licuado de fresa"), luego por su categoría. */
fun iconoDeProducto(nombre: String, categoria: String = ""): String =
    iconoDeCategoria(nombre) ?: iconoDeCategoria(categoria) ?: ICONO_GENERICO

/**
 * Foto del producto. Mientras carga, si falla o si el vendedor todavía no le
 * puso foto, se ve un fondo del color de su categoría con su ilustración (como
 * las burbujas de categorías), en lugar de repetir el logo en todo el menú.
 *
 * El [modifier] define tamaño y forma (ej. `.size(104.dp).clip(Formas.pequena)`).
 */
@Composable
fun ProductImage(
    image: String,
    nombre: String,
    modifier: Modifier = Modifier,
    categoria: String = "",
    iconSize: TextUnit = 40.sp
) {
    val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tono = tonoDeCategoria(categoria.ifBlank { nombre })
    val fondo = Color.hsl(tono, saturation = 0.55f, lightness = if (oscuro) 0.26f else 0.88f)

    Box(modifier.background(fondo), contentAlignment = Alignment.Center) {
        Text(iconoDeProducto(nombre, categoria), fontSize = iconSize)
        if (image.isNotBlank()) {
            // Encima de la ilustración: si la foto no carga, se sigue viendo la ilustración
            AsyncImage(
                model = image,
                contentDescription = nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
