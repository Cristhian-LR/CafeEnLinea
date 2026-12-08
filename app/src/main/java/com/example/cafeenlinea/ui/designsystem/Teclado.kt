package com.example.cafeenlinea.ui.designsystem

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Tocar cualquier parte que no sea un campo ni un botón quita el foco y cierra el
 * teclado. Se pone una sola vez en la raíz de la app: los toques que ya usa otro
 * elemento (botones, campos, listas al deslizar) no llegan aquí.
 */
@Composable
fun Modifier.cerrarTecladoAlTocarFuera(): Modifier {
    val focusManager = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    return pointerInput(Unit) {
        detectTapGestures(onTap = {
            focusManager.clearFocus()
            teclado?.hide()
        })
    }
}
