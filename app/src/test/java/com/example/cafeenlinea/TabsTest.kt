package com.example.cafeenlinea

import com.example.cafeenlinea.ui.main.contadorCarrito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TabsTest {
    @Test fun `el contador del carrito solo sale con productos y se corta en 99+`() {
        assertNull(contadorCarrito(0))
        assertEquals("3", contadorCarrito(3))
        assertEquals("99", contadorCarrito(99))
        assertEquals("99+", contadorCarrito(150))
    }
}
