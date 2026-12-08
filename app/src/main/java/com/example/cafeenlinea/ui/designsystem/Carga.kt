package com.example.cafeenlinea.ui.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.common.components.CafeLoading
import kotlinx.coroutines.delay

/**
 * Indicadores de carga de toda la app (uno por caso, siempre iguales):
 * - [CargaPantalla]: pantalla completa, animación de café + qué se está cargando.
 * - [CargaBoton]: dentro de un botón mientras se envía (círculo del color del texto).
 * - [CargaAccion]: junto a una fila mientras se guarda un cambio.
 * - Esqueletos ([EsqueletoMenu], [EsqueletoPedidos]): imitan el contenido mientras llega.
 */

/** Tamaño único de la animación de café en pantalla completa. */
private val TAMANO_CARGA = 96.dp

/** Si tarda más que esto, se avisa que el servidor puede estar despertando (Render gratis). */
private const val AVISO_LENTO_MS = 5_000L

@Composable
fun CargaPantalla(mensaje: String? = null, modifier: Modifier = Modifier) {
    var lento by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(AVISO_LENTO_MS)
        lento = true
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Espacio.xxl)
    ) {
        CafeLoading(size = TAMANO_CARGA, modifier = Modifier.size(TAMANO_CARGA))
        Spacer(Modifier.height(Espacio.m))
        Text(
            text = mensaje ?: stringResource(R.string.carga_general),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        AnimatedVisibility(visible = lento, enter = fadeIn()) {
            Text(
                text = stringResource(R.string.carga_servidor_lento),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Espacio.s)
            )
        }
    }
}

/** Círculo pequeño del color del texto del botón (se ve bien sobre cualquier botón). */
@Composable
fun CargaBoton(modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    val descripcion = stringResource(R.string.carga_general)
    CircularProgressIndicator(
        modifier = modifier
            .size(22.dp)
            .semantics { contentDescription = descripcion },
        color = color,
        strokeWidth = 2.5.dp
    )
}

/** Círculo pequeño en el color principal, para una fila que está guardando un cambio. */
@Composable
fun CargaAccion(modifier: Modifier = Modifier, tamano: Dp = 24.dp) {
    val descripcion = stringResource(R.string.carga_general)
    CircularProgressIndicator(
        modifier = modifier
            .size(tamano)
            .semantics { contentDescription = descripcion },
        color = MaterialTheme.colorScheme.primary,
        strokeWidth = 2.5.dp
    )
}

// ---------------------------------------------------------------------------
// Esqueletos: bloques grises con un brillo que pasa de izquierda a derecha
// ---------------------------------------------------------------------------

/** Fondo de esqueleto con brillo animado. */
fun Modifier.esqueleto(forma: Shape = Formas.mediana): Modifier = composed {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val brillo = MaterialTheme.colorScheme.surface
    val transicion = rememberInfiniteTransition(label = "esqueleto")
    val avance by transicion.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "brillo"
    )
    this
        .clip(forma)
        .background(
            Brush.linearGradient(
                colors = listOf(base, brillo.copy(alpha = 0.9f), base),
                start = Offset(avance * 600f, 0f),
                end = Offset(avance * 600f + 400f, 400f)
            )
        )
}

@Composable
private fun Bloque(ancho: Dp? = null, alto: Dp, forma: Shape = Formas.pequena, modifier: Modifier = Modifier) {
    Box(
        (if (ancho != null) modifier.width(ancho) else modifier.fillMaxWidth())
            .height(alto)
            .esqueleto(forma)
    )
}

/** Imita el menú: buscador, categorías y tarjetas de productos. */
@Composable
fun EsqueletoMenu(modifier: Modifier = Modifier) {
    val descripcion = stringResource(R.string.carga_menu)
    Column(
        verticalArrangement = Arrangement.spacedBy(Espacio.l),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.l, vertical = Espacio.m)
            .semantics { contentDescription = descripcion }
    ) {
        Bloque(alto = 48.dp, forma = Formas.grande)
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
            repeat(4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).esqueleto(CircleShape))
                    Spacer(Modifier.height(Espacio.xs))
                    Bloque(ancho = 52.dp, alto = 10.dp)
                }
            }
        }
        Bloque(ancho = 140.dp, alto = 20.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
            repeat(2) { Box(Modifier.size(width = 200.dp, height = 140.dp).esqueleto()) }
        }
        repeat(4) { TarjetaEsqueleto() }
    }
}

/** Imita la lista de "Mis pedidos". */
@Composable
fun EsqueletoPedidos(modifier: Modifier = Modifier) {
    val descripcion = stringResource(R.string.carga_pedidos)
    Column(
        verticalArrangement = Arrangement.spacedBy(Espacio.m),
        modifier = modifier
            .fillMaxWidth()
            .padding(Espacio.l)
            .semantics { contentDescription = descripcion }
    ) {
        repeat(4) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Espacio.s),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Formas.mediana)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(Espacio.l)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bloque(ancho = 90.dp, alto = 18.dp)
                    Spacer(Modifier.weight(1f))
                    Bloque(ancho = 80.dp, alto = 24.dp, forma = Formas.grande)
                }
                Bloque(ancho = 160.dp, alto = 12.dp)
                Bloque(alto = 12.dp)
                Bloque(ancho = 70.dp, alto = 16.dp)
            }
        }
    }
}

@Composable
private fun TarjetaEsqueleto() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
            Bloque(ancho = 150.dp, alto = 16.dp)
            Bloque(alto = 12.dp)
            Bloque(ancho = 60.dp, alto = 14.dp)
        }
        Spacer(Modifier.width(Espacio.m))
        Box(Modifier.size(88.dp).esqueleto())
    }
}
