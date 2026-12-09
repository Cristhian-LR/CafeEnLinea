package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.EstimacionRecogida
import com.example.cafeenlinea.data.remote.SinConexionException
import com.example.cafeenlinea.ui.cart.model.NOTAS_PEDIDO_MAX
import com.example.cafeenlinea.ui.cart.model.buildOrderNotes
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.model.buildOrderItems
import com.example.cafeenlinea.ui.cart.viewmodel.CartViewModel
import com.example.cafeenlinea.ui.home.model.Extra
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
class CartCheckoutTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val leche = Extra(1, "Leche vegetal", 10.0, "$10.00", productId = "extra_leche")
    private val cafe = CartItem("c1", "Café", 30.0, "$30.00", "", quantity = 2, productId = "p_cafe")
    private val cafeConLeche = CartItem(
        "c2", "Café", 30.0, "$30.00", "", quantity = 1, extras = listOf(leche), productId = "p_cafe"
    )
    private val pedido = Pedido(id = "66000000bbbbbbbbbbbbbbbb", estado = "PENDIENTE")

    // --- buildOrderItems ---

    @Test fun `junta renglones del mismo producto y manda los extras como piezas`() {
        assertEquals(
            mapOf("p_cafe" to 3, "extra_leche" to 1),
            buildOrderItems(listOf(cafe, cafeConLeche))
        )
    }

    @Test fun `producto sin id del servidor no se puede enviar`() {
        assertNull(buildOrderItems(listOf(cafe.copy(productId = ""))))
    }

    // --- confirmOrder ---

    @Test fun `pedido correcto va a la cafeteria del carrito y lo vacia`() = runTest(dispatcher) {
        var enviado: Triple<String, String, Map<String, Int>>? = null
        val vm = CartViewModel { u, c, items, _, _ -> enviado = Triple(u, c, items); pedido }
        vm.addItem(cafe, "caf1", "Latosos")

        vm.confirmOrder("u1")
        advanceUntilIdle()

        // El alumno no tiene cafetería en su cuenta: va a la de su carrito
        assertEquals(Triple("u1", "caf1", mapOf("p_cafe" to 2)), enviado)
        assertTrue(vm.items.value.isEmpty())
        assertNull(vm.cafeteria.value)
        assertEquals(pedido, vm.createdOrder.value)
        assertFalse(vm.isSubmitting.value)
    }

    @Test fun `si el servidor falla se conserva el carrito y hay error`() = runTest(dispatcher) {
        val vm = CartViewModel { _, _, _, _, _ -> throw ApiException("Stock insuficiente") }
        vm.addItem(cafe, "caf1", "Latosos")

        vm.confirmOrder("u1")
        advanceUntilIdle()

        assertEquals(listOf(cafe), vm.items.value)
        assertEquals("Stock insuficiente", vm.checkoutError.value)
        assertNull(vm.createdOrder.value)
        assertFalse(vm.isSubmitting.value)
    }

    @Test fun `sin sesion no se envia nada`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = CartViewModel { _, _, _, _, _ -> llamadas++; pedido }
        vm.addItem(cafe, "caf1", "Latosos")

        vm.confirmOrder(null)
        advanceUntilIdle()

        assertEquals(0, llamadas)
        assertNotNull(vm.checkoutError.value)
    }

    // --- Una sola cafetería por pedido ---

    @Test fun `producto de otra cafeteria pregunta antes de vaciar`() {
        val vm = CartViewModel { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")
        vm.addItem(cafeConLeche, "caf2", "Tortas Lupe")

        // No se mezcla: queda pendiente
        assertEquals(listOf(cafe), vm.items.value)
        assertEquals("caf2", vm.pendiente.value?.cafeteria?.id)

        vm.dismissPending()
        assertNull(vm.pendiente.value)
        assertEquals("caf1", vm.cafeteria.value?.id)

        vm.addItem(cafeConLeche, "caf2", "Tortas Lupe")
        vm.replaceCartWithPending()
        assertEquals(listOf(cafeConLeche), vm.items.value)
        assertEquals("caf2", vm.cafeteria.value?.id)
        assertNull(vm.pendiente.value)
    }

    @Test fun `con el carrito vacio se puede agregar de cualquier cafeteria`() {
        val vm = CartViewModel { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")
        vm.removeItem(cafe.id)
        assertNull(vm.cafeteria.value)

        vm.addItem(cafeConLeche, "caf2", "Tortas Lupe")
        assertNull(vm.pendiente.value)
        assertEquals("caf2", vm.cafeteria.value?.id)
    }

    @Test fun `la misma cafeteria suma sin preguntar`() {
        val vm = CartViewModel { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")
        vm.addItem(cafe.copy(quantity = 1), "caf1", "Latosos")
        assertNull(vm.pendiente.value)
        assertEquals(3, vm.items.value.single().quantity)
    }

    // --- Notas para la cocina ---

    @Test fun `las notas dicen a que producto va cada extra y la nota general`() {
        val conNota = cafe.copy(note = "sin azúcar")
        assertEquals(
            "2× Café: sin azúcar\n1× Café (+ Leche vegetal)\nNota: paso a las 10",
            buildOrderNotes(listOf(conNota, cafeConLeche), "  paso a las 10 ")
        )
    }

    @Test fun `sin extras ni notas no se manda nada`() {
        assertEquals("", buildOrderNotes(listOf(cafe), "   "))
    }

    @Test fun `las notas no pasan del maximo`() {
        val largo = cafe.copy(note = "x".repeat(NOTAS_PEDIDO_MAX * 2))
        assertEquals(NOTAS_PEDIDO_MAX, buildOrderNotes(listOf(largo), "").length)
    }

    @Test fun `al confirmar se mandan las notas y la nota general se borra`() = runTest(dispatcher) {
        var notasEnviadas: String? = null
        val vm = CartViewModel { _, _, _, notas, _ -> notasEnviadas = notas; pedido }
        vm.addItem(cafe.copy(note = "bien caliente"), "caf1", "Latosos")
        vm.onNotaGeneralChanged("sin popote")

        vm.confirmOrder("u1")
        advanceUntilIdle()

        assertEquals("2× Café: bien caliente\nNota: sin popote", notasEnviadas)
        assertEquals("", vm.notaGeneral.value)
    }

    // --- Hora estimada de recogida ---

    private val estimacion = EstimacionRecogida(tiempoEstimadoMin = 15, horaRecogida = "2026-12-01T18:15:00.000Z", pedidosEnCola = 2)

    @Test fun `estima la recogida con la cafeteria y los productos del carrito`() = runTest(dispatcher) {
        var pedidoA: Pair<String, Map<String, Int>>? = null
        val vm = CartViewModel(estimarRecogida = { caf, items, _ -> pedidoA = caf to items; estimacion }) { _, _, _, _, _ -> pedido }
        vm.addItem(cafeConLeche, "caf1", "Latosos")

        vm.actualizarEstimacion()
        advanceUntilIdle()

        assertEquals("caf1" to mapOf("p_cafe" to 1, "extra_leche" to 1), pedidoA)
        assertEquals(estimacion, vm.estimacion.value.estimacion)
        assertFalse(vm.estimacion.value.cargando)
    }

    @Test fun `varios cambios seguidos hacen una sola consulta`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = CartViewModel(estimarRecogida = { _, _, _ -> llamadas++; estimacion }) { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")

        vm.actualizarEstimacion(esperarMs = 400)
        vm.increaseQuantity(cafe.id)
        vm.actualizarEstimacion(esperarMs = 400)
        vm.increaseQuantity(cafe.id)
        vm.actualizarEstimacion(esperarMs = 400)
        advanceUntilIdle()

        assertEquals(1, llamadas)
    }

    @Test fun `si no se puede estimar no bloquea el pedido`() = runTest(dispatcher) {
        val vm = CartViewModel(estimarRecogida = { _, _, _ -> throw SinConexionException() }) { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")

        vm.actualizarEstimacion()
        advanceUntilIdle()
        assertTrue(vm.estimacion.value.error)

        vm.confirmOrder("u1")
        advanceUntilIdle()
        assertEquals(pedido, vm.createdOrder.value)
    }

    @Test fun `con el carrito vacio no hay estimacion`() = runTest(dispatcher) {
        var llamadas = 0
        val vm = CartViewModel(estimarRecogida = { _, _, _ -> llamadas++; estimacion }) { _, _, _, _, _ -> pedido }
        vm.actualizarEstimacion()
        advanceUntilIdle()

        assertEquals(0, llamadas)
        assertNull(vm.estimacion.value.estimacion)
    }

    // --- Hora de recogida elegida por el alumno ---

    @Test fun `la hora elegida se manda al estimar y al confirmar`() = runTest(dispatcher) {
        var horaEstimada: String? = null
        var horaEnviada: String? = "sin enviar"
        val vm = CartViewModel(estimarRecogida = { _, _, hora -> horaEstimada = hora; estimacion }) { _, _, _, _, hora ->
            horaEnviada = hora; pedido
        }
        vm.addItem(cafe, "caf1", "Latosos")

        // 2026-12-01 18:00 UTC
        vm.elegirHora(1_796_148_000_000L)
        advanceUntilIdle()
        assertEquals("2026-12-01T18:00:00.000Z", horaEstimada)

        vm.confirmOrder("u1")
        advanceUntilIdle()
        assertEquals("2026-12-01T18:00:00.000Z", horaEnviada)
        // Pedido hecho: el siguiente vuelve a "lo antes posible"
        assertNull(vm.horaElegida.value)
    }

    @Test fun `lo antes posible no manda hora`() = runTest(dispatcher) {
        var horaEnviada: String? = "sin enviar"
        val vm = CartViewModel(estimarRecogida = null) { _, _, _, _, hora -> horaEnviada = hora; pedido }
        vm.addItem(cafe, "caf1", "Latosos")
        vm.elegirHora(1_796_148_000_000L)
        vm.elegirHora(null)

        vm.confirmOrder("u1")
        advanceUntilIdle()
        assertNull(horaEnviada)
    }

    @Test fun `si la hora ya la aparto otro pedido la estimacion lo dice`() = runTest(dispatcher) {
        val ocupada = estimacion.copy(horaRecogida = "2026-12-01T18:03:00.000Z", disponible = false)
        val vm = CartViewModel(estimarRecogida = { _, _, _ -> ocupada }) { _, _, _, _, _ -> pedido }
        vm.addItem(cafe, "caf1", "Latosos")
        vm.elegirHora(1_796_148_000_000L)
        advanceUntilIdle()

        assertFalse(vm.estimacion.value.estimacion!!.disponible)
        assertEquals("2026-12-01T18:03:00.000Z", vm.estimacion.value.estimacion!!.horaRecogida)
    }
}
