package com.example.cafeenlinea.ui.arranque

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cafeenlinea.R

/**
 * Pantalla de arranque: el nombre "Cafe Online" en letra caligráfica (como el
 * nombre de Uber o BBVA al abrir) sobre el fondo del login, y una barra de carga
 * debajo mientras se despierta el servidor. La de Android 12 queda solo con el
 * fondo para que no se note el cambio.
 */
@Composable
fun ArranqueScreen() {
    val cargando = stringResource(R.string.carga_arranque)
    val nombre = stringResource(R.string.app_display_name)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .semantics { contentDescription = "$nombre. $cargando" },
        contentAlignment = Alignment.Center
    ) {
        // Cursiva del sistema (Dancing Script en la mayoría de los Android): sin archivos extra
        Text(
            text = nombre,
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        // Debajo del nombre, sin moverlo del centro
        LinearProgressIndicator(
            modifier = Modifier
                .offset(y = 56.dp)
                .width(140.dp)
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            strokeCap = StrokeCap.Round
        )
    }
}
