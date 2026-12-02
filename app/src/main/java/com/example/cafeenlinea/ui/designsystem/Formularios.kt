package com.example.cafeenlinea.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.cafeenlinea.R

/*
 * Reglas de los formularios: cada campo lleva etiqueta (el placeholder solo es
 * un ejemplo), los obligatorios llevan " *" y arriba del formulario se explica
 * qué significa el asterisco. Los errores van debajo del campo, en rojo.
 */

/** Etiqueta de un campo obligatorio: "Correo electrónico *". */
fun obligatorio(etiqueta: String): String = "$etiqueta *"

/** "* Campos obligatorios", al inicio del formulario. */
@Composable
fun NotaObligatorios(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.form_required_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
