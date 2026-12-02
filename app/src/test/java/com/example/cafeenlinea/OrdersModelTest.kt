package com.example.cafeenlinea

import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.ui.orders.model.OrderStatus
import com.example.cafeenlinea.ui.orders.model.codigoVisible
import com.example.cafeenlinea.ui.orders.model.creadoEnMillis
import com.example.cafeenlinea.ui.orders.model.minutosParaRecoger
import com.example.cafeenlinea.ui.orders.model.numeroCorto
import com.example.cafeenlinea.ui.orders.model.pedidosAntes
import com.example.cafeenlinea.ui.orders.model.sePuedeCancelar
import com.example.cafeenlinea.ui.orders.model.separarPedidos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrdersModelTest {

    // ObjectIds reales: los primeros 8 hex son la fecha en segundos
    private val viejo = Pedido(id = "65000000aaaaaaaaaaaaaaaa", estado = "ENTREGADO")
    private val medio = Pedido(id = "66000000bbbbbbbbbbbbbbbb", estado = "PENDIENTE")
    private val nuevo = Pedido(id = "67000000cccccccccccccccc", estado = "LISTO")

    @Test fun `todos los estados del servidor se reconocen`() {
        assertEquals(OrderStatus.PENDIENTE, OrderStatus.from("PENDIENTE"))
        assertEquals(OrderStatus.ACEPTADO, OrderStatus.from("ACEPTADO"))
        assertEquals(OrderStatus.EN_PREPARACION, OrderStatus.from("EN_PREPARACION"))
        assertEquals(OrderStatus.LISTO, OrderStatus.from(" listo "))
        assertEquals(OrderStatus.ENTREGADO, OrderStatus.from("ENTREGADO"))
        assertEquals(OrderStatus.CANCELADO, OrderStatus.from("cancelado"))
        assertEquals(OrderStatus.DESCONOCIDO, OrderStatus.from("EN_CAMINO"))
    }

    @Test fun `el avance sigue el orden del servidor`() {
        val pasos = listOf("PENDIENTE", "ACEPTADO", "EN_PREPARACION", "LISTO", "ENTREGADO").map { OrderStatus.from(it).paso }
        assertEquals(listOf(1, 2, 3, 4, 5), pasos)
        assertEquals(OrderStatus.TOTAL_PASOS, pasos.last())
    }

    @Test fun `un pedido aceptado sigue en curso`() {
        val aceptado = Pedido(id = "68000000dddddddddddddddd", estado = "ACEPTADO")
        val (enCurso, historial) = separarPedidos(listOf(aceptado))
        assertEquals(listOf(aceptado), enCurso)
        assertTrue(historial.isEmpty())
    }

    @Test fun `separa en curso e historial, mas nuevos primero`() {
        val (enCurso, historial) = separarPedidos(listOf(viejo, medio, nuevo))
        assertEquals(listOf(nuevo, medio), enCurso)
        assertEquals(listOf(viejo), historial)
    }

    @Test fun `cancelados y desconocidos van al historial`() {
        val cancelado = Pedido(id = "68000000dddddddddddddddd", estado = "CANCELADO")
        val raro = Pedido(id = "69000000eeeeeeeeeeeeeeee", estado = "EN_CAMINO")
        val (enCurso, historial) = separarPedidos(listOf(cancelado, raro))
        assertTrue(enCurso.isEmpty())
        assertEquals(listOf(raro, cancelado), historial)
    }

    @Test fun `solo se puede cancelar mientras esta pendiente`() {
        assertTrue(medio.sePuedeCancelar())
        assertFalse(medio.copy(estado = "ACEPTADO").sePuedeCancelar())
        assertFalse(nuevo.sePuedeCancelar())
        assertFalse(viejo.sePuedeCancelar())
    }

    @Test fun `el codigo de recogida solo se ve mientras el pedido sigue vivo`() {
        assertEquals("0420", nuevo.copy(codigoRecogida = "0420").codigoVisible())
        assertNull(viejo.copy(codigoRecogida = "0420").codigoVisible())
        assertNull(medio.copy(estado = "CANCELADO", codigoRecogida = "0420").codigoVisible())
        assertNull(medio.copy(codigoRecogida = " ").codigoVisible())
    }

    @Test fun `pedidos antes en la cocina`() {
        assertEquals(0, medio.copy(posicionEnCola = 1).pedidosAntes())
        assertEquals(3, medio.copy(posicionEnCola = 4).pedidosAntes())
        assertNull(medio.copy(posicionEnCola = null).pedidosAntes())
        assertNull(viejo.copy(posicionEnCola = 2).pedidosAntes())
    }

    @Test fun `minutos para recoger redondea hacia arriba y no baja de cero`() {
        val ahora = 1_700_000_000_000L
        val pedido = medio.copy(horaRecogida = "2023-11-14T22:23:20.000Z") // ahora + 10 min
        assertEquals(10L, pedido.minutosParaRecoger(ahora))
        assertEquals(1L, pedido.minutosParaRecoger(ahora + 9 * 60_000 + 30_000))
        assertEquals(0L, pedido.minutosParaRecoger(ahora + 60 * 60_000))
        assertNull(medio.minutosParaRecoger(ahora))
    }

    @Test fun `fecha sale de creadoEn o del ObjectId`() {
        assertEquals(0x65000000L * 1000, viejo.creadoEnMillis())
        assertEquals(1_700_000_000_000L, viejo.copy(creadoEn = "2023-11-14T22:13:20.000Z").creadoEnMillis())
    }

    @Test fun `id que no es ObjectId no tiene fecha`() {
        assertNull(Pedido(id = "abc", estado = "PENDIENTE").creadoEnMillis())
        assertNull(Pedido(id = "zz000000aaaaaaaaaaaaaaaa", estado = "PENDIENTE").creadoEnMillis())
    }

    @Test fun `numero corto son los ultimos 6 en mayusculas`() {
        assertEquals("#CCCCCC", nuevo.numeroCorto())
    }
}
