package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.ui.auth.model.EscuelaSeleccion
import com.example.cafeenlinea.ui.auth.model.RegisterUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Registro de alumnos: solo escuelas del catálogo (las que tienen cafeterías). */
class EscuelaSoloCatalogoTest {

    private val ulsa = Escuela(id = "e1", clave = "ULSA", nombre = "Universidad La Salle", ciudad = "Chihuahua")
    private val vacia = EscuelaSeleccion(soloCatalogo = true).conCatalogo(listOf(ulsa))

    @Test fun `el alumno empieza con la escuela solo de la lista`() {
        assertTrue(RegisterUiState().escuela.soloCatalogo)
    }

    @Test fun `una escuela escrita que no esta en la lista no sirve ni pide ciudad`() {
        val escrita = vacia.conTexto("Prepa Nueva")
        assertFalse(escrita.esNueva)
        assertFalse(escrita.completa)
        val (conError, valida) = escrita.validada()
        assertFalse(valida)
        assertEquals(R.string.register_error_school_pick, conError.error)
        assertNull(conError.ciudadError)
    }

    @Test fun `elegida de la lista si sirve`() {
        val elegida = vacia.conSugerencia(ulsa)
        assertTrue(elegida.completa)
        assertTrue(elegida.validada().second)
    }

    @Test fun `el duenio todavia puede escribir una escuela nueva con su ciudad`() {
        val duenio = EscuelaSeleccion().conCatalogo(listOf(ulsa)).conTexto("Prepa Nueva")
        assertTrue(duenio.esNueva)
        assertFalse(duenio.completa)
        assertTrue(duenio.conCiudad("Delicias").completa)
    }

    @Test fun `en el paso del codigo el boton se activa con 6 digitos`() {
        val estado = RegisterUiState(esperandoCodigo = true, codigo = "12345")
        assertFalse(estado.isButtonEnabled)
        assertTrue(estado.copy(codigo = "123456").isButtonEnabled)
    }
}
