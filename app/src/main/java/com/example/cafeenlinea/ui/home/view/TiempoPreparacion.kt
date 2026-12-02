package com.example.cafeenlinea.ui.home.view

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.designsystem.Espacio
import com.example.cafeenlinea.ui.designsystem.Tamanos

/**
 * "⏱ 8 min": lo que tarda en prepararse el producto. Lo pone el dueño o el
 * vendedor; la hora real de recogida además suma los pedidos que van antes.
 */
@Composable
internal fun TiempoPreparacion(minutos: Int, largo: Boolean = false) {
    val descripcion = stringResource(R.string.home_prep_time_a11y, minutos)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = descripcion }
    ) {
        Icon(
            Icons.Filled.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Tamanos.iconoChico)
        )
        Spacer(Modifier.width(Espacio.xs))
        Text(
            stringResource(if (largo) R.string.home_prep_time_long else R.string.home_prep_time, minutos),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
