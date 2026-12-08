package com.example.cafeenlinea.ui.cart.data

import android.content.Context
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.viewmodel.CarritoCafeteria
import com.google.gson.Gson

/** Lo que se guarda del carrito para no perderlo al cerrar la app. */
data class CarritoGuardado(
    val cafeteria: CarritoCafeteria?,
    val items: List<CartItem>,
    val nota: String
)

/** Dónde se guarda el carrito. En las pruebas se usa uno en memoria. */
interface CarritoAlmacen {
    fun cargar(): CarritoGuardado?
    fun guardar(carrito: CarritoGuardado)
}

/**
 * Guarda el carrito en el teléfono, uno por cuenta: si otra persona entra en
 * el mismo teléfono, no ve el carrito de la anterior.
 */
class CarritoPreferencias(context: Context, usuarioId: String?) : CarritoAlmacen {
    private val prefs = context.applicationContext.getSharedPreferences("carrito", Context.MODE_PRIVATE)
    private val clave = "carrito_${usuarioId ?: "sin_sesion"}"
    private val gson = Gson()

    override fun cargar(): CarritoGuardado? =
        // Si lo guardado no se puede leer (versión vieja), se empieza con el carrito vacío
        runCatching { gson.fromJson(prefs.getString(clave, null), CarritoGuardado::class.java) }
            .getOrNull()
            ?.takeIf { it.items != null }

    override fun guardar(carrito: CarritoGuardado) {
        if (carrito.items.isEmpty() && carrito.nota.isBlank()) {
            prefs.edit().remove(clave).apply()
        } else {
            prefs.edit().putString(clave, gson.toJson(carrito)).apply()
        }
    }
}
