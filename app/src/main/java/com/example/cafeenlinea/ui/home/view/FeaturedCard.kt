package com.example.cafeenlinea.ui.home.view

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.AddButton

import com.example.cafeenlinea.common.components.ProductImage
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.home.model.FeaturedItem

/** Destacado estilo app de comida: foto grande con "+" encima y los datos debajo, sin tarjeta. */
@Composable
fun FeaturedCard(
    item: FeaturedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(240.dp)
            .clip(Formas.mediana)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Espacio.xs)
    ) {
        Box {
            ProductImage(
                image = item.image,
                nombre = item.name,
                categoria = item.section,
                iconSize = 56.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(Formas.mediana)
            )
            AddButton(
                contentDescription = stringResource(R.string.action_add),
                onClick = onClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Espacio.s)
            )
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Espacio.xs)
        )
        Text(
            text = item.priceText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (item.prepMin > 0) TiempoPreparacion(item.prepMin)
        CafeteriaBadge(item.badge)
    }
}
