package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Dinero
import com.example.cafeenlinea.data.remote.Inventario
import com.example.cafeenlinea.data.remote.Producto
import com.example.cafeenlinea.ui.home.network.construirMenu
import com.example.cafeenlinea.ui.vendor.model.ProductForm
import com.example.cafeenlinea.ui.vendor.model.aInput
import com.example.cafeenlinea.ui.vendor.model.validar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SinPreparacionTest {

    private fun producto(id: String, sinPreparacion: Boolean?) = Producto(
        id = id, nombre = id, disponible = true, precio = Dinero(15.0, "MXN"),
        inventario = Inventario(stock = 50, requiereReposicion = false), descripcion = "", categoria = "Bebidas",
        imagenUrl = null, destacado = false, etiqueta = "", tiempoPreparacionMin = 3, sinPreparacion = sinPreparacion
    )

    @Test fun `un producto ya listo no muestra tiempo en el menu`() {
        val menu = construirMenu("Latosos", listOf(producto("agua", true), producto("frappe", false)))
        val porId = menu.sections.single().products.associateBy { it.productId }
        assertEquals(0, porId.getValue("agua").prepMin)
        assertEquals(3, porId.getValue("frappe").prepMin)
    }

    @Test fun `un servidor viejo sin el campo muestra el tiempo como antes`() {
        val menu = construirMenu("Latosos", listOf(producto("agua", null)))
        assertEquals(3, menu.sections.single().products.single().prepMin)
    }

    @Test fun `si ya esta listo no se pide tiempo de preparacion`() {
        val form = ProductForm(nombre = "Agua", precio = "15", categoria = "Bebidas", tiempoPreparacion = "", sinPreparacion = true)
        assertNull(form.validar().tiempo)
        val input = form.aInput("Bebidas", null)
        assertTrue(input.sinPreparacion)
        assertEquals(5, input.tiempoPreparacionMin)
    }

    @Test fun `si se prepara el tiempo sigue siendo obligatorio`() {
        val form = ProductForm(nombre = "Torta", precio = "45", categoria = "Tortas", tiempoPreparacion = "")
        assertTrue(form.validar().tiempo != null)
        assertFalse(form.copy(tiempoPreparacion = "8").aInput("Tortas", null).sinPreparacion)
    }

    @Test fun `al editar se carga la marca del producto`() {
        assertTrue(ProductForm.desde(producto("agua", true)).sinPreparacion)
        assertFalse(ProductForm.desde(producto("agua", null)).sinPreparacion)
    }
}
