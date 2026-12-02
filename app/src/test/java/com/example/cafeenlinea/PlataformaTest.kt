package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.Cafeteria
import com.example.cafeenlinea.data.remote.Escuela
import com.example.cafeenlinea.data.remote.Moneda
import com.example.cafeenlinea.ui.admin.EscuelasAdminViewModel
import com.example.cafeenlinea.ui.admin.MonedaForm
import com.example.cafeenlinea.ui.admin.MonedasAdminViewModel
import com.example.cafeenlinea.ui.admin.PlataformaRepository
import com.example.cafeenlinea.ui.admin.estaActiva
import com.example.cafeenlinea.ui.admin.filtrarEscuelas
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlataformaTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val ulsa = Escuela("e1", "ULSA", "Universidad La Salle", "Chihuahua", activa = true, cafeterias = listOf(Cafeteria("c1", "Latosos")))
    private val tec = Escuela("e2", "TEC", "Tecnológico", "Monterrey", activa = false, cafeterias = emptyList())
    private val uach = Escuela("e3", "UACH", "Universidad Autónoma", "Chihuahua", activa = true)
    private val mxn = Moneda("m1", "MXN", "Peso mexicano", "$", 2, true)

    private class RepoFalso(
        val escuelasIniciales: List<Escuela> = emptyList(),
        val monedasIniciales: List<Moneda> = emptyList(),
        var falla: Exception? = null
    ) : PlataformaRepository {
        val cambios = mutableListOf<Pair<String, Boolean>>()
        val registradas = mutableListOf<Moneda>()
        override suspend fun escuelas() = escuelasIniciales
        override suspend fun cambiarEstadoEscuela(escuelaId: String, activa: Boolean): Escuela {
            falla?.let { throw it }
            cambios += escuelaId to activa
            // El servidor puede no mandar las cafeterías de vuelta
            return escuelasIniciales.first { it.id == escuelaId }.copy(activa = activa, cafeterias = null)
        }
        override suspend fun monedas() = monedasIniciales
        override suspend fun registrarMoneda(codigo: String, nombre: String, simbolo: String, decimales: Int): Moneda {
            falla?.let { throw it }
            return Moneda("nueva", codigo, nombre, simbolo, decimales, true).also { registradas += it }
        }
    }

    // --- Escuelas ---

    @Test fun `busca sin acentos y pone las activas primero`() {
        val todas = listOf(tec, uach, ulsa)
        assertEquals(listOf("e3", "e1", "e2"), filtrarEscuelas(todas, "").map { it.id })
        assertEquals(listOf("e2"), filtrarEscuelas(todas, "tecnologico").map { it.id })
        assertEquals(listOf("e3", "e1"), filtrarEscuelas(todas, "CHIHUAHUA").map { it.id })
        assertEquals(listOf("e1"), filtrarEscuelas(todas, "ulsa").map { it.id })
    }

    @Test fun `una escuela sin el campo activa cuenta como activa`() {
        assertTrue(ulsa.copy(activa = null).estaActiva)
        assertFalse(tec.estaActiva)
    }

    @Test fun `suspender pide confirmacion y conserva las cafeterias`() = runTest(dispatcher) {
        val repo = RepoFalso(escuelasIniciales = listOf(ulsa, tec))
        val vm = EscuelasAdminViewModel(repo)
        advanceUntilIdle()

        vm.alternar(ulsa)
        assertEquals(ulsa, vm.uiState.value.porSuspender)
        assertTrue(repo.cambios.isEmpty())

        vm.confirmarSuspension()
        advanceUntilIdle()

        assertEquals(listOf("e1" to false), repo.cambios)
        val actualizada = vm.uiState.value.escuelas.first { it.id == "e1" }
        assertFalse(actualizada.estaActiva)
        assertEquals(1, actualizada.cafeterias?.size)
        assertEquals(R.string.admin_school_msg_suspended, vm.uiState.value.mensaje)
    }

    @Test fun `reactivar no pregunta`() = runTest(dispatcher) {
        val repo = RepoFalso(escuelasIniciales = listOf(ulsa, tec))
        val vm = EscuelasAdminViewModel(repo)
        advanceUntilIdle()

        vm.alternar(tec)
        advanceUntilIdle()

        assertNull(vm.uiState.value.porSuspender)
        assertEquals(listOf("e2" to true), repo.cambios)
        assertTrue(vm.uiState.value.escuelas.first { it.id == "e2" }.estaActiva)
    }

    @Test fun `si el servidor falla la escuela queda igual`() = runTest(dispatcher) {
        val repo = RepoFalso(escuelasIniciales = listOf(tec), falla = ApiException("No tienes permisos", "FORBIDDEN"))
        val vm = EscuelasAdminViewModel(repo)
        advanceUntilIdle()

        vm.alternar(tec)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.escuelas.single().estaActiva)
        assertNotNull(vm.uiState.value.error)
        assertTrue(vm.uiState.value.enProceso.isEmpty())
    }

    // --- Monedas ---

    @Test fun `valida el formulario de moneda`() {
        val (malo, okMalo) = MonedaForm(codigo = "us", nombre = " ", simbolo = "", decimales = "9").validado(listOf(mxn))
        assertFalse(okMalo)
        assertEquals(R.string.admin_currency_error_code, malo.codigoError)
        assertEquals(R.string.admin_currency_error_name, malo.nombreError)
        assertEquals(R.string.admin_currency_error_symbol, malo.simboloError)
        assertEquals(R.string.admin_currency_error_decimals, malo.decimalesError)

        val (duplicada, okDuplicada) = MonedaForm(codigo = "mxn", nombre = "Peso", simbolo = "$").validado(listOf(mxn))
        assertFalse(okDuplicada)
        assertEquals(R.string.admin_currency_error_duplicate, duplicada.codigoError)

        val (buena, ok) = MonedaForm(codigo = "usd", nombre = "Dólar", simbolo = "US$", decimales = "2").validado(listOf(mxn))
        assertTrue(ok)
        assertEquals("USD", buena.codigo)
    }

    @Test fun `agregar moneda la suma a la lista en orden`() = runTest(dispatcher) {
        val repo = RepoFalso(monedasIniciales = listOf(mxn))
        val vm = MonedasAdminViewModel(repo)
        advanceUntilIdle()

        vm.abrirFormulario()
        vm.actualizarForm { it.copy(codigo = "EUR", nombre = "Euro", simbolo = "€", decimales = "2") }
        vm.guardar()
        advanceUntilIdle()

        val s = vm.uiState.value
        assertNull(s.form)
        assertEquals(listOf("EUR", "MXN"), s.monedas.map { it.codigo })
        assertEquals("Euro", repo.registradas.single().nombre)
        assertEquals(R.string.admin_currency_msg_added, s.mensaje)
    }

    @Test fun `si el servidor rechaza la moneda el formulario sigue abierto con el error`() = runTest(dispatcher) {
        val repo = RepoFalso(monedasIniciales = listOf(mxn), falla = ApiException("Ya existe la moneda \"EUR\"."))
        val vm = MonedasAdminViewModel(repo)
        advanceUntilIdle()

        vm.abrirFormulario()
        vm.actualizarForm { it.copy(codigo = "EUR", nombre = "Euro", simbolo = "€") }
        vm.guardar()
        advanceUntilIdle()

        val form = vm.uiState.value.form!!
        assertFalse(form.guardando)
        assertTrue(form.error!!.contains("EUR"))
    }

    @Test fun `editar un campo limpia solo su error`() = runTest(dispatcher) {
        val vm = MonedasAdminViewModel(RepoFalso(monedasIniciales = listOf(mxn)))
        advanceUntilIdle()

        vm.abrirFormulario()
        vm.guardar() // todo vacío: errores
        assertNotNull(vm.uiState.value.form?.codigoError)
        assertNotNull(vm.uiState.value.form?.nombreError)

        vm.actualizarForm { it.copy(codigo = "EU") }
        assertNull(vm.uiState.value.form?.codigoError)
        assertNotNull(vm.uiState.value.form?.nombreError)
    }
}
