package com.example.cafeenlinea.ui.home.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonSecundario

import com.example.cafeenlinea.common.components.ProductImage
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.model.buildCartItemId
import com.example.cafeenlinea.ui.cart.model.calculateLineTotal
import com.example.cafeenlinea.ui.home.model.Extra
import androidx.compose.ui.res.stringResource
import com.example.cafeenlinea.R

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
    var quantity by remember { mutableStateOf(1) }
    var note by remember { mutableStateOf("") }

    val selectedExtras = extras.filter { it.id in selectedIds }
    val total = calculateLineTotal(target.price, selectedExtras, quantity)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Espacio.l)
                .padding(bottom = Espacio.xl),
            verticalArrangement = Arrangement.spacedBy(Espacio.m)
        ) {
            ProductImage(
                image = target.image,
                nombre = target.name,
                iconSize = 72.sp,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(Formas.mediana)
            )
            Text(target.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            CafeteriaBadge(target.badge)
            if (target.prepMin > 0) {
                TiempoPreparacion(target.prepMin, largo = true)
            }
            if (target.description.isNotBlank()) {
                Text(target.description, style = MaterialTheme.typography.bodyMedium)
            }
            if (target.sectionNote.isNotBlank()) {
                Text(
                    target.sectionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (extras.isNotEmpty()) {
                Text(stringResource(R.string.product_extras), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                extras.forEach { extra ->
                    val checked = extra.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - extra.id else selectedIds + extra.id
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(extra.name, modifier = Modifier.weight(1f).padding(start = Espacio.s))
                        Text(extra.priceText, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.product_note_label)) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonSecundario(onClick = { if (quantity > 1) quantity-- }) { Text("−") }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = Espacio.xl)
                )
                BotonSecundario(onClick = { quantity++ }) { Text("+") }
            }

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
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.product_add_to_cart, "\$${"%.2f".format(total)}"))
            }
        }
    }
}