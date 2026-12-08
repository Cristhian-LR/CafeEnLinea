package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.ui.cart.data.CarritoAlmacen
import com.example.cafeenlinea.ui.cart.data.CarritoGuardado
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.viewmodel.CarritoCafeteria
import com.example.cafeenlinea.ui.cart.viewmodel.CartViewModel
import com.example.cafeenlinea.ui.orders.model.FiltroPedidos
import com.example.cafeenlinea.ui.orders.model.filtrarPedidos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Filtros de pedidos, deshacer al quitar del carrito y carrito guardado. */
@OptIn(ExperimentalCoroutinesApi::class)
class GuiaDisenoTest {

    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun pedido(id: String, estado: String) = Pedido(id = id, estado = estado)

    @Test fun `filtros de mis pedidos`() {
        val enCurso = listOf(pedido("a", "PENDIENTE"), pedido("b", "LISTO"))
        val historial = listOf(pedido("c", "ENTREGADO"), pedido("d", "CANCELADO"))
        assertEquals(enCurso to historial, filtrarPedidos(enCurso, historial, FiltroPedidos.TODOS))
        assertEquals(enCurso to emptyList<Pedido>(), filtrarPedidos(enCurso, historial, FiltroPedidos.EN_PROCESO))
        assertEquals(listOf("c"), filtrarPedidos(enCurso, historial, FiltroPedidos.COMPLETADOS).second.map { it.id })
        assertEquals(listOf("d"), filtrarPedidos(enCurso, historial, FiltroPedidos.CANCELADOS).second.map { it.id })
    }

    private fun item(id: String, cantidad: Int = 1) =
        CartItem(id = id, name = id, price = 10.0, priceText = "$10.00", image = "", quantity = cantidad, productId = "p_$id")

    private class AlmacenEnMemoria(var guardado: CarritoGuardado? = null) : CarritoAlmacen {
        override fun cargar() = guardado
        override fun guardar(carrito: CarritoGuardado) { guardado = carrito }
    }

    @Test fun `quitar un producto se puede deshacer y regresa a su lugar`() = runTest(dispatcher) {
        val vm = CartViewModel(estimarRecogida = null)
        vm.addItem(item("torta"), "caf1", "Latosos")
        vm.addItem(item("agua"), "caf1", "Latosos")
        vm.removeItem("torta")
        assertEquals(listOf("agua"), vm.items.value.map { it.id })
        vm.deshacerQuitar()
        assertEquals(listOf("torta", "agua"), vm.items.value.map { it.id })
        assertNull(vm.quitado.value)
    }

    @Test fun `bajar de 1 a 0 tambien ofrece deshacer y conserva la cafeteria`() = runTest(dispatcher) {
        val vm = CartViewModel(estimarRecogida = null)
        vm.addItem(item("torta"), "caf1", "Latosos")
        vm.decreaseQuantity("torta")
        assertTrue(vm.items.value.isEmpty())
        assertNull(vm.cafeteria.value)
        vm.deshacerQuitar()
        assertEquals(listOf("torta"), vm.items.value.map { it.id })
        assertEquals("caf1", vm.cafeteria.value?.id)
    }

    @Test fun `el carrito se guarda y se recupera al volver a abrir la app`() = runTest(dispatcher) {
        val almacen = AlmacenEnMemoria()
        val vm = CartViewModel(estimarRecogida = null, almacen = almacen)
        advanceUntilIdle()
        vm.addItem(item("torta", 2), "caf1", "Latosos")
        vm.onNotaGeneralChanged("sin cebolla")
        advanceUntilIdle()
        assertEquals(listOf("torta"), almacen.guardado?.items?.map { it.id })

        val otraVez = CartViewModel(estimarRecogida = null, almacen = almacen)
        assertEquals(2, otraVez.items.value.single().quantity)
        assertEquals(CarritoCafeteria("caf1", "Latosos"), otraVez.cafeteria.value)
        assertEquals("sin cebolla", otraVez.notaGeneral.value)
    }
}
