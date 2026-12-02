package com.example.cafeenlinea

import com.example.cafeenlinea.ui.profile.view.etiquetaDeRol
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
}
