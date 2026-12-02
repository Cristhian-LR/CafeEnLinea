package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.ApiException
import com.example.cafeenlinea.data.remote.Dinero
import com.example.cafeenlinea.data.remote.ProductoMasVendido
import com.example.cafeenlinea.data.remote.ResumenCafeteria
import com.example.cafeenlinea.data.remote.TiemposCafeteria
import com.example.cafeenlinea.data.remote.VentaPorHora
import com.example.cafeenlinea.ui.reports.model.CafeteriaOpcion
import com.example.cafeenlinea.ui.reports.model.DiaReporte
import com.example.cafeenlinea.ui.reports.model.ReportesCafeteriaRepository
import com.example.cafeenlinea.ui.reports.model.barrasPorHora
import com.example.cafeenlinea.ui.reports.model.horaPico
import com.example.cafeenlinea.ui.reports.model.ordenarPorIngresos
import com.example.cafeenlinea.ui.reports.model.totales
import com.example.cafeenlinea.ui.reports.viewmodel.ReportsViewModel
import com.example.cafeenlinea.ui.vendor.model.PedidosPorHora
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
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class ReportesTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun resumen(id: String, nombre: String, pedidos: Int, entregados: Int, ingresos: Double, moneda: String = "MXN") =
        ResumenCafeteria(id, nombre, pedidos, entregados, pedidos - entregados, Dinero(ingresos, moneda), Dinero(0.0, moneda))

    // --- Cálculos ---

    @Test fun `suma todas las cafeterias sin mezclar monedas`() {
        val t = totales(
            listOf(resumen("a", "A", 10, 8, 500.0), resumen("b", "B", 4, 3, 100.0), resumen("c", "C", 2, 2, 20.0, "USD"))
        )
        assertEquals(16, t.pedidos)
        assertEquals(13, t.entregados)
        assertEquals(3, t.cancelados)
        assertEquals(mapOf("MXN" to 600.0, "USD" to 20.0), t.ingresosPorMoneda)
    }

    @Test fun `ordena de la que mas vende a la que menos`() {
        val ordenadas = ordenarPorIngresos(listOf(resumen("a", "A", 1, 1, 50.0), resumen("b", "B", 9, 9, 900.0)))
        assertEquals(listOf("b", "a"), ordenadas.map { it.cafeteriaId })
    }

    @Test fun `barras por hora rellenan los huecos y la pico es la de mas pedidos`() {
        val horas = listOf(
            VentaPorHora(8, 2, 3, 2, 60.0),
            VentaPorHora(10, 5, 7, 4, 200.0),
            VentaPorHora(12, 1, 1, 1, 30.0)
        )
        assertEquals(
            listOf(PedidosPorHora(8, 2), PedidosPorHora(9, 0), PedidosPorHora(10, 5), PedidosPorHora(11, 0), PedidosPorHora(12, 1)),
            barrasPorHora(horas)
        )
        assertEquals(10, horaPico(horas)?.hora)
        assertTrue(barrasPorHora(emptyList()).isEmpty())
        assertNull(horaPico(listOf(VentaPorHora(9, 0, 0, 0, 0.0))))
    }

    @Test fun `ayer se manda como fecha y hoy como null`() {
        val ahora = Calendar.getInstance(TimeZone.getTimeZone("America/Chihuahua")).apply {
            set(2026, Calendar.JANUARY, 1, 9, 30)
        }
        assertNull(DiaReporte.HOY.parametro(ahora))
        assertEquals("2025-12-31", DiaReporte.AYER.parametro(ahora))
    }

    // --- ViewModel ---

    private class RepoFalso(var fallarHoras: Boolean = false) : ReportesCafeteriaRepository {
        val horasPedidas = mutableListOf<Pair<String, String?>>()
        override suspend fun tiempos(cafeteriaId: String) = TiemposCafeteria(3, 6.0, 12.0)
        override suspend fun horasPico(cafeteriaId: String, dia: String?): List<VentaPorHora> {
            horasPedidas += cafeteriaId to dia
            if (fallarHoras) throw ApiException("ScyllaDB no responde")
            return listOf(VentaPorHora(13, 4, 6, 4, 180.0))
        }
        override suspend fun masVendidos(cafeteriaId: String) =
            listOf(ProductoMasVendido("Café $cafeteriaId", 12, Dinero(360.0, "MXN")))
    }

    private val cafeterias = listOf(CafeteriaOpcion("c1", "Centro"), CafeteriaOpcion("c2", "Norte"))

    @Test fun `el dueno ve ventas y el detalle de la cafeteria elegida`() = runTest(dispatcher) {
        val repo = RepoFalso()
        val vm = ReportsViewModel({ listOf(resumen("c1", "Centro", 3, 2, 90.0)) }, cafeterias, "c2", repo)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertTrue(s.porCafeteria)
        assertEquals("c2", s.cafeteriaId)
        assertEquals(1, s.resumen.dato?.size)
        assertEquals("Café c2", s.masVendidos.dato?.single()?.nombreProducto)
        assertEquals(3, s.tiempos.dato?.pedidosMedidos)
        assertEquals(listOf("c2" to null), repo.horasPedidas)
    }

    @Test fun `si falla una seccion las demas se siguen viendo`() = runTest(dispatcher) {
        val vm = ReportsViewModel({ emptyList() }, cafeterias, null, RepoFalso(fallarHoras = true))
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals("ScyllaDB no responde", s.horas.error)
        assertNotNull(s.masVendidos.dato)
        assertNotNull(s.tiempos.dato)
        assertEquals("c1", s.cafeteriaId) // sin elegida, la primera
    }

    @Test fun `cambiar de dia solo vuelve a pedir las horas`() = runTest(dispatcher) {
        val repo = RepoFalso()
        val vm = ReportsViewModel({ emptyList() }, cafeterias, "c1", repo)
        advanceUntilIdle()

        vm.seleccionarDia(DiaReporte.AYER)
        advanceUntilIdle()

        assertEquals(2, repo.horasPedidas.size)
        assertNotNull(repo.horasPedidas.last().second)
        assertEquals(DiaReporte.AYER, vm.uiState.value.dia)
    }

    @Test fun `cambiar de cafeteria recarga su detalle`() = runTest(dispatcher) {
        val repo = RepoFalso()
        val vm = ReportsViewModel({ emptyList() }, cafeterias, "c1", repo)
        advanceUntilIdle()

        vm.seleccionarCafeteria("c2")
        advanceUntilIdle()

        assertEquals("c2", vm.uiState.value.cafeteriaId)
        assertEquals("Café c2", vm.uiState.value.masVendidos.dato?.single()?.nombreProducto)
        assertFalse(vm.uiState.value.masVendidos.cargando)
    }

    @Test fun `el administrador de escuela solo ve las ventas`() = runTest(dispatcher) {
        val vm = ReportsViewModel(cargarResumen = { listOf(resumen("c1", "Centro", 1, 1, 30.0)) })
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.porCafeteria)
        assertNull(s.cafeteriaId)
        assertEquals(1, s.resumen.dato?.size)
    }
}
