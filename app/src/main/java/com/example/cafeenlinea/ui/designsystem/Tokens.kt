package com.example.cafeenlinea.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/*
 * Tokens del sistema de diseño de CafeEnLinea. Las pantallas usan estos
 * valores en lugar de números sueltos: si cambia una medida aquí, cambia en
 * toda la app. Todo va en múltiplos de 4.
 */

/** Separaciones (padding, espacio entre elementos y márgenes). */
object Espacio {
    /** Separación pequeña: entre un ícono y su texto, entre líneas de un mismo bloque. */
    val xs = 4.dp
    /** Separación normal entre elementos relacionados. */
    val s = 8.dp
    /** Dentro de tarjetas y entre renglones de una lista. */
    val m = 12.dp
    /** Entre componentes y margen de pantalla. */
    val l = 16.dp
    /** Entre secciones. */
    val xl = 24.dp
    /** Aire alrededor de mensajes centrados (vacío, error). */
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Esquinas. */
object Formas {
    /** Etiquetas, barras de avance y miniaturas. */
    val pequena = RoundedCornerShape(8.dp)
    /** Botones, campos y renglones. */
    val mediana = RoundedCornerShape(12.dp)
    /** Tarjetas y fotos grandes. */
    val grande = RoundedCornerShape(16.dp)
    /** Hojas que suben desde abajo. */
    val hoja = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/** Medidas fijas de componentes. */
object Tamanos {
    /** Alto mínimo de botones y área táctil mínima (regla de Android: 48 × 48 dp). */
    val areaTactil = 48.dp
    val iconoChico = 18.dp
    val icono = 24.dp
    val iconoGrande = 56.dp
}
