package com.example.cafeenlinea

import com.example.cafeenlinea.ui.profile.view.etiquetaDeRol
import com.example.cafeenlinea.ui.profile.view.etiquetaVisibleDeRol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RolPerfilTest {
    @Test fun `cada rol tiene su nombre para mostrar`() {
        assertEquals(R.string.role_client, etiquetaDeRol("CLIENTE"))
        assertEquals(R.string.role_school_admin, etiquetaDeRol("ADMIN_ESCUELA"))
        assertEquals(R.string.role_owner, etiquetaDeRol("JEFE"))
        assertNull(etiquetaDeRol(null))
        assertNull(etiquetaDeRol("OTRO"))
    }

    @Test fun `bajo el nombre la etiqueta solo sale para el vendedor`() {
        assertEquals(R.string.role_vendor, etiquetaVisibleDeRol("VENDEDOR"))
        assertNull(etiquetaVisibleDeRol("CLIENTE"))
        assertNull(etiquetaVisibleDeRol("JEFE"))
        assertNull(etiquetaVisibleDeRol(null))
    }
}
