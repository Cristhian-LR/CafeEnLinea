package com.example.cafeenlinea

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cafeenlinea.ui.auth.view.ForgotPasswordScreen
import com.example.cafeenlinea.ui.auth.view.LoginScreenView
import com.example.cafeenlinea.ui.auth.viewmodel.ForgotPasswordViewModel
import com.example.cafeenlinea.ui.theme.CafeEnLineaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz del login y de "Olvidé mi contraseña" (sin servidor). */
@RunWith(AndroidJUnit4::class)
class AuthScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private fun texto(id: Int, vararg args: Any) = contexto.getString(id, *args)

    private fun campo(etiqueta: Int) = compose.onNode(hasSetTextAction() and hasText(texto(etiqueta)))

    @Test
    fun login_elBotonSeActivaSoloConCorreoYContrasena() {
        compose.setContent {
            CafeEnLineaTheme { LoginScreenView(onLoginSuccess = {}, onNavigateToRegister = {}) }
        }
        val boton = compose.onNodeWithText(texto(R.string.login_button))
        boton.assertIsNotEnabled()

        campo(R.string.login_email_label).performTextInput("demo@ulsa.mx")
        boton.assertIsNotEnabled()
        campo(R.string.login_password_label).performTextInput("demo123")
        boton.assertIsEnabled()
    }

    @Test
    fun login_olvideMiContrasenaAbreLaRecuperacion() {
        var abierta = false
        compose.setContent {
            CafeEnLineaTheme {
                LoginScreenView(onLoginSuccess = {}, onNavigateToRegister = {}, onForgotPassword = { abierta = true })
            }
        }
        compose.onNodeWithText(texto(R.string.forgot_link)).assertIsDisplayed().performClick()
        assertTrue(abierta)
    }

    @Test
    fun recuperar_conCorreoInvalidoMuestraElErrorYNoLlamaAlServidor() {
        var llamadas = 0
        val vm = ForgotPasswordViewModel(solicitar = { llamadas++ }, restablecer = { _, _, _ -> })
        compose.setContent { CafeEnLineaTheme { ForgotPasswordScreen(onBack = {}, onDone = {}, viewModel = vm) } }

        campo(R.string.login_email_label).performTextInput("ana")
        compose.onNodeWithText(texto(R.string.forgot_send_code)).performClick()

        compose.onNodeWithText(texto(R.string.register_error_email_invalid)).assertIsDisplayed()
        assertEquals(0, llamadas)
    }

    @Test
    fun recuperar_trasMandarElCodigoPideCodigoYContrasenaNueva() {
        var terminado = false
        val vm = ForgotPasswordViewModel(solicitar = {}, restablecer = { _, _, _ -> })
        compose.setContent {
            CafeEnLineaTheme { ForgotPasswordScreen(onBack = {}, onDone = { terminado = true }, viewModel = vm) }
        }

        campo(R.string.login_email_label).performTextInput("ana@ulsa.mx")
        compose.onNodeWithText(texto(R.string.forgot_send_code)).performClick()
        compose.waitForIdle()

        compose.onNodeWithText(texto(R.string.forgot_subtitle_code, "ana@ulsa.mx")).assertIsDisplayed()
        campo(R.string.forgot_code_label).performTextInput("123456")
        campo(R.string.account_new_password).performTextInput("nueva123")
        campo(R.string.register_confirm_password_label).performTextInput("nueva123")
        compose.onNodeWithText(texto(R.string.forgot_save)).performClick()
        compose.waitForIdle()

        assertTrue(terminado)
    }
}
