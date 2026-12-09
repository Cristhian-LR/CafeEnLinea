package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.ui.auth.model.BusinessRegisterUiState
import com.example.cafeenlinea.ui.auth.model.EscuelaSeleccion
import com.example.cafeenlinea.ui.auth.model.RegisterUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminosRegistroTest {

    // --- Términos y condiciones en el registro ---

    private val ulsa = Escuela(id = "e1", clave = "ULSA", nombre = "Universidad La Salle", ciudad = "Chihuahua")
    private val escuelaElegida = EscuelaSeleccion().conCatalogo(listOf(ulsa)).conSugerencia(ulsa)

    private val alumnoLleno = RegisterUiState(
        nombre = "Ana", correo = "ana@ulsa.mx", password = "Clave1234!", confirmPassword = "Clave1234!",
        escuela = escuelaElegida
    )

    @Test fun `sin aceptar los terminos no se puede crear la cuenta`() {
        assertFalse(alumnoLleno.isButtonEnabled)
        assertTrue(alumnoLleno.copy(aceptaTerminos = true).isButtonEnabled)
    }

    @Test fun `el duenio tambien debe aceptar los terminos`() {
        val duenio = BusinessRegisterUiState(
            nombreNegocio = "Tortas Lupe", nombre = "Lupe", correo = "lupe@x.mx",
            password = "secreto12", confirmPassword = "secreto12",
            escuela = escuelaElegida
        )
        assertFalse(duenio.isButtonEnabled)
        val (validado, ok) = duenio.validado()
        assertFalse(ok)
        assertTrue(validado.terminosError)
        assertTrue(duenio.copy(aceptaTerminos = true).isButtonEnabled)
    }
}
