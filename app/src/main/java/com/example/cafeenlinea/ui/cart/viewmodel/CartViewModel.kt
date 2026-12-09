package com.example.cafeenlinea.ui.cart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.data.remote.EstimacionRecogida
import com.example.cafeenlinea.data.remote.Pedido
import com.example.cafeenlinea.data.remote.mensajeDeError
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.model.NOTAS_PEDIDO_MAX
import com.example.cafeenlinea.ui.cart.model.buildOrderItems
import com.example.cafeenlinea.ui.cart.model.buildOrderNotes
import com.example.cafeenlinea.ui.cart.model.millisAIso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.example.cafeenlinea.ui.cart.data.CarritoAlmacen
import com.example.cafeenlinea.ui.cart.data.CarritoGuardado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Envía el pedido al servidor: (usuarioId, cafeteriaId, productoId -> cantidad, notas,
 * hora de recogida ISO o null = lo antes posible).
 */
typealias EnviarPedido = suspend (String, String, Map<String, Int>, String, String?) -> Pedido

/**
 * Pregunta a qué hora se recogería: (cafeteriaId, productoId -> cantidad, hora ISO elegida
 * o null = lo antes posible). Con hora, el servidor dice si la cocina tiene lugar.
 */
typealias EstimarRecogida = suspend (String, Map<String, Int>, String?) -> EstimacionRecogida

/** Hora estimada de recogida del carrito actual. */
data class EstimacionUi(
    val estimacion: EstimacionRecogida? = null,
    val cargando: Boolean = false,
    /** No se pudo calcular (sin internet...). No impide pedir. */
    val error: Boolean = false
)

/** La cafetería a la que va el pedido (la de los productos del carrito). */
data class CarritoCafeteria(val id: String, val nombre: String)

/** Producto que se acaba de quitar; la vista ofrece "Deshacer" mientras exista. */
data class ProductoQuitado(val item: CartItem, val indice: Int, val cafeteria: CarritoCafeteria?)

/** Producto de otra cafetería esperando a que el alumno decida si vacía el carrito. */
data class ProductoPendiente(val item: CartItem, val cafeteria: CarritoCafeteria)

/**
 * Dueño del estado del carrito. Vive a nivel de MainScreen para que tanto el
 * Home (donde se agregan productos) como el Carrito (donde se muestran)
 * compartan la misma instancia.
 *
 * @param estimarRecogida Calcula la hora de recogida (null = no se muestra, ej. en pruebas).
 * @param enviarPedido Se puede reemplazar en las pruebas por uno falso.
 * @param almacen Dónde se guarda el carrito para no perderlo al cerrar la app (null = no se guarda).
 */
class CartViewModel(
    private val estimarRecogida: EstimarRecogida? = ApiClient::estimarRecogida,
    private val almacen: CarritoAlmacen? = null,
    private val enviarPedido: EnviarPedido = ApiClient::crearPedido
) : ViewModel() {

    /** Nota para todo el pedido (ej. "paso a las 10"). Se borra al confirmar. */
    private val _notaGeneral = MutableStateFlow("")
    val notaGeneral: StateFlow<String> = _notaGeneral.asStateFlow()

    private val _estimacion = MutableStateFlow(EstimacionUi())
    val estimacion: StateFlow<EstimacionUi> = _estimacion.asStateFlow()

    private var estimacionJob: Job? = null

    /**
     * Hora en que el alumno quiere recoger (milisegundos); null = lo antes posible.
     * Los pedidos hechos antes conservan su lugar en la cocina: si a esa hora ya no
     * hay lugar, [estimacion] trae disponible = false y la siguiente hora libre.
     */
    private val _horaElegida = MutableStateFlow<Long?>(null)
    val horaElegida: StateFlow<Long?> = _horaElegida.asStateFlow()

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    /** Mensaje si falló confirmar el pedido. La vista lo muestra y llama a [clearCheckoutError]. */
    private val _checkoutError = MutableStateFlow<String?>(null)
    val checkoutError: StateFlow<String?> = _checkoutError.asStateFlow()

    /** Pedido recién creado. La vista navega a Pedidos y llama a [consumeCreatedOrder]. */
    private val _createdOrder = MutableStateFlow<Pedido?>(null)
    val createdOrder: StateFlow<Pedido?> = _createdOrder.asStateFlow()

    /**
     * Cafetería de los productos del carrito. Los alumnos no tienen cafetería en
     * su cuenta (eligen en el Home), así que el pedido va a la de su carrito.
     */
    private val _cafeteria = MutableStateFlow<CarritoCafeteria?>(null)
    val cafeteria: StateFlow<CarritoCafeteria?> = _cafeteria.asStateFlow()

    /** Producto de otra cafetería que espera confirmación para empezar otro carrito. */
    private val _pendiente = MutableStateFlow<ProductoPendiente?>(null)
    val pendiente: StateFlow<ProductoPendiente?> = _pendiente.asStateFlow()

    /** Último producto quitado, para "Deshacer". */
    private val _quitado = MutableStateFlow<ProductoQuitado?>(null)
    val quitado: StateFlow<ProductoQuitado?> = _quitado.asStateFlow()

    init {
        // Se recupera el carrito guardado y, desde ahí, cada cambio se guarda
        almacen?.cargar()?.let { guardado ->
            _items.value = guardado.items
            _cafeteria.value = guardado.cafeteria?.takeIf { guardado.items.isNotEmpty() }
            _notaGeneral.value = guardado.nota.take(NOTAS_PEDIDO_MAX)
        }
        if (almacen != null) {
            viewModelScope.launch {
                combine(_items, _cafeteria, _notaGeneral) { items, cafeteria, nota ->
                    CarritoGuardado(cafeteria, items, nota)
                }.drop(1).collect { almacen.guardar(it) }
            }
        }
    }

    /**
     * Agrega un producto de [cafeteriaId]. Un pedido va a una sola cafetería: si
     * el carrito ya tiene productos de otra, se pregunta antes (ver [pendiente]).
     */
    fun addItem(item: CartItem, cafeteriaId: String, cafeteriaNombre: String) {
        val actual = _cafeteria.value
        val cafeteria = CarritoCafeteria(cafeteriaId, cafeteriaNombre)
        if (_items.value.isNotEmpty() && actual != null && actual.id != cafeteriaId) {
            _pendiente.value = ProductoPendiente(item, cafeteria)
            return
        }
        _cafeteria.value = cafeteria
        agregar(item)
    }

    /** "Vaciar y agregar": empieza un carrito nuevo con el producto pendiente. */
    fun replaceCartWithPending() {
        val pendiente = _pendiente.value ?: return
        _items.value = emptyList()
        _cafeteria.value = pendiente.cafeteria
        _pendiente.value = null
        agregar(pendiente.item)
    }

    fun dismissPending() {
        _pendiente.value = null
    }

    /** Si ya existe (mismo id), solo sube la cantidad. */
    private fun agregar(item: CartItem) {
        _items.update { current ->
            val existing = current.find { it.id == item.id }
            if (existing != null) {
                current.map {
                    if (it.id == item.id) it.copy(quantity = it.quantity + item.quantity) else it
                }
            } else {
                current + item
            }
        }
    }

    fun increaseQuantity(id: String) {
        _items.update { current ->
            current.map { if (it.id == id) it.copy(quantity = it.quantity + 1) else it }
        }
    }

    /** Baja la cantidad; si llega a 0, lo quita del carrito (con opción de deshacer). */
    fun decreaseQuantity(id: String) {
        val item = _items.value.find { it.id == id } ?: return
        if (item.quantity <= 1) {
            removeItem(id)
            return
        }
        _items.update { current -> current.map { if (it.id == id) it.copy(quantity = it.quantity - 1) else it } }
    }

    /** Quita el producto; queda en [quitado] para poder deshacerlo. */
    fun removeItem(id: String) {
        val actual = _items.value
        val indice = actual.indexOfFirst { it.id == id }
        if (indice < 0) return
        _quitado.value = ProductoQuitado(actual[indice], indice, _cafeteria.value)
        _items.value = actual.filterNot { it.id == id }
        olvidarCafeteriaSiVacio()
    }

    /** "Deshacer": regresa el producto a su lugar (y la cafetería, si el carrito quedó vacío). */
    fun deshacerQuitar() {
        val quitado = _quitado.value ?: return
        _quitado.value = null
        if (_cafeteria.value == null) _cafeteria.value = quitado.cafeteria
        // Si mientras tanto se empezó un carrito de otra cafetería, ya no se regresa
        if (_cafeteria.value?.id != quitado.cafeteria?.id) return
        _items.update { current ->
            if (current.any { it.id == quitado.item.id }) current
            else current.toMutableList().apply { add(quitado.indice.coerceAtMost(size), quitado.item) }
        }
    }

    /** Ya se cerró el aviso: el producto quitado se olvida. */
    fun olvidarQuitado() {
        _quitado.value = null
    }

    fun clearCart() {
        _items.update { emptyList() }
        _cafeteria.value = null
        _horaElegida.value = null
        estimacionJob?.cancel()
        _estimacion.value = EstimacionUi()
    }

    fun onNotaGeneralChanged(valor: String) {
        _notaGeneral.value = valor.take(NOTAS_PEDIDO_MAX)
    }

    /** Elige la hora de recogida ([millis]) o vuelve a "lo antes posible" (null) y la consulta. */
    fun elegirHora(millis: Long?) {
        _horaElegida.value = millis
        actualizarEstimacion()
    }

    /**
     * Vuelve a calcular la hora de recogida del carrito. La pantalla del carrito
     * lo llama al abrirse y cada vez que cambian los productos; [esperarMs] junta
     * varios toques seguidos de +/− en una sola consulta.
     */
    fun actualizarEstimacion(esperarMs: Long = 0) {
        estimacionJob?.cancel()
        val estimar = estimarRecogida ?: return
        val cafeteriaId = _cafeteria.value?.id
        val orden = buildOrderItems(_items.value)
        val hora = _horaElegida.value?.let(::millisAIso)
        if (cafeteriaId.isNullOrBlank() || orden.isNullOrEmpty()) {
            _estimacion.value = EstimacionUi()
            return
        }
        estimacionJob = viewModelScope.launch {
            if (esperarMs > 0) delay(esperarMs)
            _estimacion.update { it.copy(cargando = true, error = false) }
            try {
                _estimacion.value = EstimacionUi(estimacion = estimar(cafeteriaId, orden, hora))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estimacion.value = EstimacionUi(error = true)
            }
        }
    }

    /** Carrito vacío: el siguiente producto puede ser de cualquier cafetería. */
    private fun olvidarCafeteriaSiVacio() {
        if (_items.value.isEmpty()) _cafeteria.value = null
    }

    fun setSubmitting(submitting: Boolean) {
        _isSubmitting.value = submitting
    }

    /** Total calculado en el momento. */
    fun currentTotal(): Double = _items.value.sumOf { it.lineTotal }

    /**
     * Crea el pedido en el servidor. Si sale bien vacía el carrito y publica el
     * pedido en [createdOrder]; si falla, conserva el carrito y publica el error.
     */
    fun confirmOrder(usuarioId: String?) {
        if (_isSubmitting.value || _items.value.isEmpty()) return

        if (usuarioId.isNullOrBlank()) {
            _checkoutError.value = "No encontramos tu sesión. Cierra sesión e inicia de nuevo."
            return
        }
        val cafeteriaId = _cafeteria.value?.id
        if (cafeteriaId.isNullOrBlank()) {
            _checkoutError.value = "No sabemos de qué cafetería es tu carrito. Vacíalo y vuelve a agregar los productos."
            return
        }
        val orderItems = buildOrderItems(_items.value)
        if (orderItems == null) {
            _checkoutError.value = "Hay productos viejos en tu carrito. Vacíalo y vuelve a agregarlos."
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            _checkoutError.value = null
            try {
                val notas = buildOrderNotes(_items.value, _notaGeneral.value)
                val hora = _horaElegida.value?.let(::millisAIso)
                val pedido = enviarPedido(usuarioId, cafeteriaId, orderItems, notas, hora)
                clearCart()
                _notaGeneral.value = ""
                _createdOrder.value = pedido
            } catch (e: Exception) {
                _checkoutError.value = mensajeDeError(e, "confirmar tu pedido")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun clearCheckoutError() {
        _checkoutError.value = null
    }

    fun consumeCreatedOrder() {
        _createdOrder.value = null
    }
}
