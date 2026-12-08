package com.example.cafeenlinea.ui.cart.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario

import com.example.cafeenlinea.common.components.ProductImage
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.res.pluralStringResource
import com.example.cafeenlinea.ui.cart.viewmodel.EstimacionUi
import com.example.cafeenlinea.ui.orders.model.isoMillis
import com.example.cafeenlinea.ui.orders.view.formatTime
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.common.components.CafeLoading
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.viewmodel.CartViewModel
import androidx.compose.ui.res.stringResource
import com.example.cafeenlinea.R

/**
 * Pantalla del carrito. Solo dibuja: recibe el [CartViewModel] compartido con
 * el Home, así que refleja en tiempo real lo que se va agregando.
 *
 * C03: Sustituye estado de carga al confirmar pedido por animación CafeLoading.
 *
 * @param onCheckout Lo llama "Confirmar pedido". MainScreen le pasa
 *   [CartViewModel.confirmOrder] con el usuario y la cafetería de la sesión.
 * @param onSeguirComprando Botón del carrito vacío: regresa al menú.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartView(
    cartViewModel: CartViewModel,
    onCheckout: () -> Unit = {},
    onSeguirComprando: () -> Unit = {}
) {
    val items by cartViewModel.items.collectAsState()
    val isSubmitting by cartViewModel.isSubmitting.collectAsState()
    val checkoutError by cartViewModel.checkoutError.collectAsState()
    val cafeteria by cartViewModel.cafeteria.collectAsState()
    val notaGeneral by cartViewModel.notaGeneral.collectAsState()
    val estimacion by cartViewModel.estimacion.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val quitado by cartViewModel.quitado.collectAsState()

    // Al quitar un producto se ofrece "Deshacer" (no se pierde por un toque accidental)
    val textoQuitado = quitado?.let { stringResource(R.string.cart_item_removed, it.item.name) }
    val textoDeshacer = stringResource(R.string.cart_undo)
    LaunchedEffect(quitado) {
        if (quitado == null || textoQuitado == null) return@LaunchedEffect
        val resultado = snackbarHostState.showSnackbar(
            message = textoQuitado,
            actionLabel = textoDeshacer,
            duration = SnackbarDuration.Short
        )
        if (resultado == SnackbarResult.ActionPerformed) cartViewModel.deshacerQuitar()
        else cartViewModel.olvidarQuitado()
    }

    // Hora de recogida: al abrir el carrito y cada vez que cambian los productos
    // (la espera junta varios toques seguidos de +/− en una sola consulta)
    LaunchedEffect(items) {
        cartViewModel.actualizarEstimacion(esperarMs = 400)
    }

    // Si falla confirmar el pedido, avisa y conserva el carrito
    LaunchedEffect(checkoutError) {
        checkoutError?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            cartViewModel.clearCheckoutError()
        }
    }

    Scaffold(
        // Con el teclado abierto (nota para la cocina) el carrito se recorre hacia arriba
        modifier = Modifier.imePadding(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.cart_title)) }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (items.isNotEmpty()) {
                Column(modifier = Modifier.padding(Espacio.l)) {
                    PickupEstimate(estimacion)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.cart_total), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$${"%.2f".format(cartViewModel.currentTotal())}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    BotonPrimario(
                        onClick = onCheckout,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Espacio.m)
                    ) {
                        if (isSubmitting) {
                            CafeLoading(size = 28.dp)
                        } else {
                            Text(stringResource(R.string.cart_confirm))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (items.isEmpty()) {
                CarritoVacio(onSeguirComprando, Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(Espacio.l),
                    verticalArrangement = Arrangement.spacedBy(Espacio.m)
                ) {
                    cafeteria?.let { caf ->
                        item(key = "cafeteria") {
                            Text(
                                stringResource(R.string.cart_from_cafeteria, caf.nombre),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(items, key = { it.id }) { item ->
                        CartItemRow(
                            item = item,
                            enabled = !isSubmitting,
                            onIncrease = { cartViewModel.increaseQuantity(item.id) },
                            onDecrease = { cartViewModel.decreaseQuantity(item.id) },
                            onRemove = { cartViewModel.removeItem(item.id) }
                        )
                    }
                    item(key = "nota_general") {
                        OutlinedTextField(
                            value = notaGeneral,
                            onValueChange = cartViewModel::onNotaGeneralChanged,
                            enabled = !isSubmitting,
                            label = { Text(stringResource(R.string.cart_notes_label)) },
                            placeholder = { Text(stringResource(R.string.cart_notes_hint)) },
                            supportingText = { Text(stringResource(R.string.cart_notes_support)) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    enabled: Boolean,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Espacio.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductImage(
                image = item.image,
                nombre = item.name,
                iconSize = 26.sp,
                modifier = Modifier
                    .size(56.dp)
                    .clip(Formas.mediana)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Espacio.m)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // C05: extras elegidos
                if (item.extras.isNotEmpty()) {
                    Text(
                        text = "+ " + item.extras.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // C05: nota libre
                if (item.note.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.cart_item_note, item.note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // C05: precio de una pieza (base + extras)
                Text(
                    text = "$" + String.format("%.2f", item.unitPrice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrease, enabled = enabled) {
                    Text("–", style = MaterialTheme.typography.titleLarge)
                }
                Text("${item.quantity}", modifier = Modifier.padding(horizontal = Espacio.xs))
                IconButton(onClick = onIncrease, enabled = enabled) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

/** "Recógelo a las 10:25 (en 15 min) · 2 pedidos antes que el tuyo". No bloquea el pedido si falla. */
@Composable
private fun PickupEstimate(estado: EstimacionUi) {
    val colors = MaterialTheme.colorScheme
    val estimacion = estado.estimacion
    val texto = when {
        estimacion != null -> {
            val hora = isoMillis(estimacion.horaRecogida)?.let { formatTime(it) }
            if (hora != null) stringResource(R.string.cart_pickup_estimate, hora, estimacion.tiempoEstimadoMin)
            else stringResource(R.string.cart_pickup_minutes, estimacion.tiempoEstimadoMin)
        }
        estado.cargando -> stringResource(R.string.cart_pickup_loading)
        else -> return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Espacio.m)
    ) {
        Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.tertiary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Espacio.s))
        Column {
            Text(texto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (estimacion != null && estimacion.pedidosEnCola > 0) {
                Text(
                    pluralStringResource(R.plurals.cart_pickup_queue, estimacion.pedidosEnCola, estimacion.pedidosEnCola),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (estimacion != null) {
                Text(
                    stringResource(R.string.cart_pickup_starts),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}


/** Carrito vacío: dibujo, explicación y un botón para regresar al menú. */
@Composable
private fun CarritoVacio(onSeguirComprando: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = Espacio.xxl)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer)
        ) {
            Icon(
                Icons.Outlined.ShoppingCart,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(56.dp)
            )
        }
        Spacer(Modifier.height(Espacio.l))
        Text(
            stringResource(R.string.cart_empty),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground
        )
        Spacer(Modifier.height(Espacio.xs))
        Text(
            stringResource(R.string.cart_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Espacio.l))
        BotonPrimario(onClick = onSeguirComprando, modifier = Modifier.height(50.dp)) {
            Text(stringResource(R.string.cart_keep_shopping))
        }
    }
}
