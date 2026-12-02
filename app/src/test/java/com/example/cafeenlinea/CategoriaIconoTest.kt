package com.example.cafeenlinea

import com.example.cafeenlinea.ui.home.model.iconoDeCategoria
import com.example.cafeenlinea.ui.home.model.inicialDeCategoria
import com.example.cafeenlinea.ui.home.model.tonoDeCategoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriaIconoTest {

    @Test fun `reconoce categorias comunes con plurales, acentos y mayusculas`() {
        assertEquals("☕", iconoDeCategoria("Café"))
        assertEquals("☕", iconoDeCategoria("CAFÉS calientes"))
        assertEquals("🌯", iconoDeCategoria("Burritos"))
        assertEquals("🍰", iconoDeCategoria("Postres"))
        assertEquals("🥤", iconoDeCategoria("Bebidas frías"))
        assertEquals("🥪", iconoDeCategoria("Tortas"))
        assertEquals("🌭", iconoDeCategoria("Hot dogs"))
        assertEquals("✨", iconoDeCategoria("Extras"))
    }

    @Test fun `lo especifico gana a lo general`() {
        assertEquals("🧋", iconoDeCategoria("Frappé de café"))
    }

    @Test fun `las claves cortas no atrapan otras palabras`() {
        assertEquals("🍵", iconoDeCategoria("Té"))
        assertNull(iconoDeCategoria("Tequeños"))
        assertEquals("🥪", iconoDeCategoria("Panini"))
    }

    @Test fun `sin icono se usa la inicial`() {
        assertNull(iconoDeCategoria("Especiales del chef"))
        assertEquals("E", inicialDeCategoria("  especiales"))
        assertEquals("?", inicialDeCategoria("   "))
    }

    @Test fun `cada categoria conserva su color`() {
        assertEquals(tonoDeCategoria("Café"), tonoDeCategoria("cafe"))
        assertTrue(tonoDeCategoria("Burritos") in 0f..360f)
    }
}
