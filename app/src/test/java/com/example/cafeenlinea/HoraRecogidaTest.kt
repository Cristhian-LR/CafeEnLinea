package com.example.cafeenlinea

import com.example.cafeenlinea.ui.cart.model.horaDeHoy
import com.example.cafeenlinea.ui.cart.model.millisAIso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class HoraRecogidaTest {

    private val chihuahua = TimeZone.getTimeZone("America/Chihuahua")
    // 2026-12-01 15:00 en Chihuahua (21:00 UTC)
    private val tresDeLaTarde = 1_796_158_800_000L

    @Test fun `la hora elegida es de hoy y se manda en UTC`() {
        val seis = horaDeHoy(18, 0, ahora = tresDeLaTarde, zona = chihuahua)!!
        assertEquals("2026-12-02T00:00:00.000Z", millisAIso(seis))
    }

    @Test fun `una hora que ya paso no se toma`() {
        assertNull(horaDeHoy(14, 30, ahora = tresDeLaTarde, zona = chihuahua))
        assertNull(horaDeHoy(15, 0, ahora = tresDeLaTarde, zona = chihuahua))
    }
}
