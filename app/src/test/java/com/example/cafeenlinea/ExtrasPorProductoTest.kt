package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Dinero
import com.example.cafeenlinea.data.remote.Inventario
import com.example.cafeenlinea.data.remote.Producto
import com.example.cafeenlinea.ui.home.model.Extra
import com.example.cafeenlinea.ui.home.model.paraProducto
import com.example.cafeenlinea.ui.home.network.construirMenu
import com.example.cafeenlinea.ui.vendor.model.ProductForm
import com.example.cafeenlinea.ui.vendor.model.aInput
import com.example.cafeenlinea.ui.vendor.model.alternarExtra
import com.example.cafeenlinea.ui.vendor.model.extrasDisponibles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasPorProductoTest {

    private val queso = Extra(1, "Queso extra", 15.0, "$15.00", productId = "x_queso", aplicaA = listOf("Burritos"))
    private val aguacate = Extra(2, "Aguacate", 10.0, "$10.00", productId = "x_aguacate", aplicaA = listOf("Tortas"))
    private val leche = Extra(3, "Leche de soya", 8.0, "$8.00", productId = "x_leche")
    private val extras = listOf(queso, aguacate, leche)

    @Test fun `si el producto tiene extras marcados solo se ofrecen esos`() {
        assertEquals(listOf(aguacate), extras.paraProducto(listOf("x_aguacate"), "Burritos"))
    }

    @Test fun `sin extras marcados se usa la regla de su categoria`() {
        // Queso para Burritos y la leche que va en todo el menú
        assertEquals(listOf(queso, leche), extras.paraProducto(emptyList(), "Burritos"))
    }

    private fun producto(id: String, categoria: String, extras: List<String>? = null, tiempo: Int = 5) = Producto(
        id = id, nombre = id, disponible = true, precio = Dinero(20.0, "MXN"),
        inventario = Inventario(stock = 10, requiereReposicion = false), descripcion = "", categoria = categoria,
        imagenUrl = null, destacado = false, etiqueta = "", tiempoPreparacionMin = tiempo, extras = extras
    )

    @Test fun `el menu del alumno trae el tiempo y los extras de cada producto`() {
        val menu = construirMenu("Latosos", listOf(producto("burrito", "Burritos", listOf("x_queso"), tiempo = 12)))
        val p = menu.sections.single().products.single()
        assertEquals(12, p.prepMin)
        assertEquals(listOf("x_queso"), p.extrasIds)
        // Un servidor viejo no manda extras: lista vacía, se usa la categoría
        val viejo = construirMenu("Latosos", listOf(producto("torta", "Tortas", extras = null)))
        assertTrue(viejo.sections.single().products.single().extrasIds.isEmpty())
    }

    @Test fun `el vendedor marca y desmarca extras`() {
        val form = ProductForm(nombre = "Burrito", categoria = "Burritos")
        val conQueso = form.alternarExtra("x_queso")
        assertEquals(listOf("x_queso"), conQueso.extras)
        assertTrue(conQueso.alternarExtra("x_queso").extras.isEmpty())
    }

    @Test fun `un extra no lleva extras y un producto normal manda los suyos`() {
        val normal = ProductForm(nombre = "Burrito", precio = "35", categoria = "Burritos", extras = listOf("x_queso"))
        assertEquals(listOf("x_queso"), normal.aInput("Burritos", null).extras)
        assertTrue(normal.aInput("Extras", null).extras.isEmpty())
    }

    @Test fun `para elegir extras solo salen los de la categoria Extras y nunca el mismo producto`() {
        val productos = listOf(producto("burrito", "Burritos"), producto("x_queso", "Extras"), producto("x_leche", "extras"))
        assertEquals(listOf("x_queso", "x_leche"), extrasDisponibles(productos, "burrito").map { it.id })
        assertEquals(listOf("x_leche"), extrasDisponibles(productos, "x_queso").map { it.id })
    }
}
