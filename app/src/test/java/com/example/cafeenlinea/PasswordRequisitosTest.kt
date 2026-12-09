package com.example.cafeenlinea

import com.example.cafeenlinea.ui.auth.model.errorPasswordNueva
import com.example.cafeenlinea.ui.auth.model.requisitosPassword
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contraseña nueva: mínimo 8 caracteres, con al menos una letra y un número (igual que el servidor). */
class PasswordRequisitosTest {

    @Test fun `marca cada requisito por separado`() {
        val r = requisitosPassword("abc")
        assertFalse(r.largo)
        assertTrue(r.letra)
        assertFalse(r.numero)
        assertFalse(r.cumple)
        assertTrue(requisitosPassword("cafe2026").cumple)
    }

    @Test fun `explica qué le falta a la contraseña`() {
        assertEquals(R.string.login_error_password_required, errorPasswordNueva(""))
        assertEquals(R.string.register_error_password_short, errorPasswordNueva("abc12"))
        assertEquals(R.string.register_error_password_weak, errorPasswordNueva("solamenteletras"))
        assertEquals(R.string.register_error_password_weak, errorPasswordNueva("12345678"))
        assertNull(errorPasswordNueva("cafe2026"))
    }
}
