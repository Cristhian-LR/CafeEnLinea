package com.example.cafeenlinea.ui.home.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.common.components.ProductImage
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.model.buildCartItemId
import com.example.cafeenlinea.ui.cart.model.calculateLineTotal
import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.Espacio
import com.example.cafeenlinea.ui.designsystem.Formas
import com.example.cafeenlinea.ui.home.model.Extra
import kotlinx.coroutines.launch

/** Largo máximo de las indicaciones de un producto (el pedido completo admite 200). */
private const val NOTA_PRODUCTO_MAX = 100

/** Datos mínimos del producto o destacado que se muestra en el detalle. */
data class DetailTarget(
    val cartId: String,
    val name: String,
    val description: String,
    val badge: String,
    val sectionNote: String,
    val price: Double,
    val priceText: String,
    val image: String,
    val productId: String = "",
    /** Minutos que tarda en prepararse; 0 = no se sabe. */
    val prepMin: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailSheet(
    target: DetailTarget,
    extras: List<Extra>,
    onDismiss: () -> Unit,
    onAdd: (CartItem) -> Unit
) {
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    var quantity by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }

    val selectedExtras = extras.filter { it.id in selectedIds }
    val total = calculateLineTotal(target.price, selectedExtras, quantity)
    val colors = MaterialTheme.colorScheme

    // Se abre completa: foto, nombre, precio y botón a la vista sin deslizar
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val cerrar: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = colors.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // ---- Foto grande con la manija y el botón de cerrar encima ----
                Box {
                    ProductImage(
                        image = target.image,
                        nombre = target.name,
                        iconSize = 88.sp,
                        modifier = Modifier.fillMaxWidth().height(240.dp)
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = Espacio.s)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(colors.surface.copy(alpha = 0.85f))
                    )
                    Surface(
                        onClick = cerrar,
                        shape = CircleShape,
                        color = colors.surface.copy(alpha = 0.92f),
                        contentColor = colors.onSurface,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Espacio.m)
                            .size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.product_close))
                        }
                    }
                }

                // ---- Nombre, precio, etiquetas y descripción ----
                Column(
                    verticalArrangement = Arrangement.spacedBy(Espacio.s),
                    modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.l)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            target.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(Espacio.m))
                        Text(
                            target.priceText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                    if (target.badge.isNotBlank() || target.prepMin > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Espacio.s),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CafeteriaBadge(target.badge)
                            if (target.prepMin > 0) {
                                Surface(shape = CircleShape, color = colors.surfaceVariant) {
                                    Box(Modifier.padding(horizontal = Espacio.m, vertical = Espacio.xs)) {
                                        TiempoPreparacion(target.prepMin, largo = true)
                                    }
                                }
                            }
                        }
                    }
                    if (target.description.isNotBlank()) {
                        Text(
                            target.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant
                        )
                    }
                    if (target.sectionNote.isNotBlank()) {
                        Text(target.sectionNote, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }

                // ---- Extras: tarjetas que se marcan ----
                if (extras.isNotEmpty()) {
                    EncabezadoSeccion(
                        titulo = stringResource(R.string.product_customize_title),
                        subtitulo = stringResource(R.string.product_customize_hint),
                        etiqueta = stringResource(R.string.product_optional)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Espacio.s),
                        modifier = Modifier.padding(horizontal = Espacio.l)
                    ) {
                        extras.forEach { extra ->
                            val elegido = extra.id in selectedIds
                            TarjetaExtra(extra, elegido) {
                                selectedIds = if (elegido) selectedIds - extra.id else selectedIds + extra.id
                            }
                        }
                    }
                    Spacer(Modifier.height(Espacio.l))
                }

                // ---- Indicaciones para la cocina ----
                EncabezadoSeccion(
                    titulo = stringResource(R.string.product_note_title),
                    subtitulo = null,
                    etiqueta = stringResource(R.string.product_optional)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(NOTA_PRODUCTO_MAX) },
                    placeholder = { Text(stringResource(R.string.product_note_placeholder)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                    supportingText = { Text("${note.length}/$NOTA_PRODUCTO_MAX") },
                    shape = Formas.mediana,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = colors.outlineVariant,
                        focusedBorderColor = colors.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Espacio.l)
                )
                Spacer(Modifier.height(Espacio.m))
            }

            // ---- Barra fija: cantidad y agregar con el total ----
            Surface(color = colors.surface, shadowElevation = 12.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = Espacio.l, vertical = Espacio.m)
                ) {
                    SelectorCantidad(
                        cantidad = quantity,
                        onMenos = { if (quantity > 1) quantity-- },
                        onMas = { if (quantity < 99) quantity++ }
                    )
                    Spacer(Modifier.width(Espacio.m))
                    BotonPrimario(
                        onClick = {
                            onAdd(
                                CartItem(
                                    id = buildCartItemId(target.cartId, selectedExtras),
                                    name = target.name,
                                    price = target.price,
                                    priceText = target.priceText,
                                    image = target.image,
                                    quantity = quantity,
                                    extras = selectedExtras,
                                    note = note.trim(),
                                    productId = target.productId
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Text(stringResource(R.string.product_add), fontWeight = FontWeight.SemiBold)
                        Text("  ·  ", fontWeight = FontWeight.SemiBold)
                        // El total sube o baja con una pequeña animación
                        AnimatedContent(
                            targetState = total,
                            transitionSpec = {
                                val sube = targetState > initialState
                                (slideInVertically { if (sube) it else -it } + fadeIn()) togetherWith
                                    (slideOutVertically { if (sube) -it else it } + fadeOut())
                            },
                            label = "totalProducto"
                        ) { valor ->
                            Text("\$${"%.2f".format(valor)}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncabezadoSeccion(titulo: String, subtitulo: String?, etiqueta: String) {
    Column(Modifier.padding(start = Espacio.l, end = Espacio.l, bottom = Espacio.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    etiqueta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Espacio.m, vertical = Espacio.xs)
                )
            }
        }
        if (subtitulo != null) {
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Un extra como tarjeta: al elegirlo, el borde se pinta y el "+" cambia a ✓. */
@Composable
private fun TarjetaExtra(extra: Extra, elegido: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val borde by animateColorAsState(if (elegido) colors.primary else colors.outlineVariant, label = "bordeExtra")
    val fondo by animateColorAsState(if (elegido) colors.primaryContainer else colors.surface, label = "fondoExtra")
    val circulo by animateColorAsState(if (elegido) colors.primary else colors.surfaceVariant, label = "circuloExtra")
    val estado = stringResource(if (elegido) R.string.product_extra_selected else R.string.product_extra_not_selected)
    Surface(
        onClick = onToggle,
        shape = Formas.mediana,
        color = fondo,
        border = BorderStroke(if (elegido) 2.dp else 1.dp, borde),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                role = Role.Checkbox
                toggleableState = if (elegido) ToggleableState.On else ToggleableState.Off
                stateDescription = estado
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Espacio.m, vertical = Espacio.m)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(circulo)
            ) {
                AnimatedContent(
                    targetState = elegido,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "iconoExtra"
                ) { si ->
                    Icon(
                        if (si) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = null,
                        tint = if (si) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(Espacio.m))
            Text(
                extra.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (elegido) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            Text(
                "+ ${extra.priceText}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (elegido) colors.primary else colors.onSurfaceVariant
            )
        }
    }
}

/** Píldora "− 1 +" para la cantidad. */
@Composable
private fun SelectorCantidad(cantidad: Int, onMenos: () -> Unit, onMas: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val descripcion = stringResource(R.string.product_quantity_a11y, cantidad)
    Surface(shape = CircleShape, color = colors.surfaceVariant, modifier = Modifier.height(52.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenos, enabled = cantidad > 1) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.product_quantity_less))
            }
            AnimatedContent(
                targetState = cantidad,
                transitionSpec = {
                    val sube = targetState > initialState
                    (slideInVertically { if (sube) it else -it } + fadeIn()) togetherWith
                        (slideOutVertically { if (sube) -it else it } + fadeOut())
                },
                label = "cantidadProducto",
                modifier = Modifier.semantics { contentDescription = descripcion }
            ) { n ->
                Text(
                    n.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            IconButton(onClick = onMas, enabled = cantidad < 99) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.product_quantity_more))
            }
        }
    }
}
