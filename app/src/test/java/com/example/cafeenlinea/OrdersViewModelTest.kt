package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.data.remote.SinConexionException
import com.example.cafeenlinea.ui.orders.viewmodel.OrdersViewModel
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
class OrdersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val pendiente = Pedido(id = "66000000bbbbbbbbbbbbbbbb", estado = "PENDIENTE")
    private val entregado = Pedido(id = "65000000aaaaaaaaaaaaaaaa", estado = "ENTREGADO")

    @Test fun `carga y separa los pedidos del usuario`() = runTest(dispatcher) {
        var pedidoPara: String? = null
        val vm = OrdersViewModel({ "u1" }) { id -> pedidoPara = id; listOf(entregado, pendiente) }
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals("u1", pedidoPara)
        assertTrue(s.loaded)
        assertFalse(s.isLoading)
        assertEquals(listOf(pendiente), s.enCurso)
        assertEquals(listOf(entregado), s.historial)
    }

    @Test fun `sin conexion muestra error y no marca como cargado`() = runTest(dispatcher) {
        val vm = OrdersViewModel({ "u1" }) { throw SinConexionException() }
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.loaded)
        assertNotNull(s.error)
        assertTrue(s.error!!.contains("conectar"))
    }

    @Test fun `sin usuario en sesion no llama al servidor`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = OrdersViewModel({ null }) { llamadas++; emptyList() }
        advanceUntilIdle()

        assertEquals(0, llamadas)
        assertNotNull(vm.uiState.value.error)
    }

    @Test fun `actualizacion silenciosa no pregunta si no hay pedidos en curso`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = OrdersViewModel({ "u1" }) { llamadas++; listOf(entregado) }
        advanceUntilIdle()

        vm.refreshSilently()
        advanceUntilIdle()
        assertEquals(1, llamadas)
    }

    @Test fun `actualizacion silenciosa no muestra errores`() = runTest(dispatcher) {
        var falla = false
        val vm = OrdersViewModel({ "u1" }) {
            if (falla) throw SinConexionException() else listOf(pendiente)
        }
        advanceUntilIdle()

        falla = true
        vm.refreshSilently()
        advanceUntilIdle()

        assertNull(vm.uiState.value.error)
        assertEquals(listOf(pendiente), vm.uiState.value.enCurso)
    }

    // --- Cancelar ---

    @Test fun `cancelar pide confirmacion y pasa el pedido al historial`() = runTest(dispatcher) {
        var cancelado: String? = null
        val vm = OrdersViewModel(
            usuarioId = { "u1" },
            cancelarPedido = { id -> cancelado = id; pendiente.copy(estado = "CANCELADO") },
            cargarPedidos = { listOf(pendiente) }
        )
        advanceUntilIdle()

        vm.pedirCancelacion(pendiente)
        assertEquals(pendiente, vm.uiState.value.porCancelar)
        assertNull(cancelado) // todavía no confirma

        vm.confirmarCancelacion()
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(pendiente.id, cancelado)
        assertNull(s.porCancelar)
        assertTrue(s.enCurso.isEmpty())
        assertEquals("CANCELADO", s.historial.single().estado)
        assertEquals(R.string.orders_msg_cancelled, s.mensaje)
        assertTrue(s.cancelando.isEmpty())
    }

    @Test fun `descartar no cancela nada`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = OrdersViewModel({ "u1" }, { llamadas++; pendiente }) { listOf(pendiente) }
        advanceUntilIdle()

        vm.pedirCancelacion(pendiente)
        vm.descartarCancelacion()
        vm.confirmarCancelacion()
        advanceUntilIdle()

        assertEquals(0, llamadas)
        assertNull(vm.uiState.value.porCancelar)
    }

    @Test fun `un pedido ya aceptado no ofrece cancelar`() = runTest(dispatcher) {
        val aceptado = pendiente.copy(estado = "ACEPTADO")
        val vm = OrdersViewModel({ "u1" }) { listOf(aceptado) }
        advanceUntilIdle()

        vm.pedirCancelacion(aceptado)
        assertNull(vm.uiState.value.porCancelar)
    }

    @Test fun `si la cafeteria ya lo acepto muestra el error y trae el estado real`() = runTest(dispatcher) {
        var aceptado = false
        val vm = OrdersViewModel(
            usuarioId = { "u1" },
            cancelarPedido = {
                aceptado = true
                throw ApiException("Ya no puedes cancelarlo: la cafeteria ya acepto tu pedido.")
            },
            cargarPedidos = { listOf(if (aceptado) pendiente.copy(estado = "ACEPTADO") else pendiente) }
        )
        advanceUntilIdle()

        vm.pedirCancelacion(pendiente)
        vm.confirmarCancelacion()
        advanceUntilIdle()

        val s = vm.uiState.value
        assertTrue(s.error!!.contains("ya acepto"))
        assertEquals("ACEPTADO", s.enCurso.single().estado)
        assertTrue(s.cancelando.isEmpty())
    }

    @Test fun `un push actualiza aunque no haya pedidos en curso`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = OrdersViewModel({ "u1" }) { llamadas++; listOf(entregado) }
        advanceUntilIdle()

        vm.onPushRecibido()
        advanceUntilIdle()
        assertEquals(2, llamadas)
    }
}
