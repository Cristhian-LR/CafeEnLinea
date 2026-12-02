package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Dinero
import com.example.cafeenlinea.data.remote.Inventario
import com.example.cafeenlinea.data.remote.Producto
import com.example.cafeenlinea.ui.home.model.Extra
import com.example.cafeenlinea.ui.home.model.para
import com.example.cafeenlinea.ui.home.network.construirMenu
import com.example.cafeenlinea.ui.vendor.model.ProductForm
import com.example.cafeenlinea.ui.vendor.model.alternarAplicaA
import com.example.cafeenlinea.ui.vendor.model.aInput
import com.example.cafeenlinea.ui.vendor.model.categoriasParaExtras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cada extra se ofrece solo en las categorías que eligió el vendedor. */
class ExtrasPorCategoriaTest {

    private val soya = Extra(1, "Bebida de soya", 15.0, "$15.00", aplicaA = listOf("Café", "Licuados"))
    private val queso = Extra(2, "Queso extra", 15.0, "$15.00", aplicaA = listOf("Burritos"))
    private val servilleta = Extra(3, "Salsa extra", 5.0, "$5.00") // sin categorías: en todo el menú

    @Test
    fun `el cafe solo ofrece sus extras y los generales`() {
        assertEquals(listOf(soya, servilleta), listOf(soya, queso, servilleta).para("Café"))
    }

    @Test
    fun `el burrito no ofrece leche de soya`() {
        assertEquals(listOf(queso, servilleta), listOf(soya, queso, servilleta).para("Burritos"))
    }

    @Test
    fun `la categoria se compara sin acentos ni mayusculas`() {
        assertEquals(listOf(soya, servilleta), listOf(soya, queso, servilleta).para("cafe"))
    }

    private fun producto(nombre: String, categoria: String, destacado: Boolean = false, aplicaA: List<String>? = null) =
        Producto(
            id = nombre, nombre = nombre, disponible = true, precio = Dinero(15.0, "MXN"),
            inventario = Inventario(stock = 10, requiereReposicion = false), descripcion = "",
            categoria = categoria, imagenUrl = null, destacado = destacado, etiqueta = "", aplicaA = aplicaA
        )

    @Test
    fun `el menu lleva las categorias de cada extra y la seccion de cada destacado`() {
        val menu = construirMenu(
            "Latosos",
            listOf(
                producto("Americano", "Café", destacado = true),
                producto("Bebida de soya", "Extras", aplicaA = listOf("Café")),
                // Un servidor sin el campo manda null: cuenta como "en todo el menú"
                producto("Queso extra", "Extras", aplicaA = null)
            )
        )
        assertEquals(listOf("Café"), menu.extras.first { it.name == "Bebida de soya" }.aplicaA)
        assertEquals(emptyList<String>(), menu.extras.first { it.name == "Queso extra" }.aplicaA)
        assertEquals("Café", menu.featured.single().section)
    }

    @Test
    fun `las opciones del extra no incluyen Extras ni Combos`() {
        assertEquals(listOf("Café", "Burritos"), categoriasParaExtras(listOf("Café", "Extras", "Burritos", "combos")))
    }

    @Test
    fun `marcar y desmarcar una categoria del extra`() {
        val form = ProductForm(categoria = "Extras")
            .alternarAplicaA("Café")
            .alternarAplicaA("Burritos")
            .alternarAplicaA("cafe")
        assertEquals(listOf("Burritos"), form.aplicaA)
    }

    @Test
    fun `solo los extras mandan sus categorias al servidor`() {
        val extra = ProductForm(nombre = "Soya", precio = "15", categoria = "Extras", aplicaA = listOf("Café"))
        assertTrue(extra.esExtra)
        assertEquals(listOf("Café"), extra.aInput("Extras", null).aplicaA)

        // Si el vendedor lo cambia a otra categoría, las categorías del extra se limpian
        val yaNoEsExtra = extra.copy(categoria = "Bebidas")
        assertFalse(yaNoEsExtra.esExtra)
        assertEquals(emptyList<String>(), yaNoEsExtra.aInput("Bebidas", null).aplicaA)
    }
}
