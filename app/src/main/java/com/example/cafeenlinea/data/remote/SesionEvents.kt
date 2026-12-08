package com.example.cafeenlinea.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Avisa a la navegación que el servidor ya no acepta la sesión (venció o se
 * cerró desde otro lado, por ejemplo al cambiar la contraseña). La app borra la
 * sesión del teléfono y regresa al login, en vez de dejar al usuario con errores.
 */
object SesionEvents {
    private val _expirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expirada: SharedFlow<Unit> = _expirada.asSharedFlow()

    fun avisarExpirada() {
        _expirada.tryEmit(Unit)
    }
}
