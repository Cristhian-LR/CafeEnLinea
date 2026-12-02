package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Notificacion
import com.example.cafeenlinea.data.remote.SinConexionException
import com.example.cafeenlinea.ui.notifications.model.contarSinLeer
import com.example.cafeenlinea.ui.notifications.model.masReciente
import com.example.cafeenlinea.ui.notifications.viewmodel.NotificationsViewModel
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
class NotificacionesTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    // 1_700_000_000_000 = 2023-11-14T22:13:20Z
    private val viejo = Notificacion("p1", "ACEPTADO", "La cafeteria acepto tu pedido.", "2023-11-14T22:13:20.000Z")
    private val nuevo = Notificacion("p1", "LISTO", "¡Tu pedido esta listo!", "2023-11-14T22:23:20.000Z")

    @Test fun `cuenta solo lo mas nuevo que la ultima visita`() {
        assertEquals(2, contarSinLeer(listOf(nuevo, viejo), 0L))
        assertEquals(1, contarSinLeer(listOf(nuevo, viejo), 1_700_000_000_000L))
        assertEquals(0, contarSinLeer(listOf(nuevo, viejo), 1_700_000_600_000L))
        assertEquals(1_700_000_600_000L, masReciente(listOf(viejo, nuevo)))
        assertNull(masReciente(emptyList()))
    }

    @Test fun `carga los avisos y al marcarlos leidos guarda hasta donde vio`() = runTest(dispatcher) {
        var guardado: Long? = null
        val vm = NotificationsViewModel(
            cargar = { listOf(nuevo, viejo) },
            leerUltimaVista = { 1_700_000_000_000L },
            guardarUltimaVista = { guardado = it }
        )
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.sinLeer)
        assertTrue(vm.uiState.value.esNuevo(nuevo))
        assertFalse(vm.uiState.value.esNuevo(viejo))

        vm.marcarLeidas()
        assertEquals(1_700_000_600_000L, guardado)
        assertEquals(0, vm.uiState.value.sinLeer)
    }

    @Test fun `sin avisos nuevos no reescribe la ultima visita`() = runTest(dispatcher) {
        var escrituras = 0
        val vm = NotificationsViewModel({ listOf(viejo) }, { 1_700_000_000_000L }, { escrituras++ })
        advanceUntilIdle()

        vm.marcarLeidas()
        assertEquals(0, escrituras)
    }

    @Test fun `sin conexion muestra error`() = runTest(dispatcher) {
        val vm = NotificationsViewModel({ throw SinConexionException() }, { 0L }, {})
        advanceUntilIdle()

        assertFalse(vm.uiState.value.loaded)
        assertNotNull(vm.uiState.value.error)
        assertEquals(0, vm.uiState.value.sinLeer)
    }
}
