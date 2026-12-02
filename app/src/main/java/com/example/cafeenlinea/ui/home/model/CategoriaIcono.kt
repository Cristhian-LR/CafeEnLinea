package com.example.cafeenlinea.ui.home.model

import com.example.cafeenlinea.common.TextoBusqueda

/**
 * Ilustración de cada categoría del menú (las burbujas redondas de arriba).
 * Las categorías las escribe el vendedor, así que se reconocen por palabras
 * clave, sin importar acentos ni mayúsculas. El orden importa: lo más
 * específico va primero ("hot dog" antes que "dog", "frappé" antes que "café").
 */
private val ICONOS: List<Pair<List<String>, String>> = listOf(
    listOf("frappe", "malteada", "smoothie", "boba") to "🧋",
    listOf("jugo", "licuado") to "🧃",
    listOf("cafe", "coffee", "espresso", "capuchino", "cappuccino", "latte", "americano") to "☕",
    listOf("bebida", "refresco", "agua", "soda") to "🥤",
    listOf("desayuno", "huevo", "chilaquil", "hotcake", "molletes") to "🍳",
    listOf("burrito") to "🌯",
    listOf("taco", "gringa") to "🌮",
    listOf("hot dog", "hotdog", "jocho", "salchicha") to "🌭",
    listOf("hamburguesa", "burger") to "🍔",
    listOf("torta", "sandwich", "baguette", "sub", "panini", "cuernito") to "🥪",
    listOf("pizza") to "🍕",
    listOf("ensalada", "saludable", "bowl") to "🥗",
    listOf("fruta", "coctel de fruta") to "🍓",
    listOf("galleta", "cookie") to "🍪",
    listOf("dona", "donut") to "🍩",
    listOf("postre", "pastel", "dulce", "pay", "brownie", "helado") to "🍰",
    listOf("pan", "panaderia", "bolleria", "concha", "croissant") to "🥐",
    listOf("papas", "snack", "botana", "frita", "nacho") to "🍟",
    listOf("sushi") to "🍣",
    listOf("pasta", "spaghetti") to "🍝",
    listOf("sopa", "caldo", "ramen") to "🍲",
    listOf("pollo", "alitas", "boneless") to "🍗",
    listOf("quesadilla", "queso") to "🧀",
    listOf("comida", "platillo", "guisado", "corrida") to "🍛",
    listOf("combo", "paquete", "promo") to "🍱",
    listOf("extra", "complemento", "adicional", "agregado") to "✨",
    listOf("te", "tisana", "infusion") to "🍵"
)

/** Emoji de la categoría, o null si no se reconoce (se muestra su inicial). */
fun iconoDeCategoria(categoria: String): String? {
    val texto = TextoBusqueda.normalizar(categoria)
    val palabras = texto.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()
    return ICONOS.firstOrNull { (claves, _) ->
        claves.any { clave ->
            when {
                " " in clave -> texto.contains(clave)
                // Claves cortas ("te", "pan", "pay") completas: "te" no debe atrapar "tequeños"
                clave.length <= 3 -> clave in palabras
                // El resto al inicio de una palabra: "Burritos", "Postres", "Bebidas frías"
                else -> palabras.any { it.startsWith(clave) }
            }
        }
    }?.second
}

/** Inicial para las categorías sin ícono ("Especiales" -> "E"). */
fun inicialDeCategoria(categoria: String): String =
    categoria.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

/**
 * Tono (0..360) del círculo de la categoría. Sale del nombre, así cada categoría
 * conserva su color aunque cambie el orden o se agreguen otras.
 */
fun tonoDeCategoria(categoria: String): Float {
    val clave = TextoBusqueda.normalizar(categoria)
    var h = 7
    for (c in clave) h = h * 31 + c.code
    return ((h % 360) + 360) % 360f
}
