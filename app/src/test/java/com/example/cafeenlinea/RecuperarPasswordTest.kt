package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.ui.auth.model.errorCorreoRecuperacion
import com.example.cafeenlinea.ui.auth.model.errorNombrePerfil
import com.example.cafeenlinea.ui.auth.model.esCodigoValido
import com.example.cafeenlinea.ui.auth.model.validarPasswordNueva
import com.example.cafeenlinea.ui.auth.viewmodel.ForgotPasswordViewModel
import com.example.cafeenlinea.ui.auth.viewmodel.PasoRecuperacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarPasswordTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    // ---- Validaciones ----

    @Test fun `el codigo son exactamente 6 digitos`() {
        assertTrue(esCodigoValido("004213"))
        assertTrue(esCodigoValido(" 123456 "))
        assertFalse(esCodigoValido("12345"))
        assertFalse(esCodigoValido("12345a"))
    }

    @Test fun `el correo para recuperar se valida antes de mandarlo`() {
        assertEquals(R.string.login_error_email_required, errorCorreoRecuperacion(" "))
        assertEquals(R.string.register_error_email_invalid, errorCorreoRecuperacion("ana@"))
        assertNull(errorCorreoRecuperacion("ana@ulsa.mx"))
    }

    @Test fun `contrasena nueva al recuperar`() {
        val errores = validarPasswordNueva("123", "124", codigo = "12")
        assertEquals(R.string.forgot_error_code, errores.codigo)
        assertEquals(R.string.register_error_password_short, errores.nueva)
        assertEquals(R.string.register_error_password_mismatch, errores.confirmar)
        assertFalse(validarPasswordNueva("secreta1", "secreta1", codigo = "123456").hayErrores)
    }

    @Test fun `al cambiarla desde el perfil pide la actual y que sea distinta`() {
        assertEquals(R.string.account_error_current_required, validarPasswordNueva("secreta1", "secreta1", actual = "").actual)
        assertEquals(R.string.account_error_same_password, validarPasswordNueva("secreta1", "secreta1", actual = "secreta1").nueva)
        assertFalse(validarPasswordNueva("nueva123", "nueva123", actual = "vieja123").hayErrores)
    }

    @Test fun `nombre del perfil`() {
        assertEquals(R.string.register_error_name_required, errorNombrePerfil("   "))
        assertEquals(R.string.account_error_name_long, errorNombrePerfil("a".repeat(81)))
        assertNull(errorNombrePerfil("  Ana   María "))
    }

    // ---- Flujo de "Olvidé mi contraseña" ----

    @Test fun `con un correo invalido no llama al servidor`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = ForgotPasswordViewModel(solicitar = { llamadas++ }, restablecer = { _, _, _ -> })
        vm.onCorreo("ana")
        vm.enviarCodigo()
        advanceUntilIdle()
        assertEquals(0, llamadas)
        assertEquals(R.string.register_error_email_invalid, vm.uiState.value.errorCorreo)
    }

    @Test fun `manda el codigo y luego cambia la contrasena`() = runTest(dispatcher) {
        var correoPedido: String? = null
        var restablecido: Triple<String, String, String>? = null
        val vm = ForgotPasswordViewModel(
            solicitar = { correoPedido = it },
            restablecer = { c, cod, p -> restablecido = Triple(c, cod, p) }
        )
        vm.onCorreo(" ana@ulsa.mx ")
        vm.enviarCodigo()
        advanceUntilIdle()
        assertEquals("ana@ulsa.mx", correoPedido)
        assertEquals(PasoRecuperacion.CODIGO, vm.uiState.value.paso)

        vm.onCodigo("12-34 56x")
        assertEquals("123456", vm.uiState.value.codigo)
        vm.onNueva("nueva123")
        vm.onConfirmar("nueva123")
        vm.restablecer()
        advanceUntilIdle()
        assertEquals(Triple("ana@ulsa.mx", "123456", "nueva123"), restablecido)
        assertEquals(PasoRecuperacion.LISTO, vm.uiState.value.paso)
    }

    @Test fun `si el codigo es incorrecto muestra el mensaje del servidor y se queda en el paso`() = runTest(dispatcher) {
        val vm = ForgotPasswordViewModel(
            solicitar = {},
            restablecer = { _, _, _ -> throw ApiException("El codigo no es correcto o ya vencio. Pide uno nuevo.", "BAD_USER_INPUT") }
        )
        vm.onCorreo("ana@ulsa.mx")
        vm.enviarCodigo()
        advanceUntilIdle()
        vm.onCodigo("000000")
        vm.onNueva("nueva123")
        vm.onConfirmar("nueva123")
        vm.restablecer()
        advanceUntilIdle()
        assertEquals(PasoRecuperacion.CODIGO, vm.uiState.value.paso)
        assertEquals("El codigo no es correcto o ya vencio. Pide uno nuevo.", vm.uiState.value.error)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test fun `usar otro correo regresa al primer paso y limpia el codigo`() = runTest(dispatcher) {
        val vm = ForgotPasswordViewModel(solicitar = {}, restablecer = { _, _, _ -> })
        vm.onCorreo("ana@ulsa.mx")
        vm.enviarCodigo()
        advanceUntilIdle()
        vm.onCodigo("123456")
        vm.cambiarCorreo()
        assertEquals(PasoRecuperacion.CORREO, vm.uiState.value.paso)
        assertEquals("", vm.uiState.value.codigo)
    }
}
