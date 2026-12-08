package com.example.cafeenlinea.ui.home.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.AddButton

import com.example.cafeenlinea.common.components.ProductImage
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.home.model.Combo

/**
 * Combo estilo app de comida: tocarlo abre su detalle (extras, nota, cantidad) y
 * el "+" de la foto lo agrega directo al carrito.
 */
@Composable
fun ComboCard(
    combo: Combo,
    onAdd: (CartItem) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .width(220.dp)
            .clip(Formas.mediana)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Espacio.xs)
    ) {
        Box {
            ProductImage(
                image = combo.image,
                nombre = combo.name,
                categoria = "Combo",
                iconSize = 52.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(Formas.mediana)
            )
            AddButton(
                contentDescription = stringResource(R.string.action_add),
                onClick = {
                    onAdd(
                        CartItem(
                            id = "combo_${combo.id}",
                            name = combo.name,
                            price = combo.price,
                            priceText = combo.priceText,
                            image = combo.image,
                            productId = combo.productId
                        )
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Espacio.s)
            )
        }
        Text(
            text = combo.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Espacio.xs)
        )
        Text(
            text = combo.priceText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = combo.includes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
