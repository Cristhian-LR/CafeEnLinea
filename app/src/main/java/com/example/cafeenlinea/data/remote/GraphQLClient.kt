package com.example.cafeenlinea.data.remote

import com.example.cafeenlinea.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------
// Modelos (reflejan los tipos de tu schema.graphql)
// Si ya tienes clases con estos nombres en otro paquete, no hay conflicto
// mientras no importes las dos a la vez.
// ---------------------------------------------------------------------------
data class Dinero(val monto: Double, val moneda: String)
data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val escuelaId: String? = null,
    val cafeteriaId: String?,
    val fotoPerfilUrl: String? = null,
    /** CLIENTE, VENDEDOR, JEFE, ADMIN_ESCUELA o ADMIN_PLATAFORMA. */
    val rol: String? = null
)
data class Sesion(val token: String, val expiraEn: Int, val usuario: Usuario)
data class Escuela(
    val id: String,
    val clave: String,
    val nombre: String,
    val ciudad: String = "",
    /** Solo lo piden las consultas del administrador; null en las demás. */
    val activa: Boolean? = null,
    val cafeterias: List<Cafeteria>? = null
)
data class Cafeteria(val id: String, val nombre: String)
data class Inventario(
    val stock: Int,
    val requiereReposicion: Boolean,
    /** Con este stock o menos, el producto aparece en "por reponer". */
    val puntoReorden: Int = 0,
    val cantidadReposicion: Int = 0
)
data class Producto(
    val id: String,
    val nombre: String,
    val disponible: Boolean,
    val precio: Dinero,
    val inventario: Inventario,
    val descripcion: String,
    val categoria: String,
    val imagenUrl: String?,      // URL de Cloudinary; null si el producto no tiene imagen
    val destacado: Boolean,
    val etiqueta: String,
    val tiempoPreparacionMin: Int = 5,
    /**
     * Solo en los extras: categorías donde se ofrecen (ej. ["Café"]). Vacía o null = en todo el menú.
     * Puede llegar null si el servidor todavía no tiene el campo.
     */
    val aplicaA: List<String>? = null,
    /**
     * Solo en productos normales: ids de los extras que se le pueden agregar. Vacía = los
     * de su categoría. Puede llegar null si el servidor todavía no tiene el campo.
     */
    val extras: List<String>? = null,
    /**
     * Ya está listo para entregar (aguas, refrescos): no suma minutos al pedido.
     * Puede llegar null si el servidor todavía no tiene el campo.
     */
    val sinPreparacion: Boolean? = null
)
data class ItemPedido(val nombreProducto: String, val cantidad: Int, val precioUnitario: Dinero? = null)
data class Pedido(
    val id: String,
    val estado: String,
    val total: Dinero? = null,
    val items: List<ItemPedido> = emptyList(),
    // Solo los piden las consultas del vendedor; en las demás llegan null
    val notas: String? = null,
    val horaRecogida: String? = null,
    val tiempoEstimadoMin: Int? = null,
    val creadoEn: String? = null,
    val historial: List<CambioEstado>? = null,
    /** Solo lo ve el comprador: lo muestra al recoger y el vendedor lo pide para entregar. */
    val codigoRecogida: String? = null,
    /** 1 = el siguiente en la cocina; null si ya salió de la cola. */
    val posicionEnCola: Int? = null,
    /** true si el alumno eligió la hora de recogida. Solo lo pide la consulta del vendedor. */
    val programado: Boolean? = null
)
/** Un cambio de estado del pedido, con su fecha ISO. */
data class CambioEstado(val estado: String, val fecha: String)

/**
 * "Si pides ahora, recoges a las 10:25": se calcula antes de confirmar el pedido.
 * Si se preguntó por una hora y [disponible] es false, la cocina ya tiene apartados a
 * esa hora pedidos que se hicieron antes: [horaRecogida] trae la siguiente hora libre.
 */
data class EstimacionRecogida(
    val tiempoEstimadoMin: Int,
    val horaRecogida: String,
    val pedidosEnCola: Int,
    /** Lo más pronto que puede estar el pedido (ISO). */
    val masTemprana: String? = null,
    val disponible: Boolean = true
)

/** Aviso de un cambio de estado de un pedido del comprador. [fecha] en ISO. */
data class Notificacion(val pedidoId: String, val estado: String, val mensaje: String, val fecha: String)

// ---- Reportes ----
/** Ventas de una cafetería (solo cuenta como ingreso lo ENTREGADO). */
data class ResumenCafeteria(
    val cafeteriaId: String,
    val nombreCafeteria: String,
    val pedidos: Int,
    val entregados: Int,
    val cancelados: Int,
    val ingresos: Dinero,
    val ticketPromedio: Dinero
)
/** Promedios en minutos; null si todavía no hay pedidos entregados para medir. */
data class TiemposCafeteria(
    val pedidosMedidos: Int,
    val promedioPreparacionMin: Double? = null,
    val promedioTotalMin: Double? = null
)
/** Métricas de una hora del día (0 a 23). */
data class VentaPorHora(val hora: Int, val pedidos: Int, val piezas: Int, val entregados: Int, val ingresos: Double)
data class ProductoMasVendido(val nombreProducto: String, val unidadesVendidas: Int, val ingresosTotales: Dinero)

/** Moneda del catálogo (la administra la plataforma). */
data class Moneda(
    val id: String,
    val codigo: String,
    val nombre: String,
    val simbolo: String,
    val decimales: Int,
    val activa: Boolean? = null
)

/** Cafetería vista por su dueño o por el administrador (incluye las que aún no ven los alumnos). */
data class CafeteriaNegocio(
    val id: String,
    val nombre: String,
    val ubicacion: String? = null,
    val activa: Boolean = false,
    val escuela: Escuela? = null
)

/**
 * Negocio de un dueño (JEFE). [estado]: EN_REVISION, APROBADO o RECHAZADO.
 * Mientras no esté aprobado, sus cafeterías no aparecen a los alumnos.
 */
data class Negocio(
    val id: String,
    val nombre: String,
    val estado: String,
    val motivoRechazo: String? = null,
    val creadoEn: String? = null,
    val dueno: Usuario? = null,
    val cafeterias: List<CafeteriaNegocio>? = null
)
data class RegistroNegocioPayload(val negocio: Negocio, val sesion: Sesion)

/** Datos del registro de una cafetería por su dueño. La escuela va por id o por nombre. */
data class RegistroCafeteriaInput(
    val nombreDueno: String,
    val correo: String,
    val password: String,
    val nombreNegocio: String,
    val nombreCafeteria: String,
    val ubicacion: String,
    val escuelaId: String?,
    val nombreEscuela: String,
    val ciudadEscuela: String?,
    /** Código que llegó al correo del dueño. */
    val codigoVerificacion: String = "",
    /** El servidor no crea la cuenta si no se aceptaron los términos. */
    val aceptaTerminos: Boolean = false
)

/** Datos para crear o editar un producto desde la pantalla del vendedor. */
data class ProductoInput(
    val nombre: String,
    val precio: Double,
    val moneda: String,
    val categoria: String,
    val descripcion: String,
    val tiempoPreparacionMin: Int,
    val destacado: Boolean,
    val etiqueta: String,
    /** Solo en los extras: categorías donde se ofrecen. Vacía = en todo el menú. */
    val aplicaA: List<String> = emptyList(),
    /** Solo en productos normales: ids de los extras que se le pueden agregar. */
    val extras: List<String> = emptyList(),
    /** Ya está listo para entregar: no pasa por la cocina. */
    val sinPreparacion: Boolean = false,
    val imagenUrl: String?,
    /** Solo al crear: el servidor exige inventario inicial. */
    val stockInicial: Int,
    val puntoReorden: Int
)

enum class TipoRecursoImagen {
    PRODUCTO,
    PERFIL
}

data class FirmaCloudinary(
    val signature: String,
    val timestamp: Int,
    val apiKey: String,
    val cloudName: String,
    val folder: String,
    val uploadPreset: String
)

/** El servidor respondio con un error de negocio (ej. "Stock insuficiente", "Credenciales invalidas"). */
class ApiException(mensaje: String, val codigo: String? = null) : Exception(mensaje)

/** No hubo respuesta: sin internet, servidor dormido que no alcanzo a despertar, timeout... */
class SinConexionException :
    Exception("No se pudo conectar con el servidor. Revisa tu internet e intenta de nuevo.")

/** El token expiro o la sesion se cerro en Redis: hay que volver al login. */
class SesionExpiradaException : Exception("Tu sesion expiro. Inicia sesion de nuevo.")

// ---------------------------------------------------------------------------
// Retrofit: GraphQL es un unico POST a la raiz con { query, variables }
// ---------------------------------------------------------------------------
internal data class GraphQLRequest(val query: String, val variables: Map<String, Any?>? = null)

internal interface GraphQLService {
    @POST("/")
    suspend fun ejecutar(@Body cuerpo: GraphQLRequest): Response<JsonObject>
}

// ---------------------------------------------------------------------------
// Consultas (una sola linea cada una; "\$" es el simbolo $ de GraphQL en Kotlin)
// ---------------------------------------------------------------------------
private const val Q_LOGIN = "mutation(\$correo: String!, \$password: String!) { login(correo: \$correo, password: \$password) { token expiraEn usuario { id nombre correo rol escuelaId cafeteriaId } } }"
private const val Q_REGISTRO = "mutation(\$nombre: String!, \$correo: String!, \$password: String!, \$escuelaId: ID!, \$codigoVerificacion: String, \$aceptaTerminos: Boolean) { registro(nombre: \$nombre, correo: \$correo, password: \$password, escuelaId: \$escuelaId, codigoVerificacion: \$codigoVerificacion, aceptaTerminos: \$aceptaTerminos) { token expiraEn usuario { id nombre correo rol escuelaId cafeteriaId } } }"
// Alumnos: solo escuelas que ya tienen cafeterías; y el código para confirmar el correo
private const val Q_ESCUELAS_CON_CAFETERIAS = "query { escuelas(conCafeterias: true) { id clave nombre ciudad } }"
private const val M_SOLICITAR_CODIGO_REGISTRO = "mutation(\$correo: String!, \$nombre: String) { solicitarCodigoRegistro(correo: \$correo, nombre: \$nombre) }"
private const val Q_REGISTRO_ESCUELA_NUEVA = "mutation(\$nombre: String!, \$correo: String!, \$password: String!, \$nombreEscuela: String!, \$ciudadEscuela: String) { registro(nombre: \$nombre, correo: \$correo, password: \$password, nombreEscuela: \$nombreEscuela, ciudadEscuela: \$ciudadEscuela) { token expiraEn usuario { id nombre correo rol escuelaId cafeteriaId } } }"
private const val Q_LOGOUT = "mutation { logout }"
private const val Q_ME = "query { me { id nombre correo rol escuelaId cafeteriaId fotoPerfilUrl } }"
private const val Q_ESCUELAS = "query { escuelas { id clave nombre ciudad } }"
private const val Q_CAFETERIAS = "query(\$escuelaId: ID!) { cafeteriasPorEscuela(escuelaId: \$escuelaId) { id nombre } }"
private const val CAMPOS_PRODUCTO_MENU = "id nombre disponible precio { monto moneda } inventario { stock requiereReposicion } descripcion categoria imagenUrl destacado etiqueta tiempoPreparacionMin"
private fun qProductos(campos: String) = "query(\$cafeteriaId: ID!) { productosPorCafeteria(cafeteriaId: \$cafeteriaId) { $campos } }"
private const val Q_CAFETERIA = "query(\$id: ID!) { cafeteria(id: \$id) { id nombre } }"
// El comprador ve su código de recogida, la hora, su lugar en la fila y el historial de estados
private const val CAMPOS_PEDIDO_CLIENTE = "id estado creadoEn total { monto moneda } items { nombreProducto cantidad precioUnitario { monto moneda } } notas horaRecogida tiempoEstimadoMin codigoRecogida posicionEnCola historial { estado fecha }"
private const val Q_CREAR_PEDIDO = "mutation(\$usuarioId: ID!, \$cafeteriaId: ID!, \$items: [ItemPedidoInput!]!, \$notas: String, \$horaRecogida: String) { crearPedido(usuarioId: \$usuarioId, cafeteriaId: \$cafeteriaId, items: \$items, notas: \$notas, horaRecogida: \$horaRecogida) { $CAMPOS_PEDIDO_CLIENTE } }"
private const val Q_PEDIDOS = "query(\$usuarioId: ID!) { pedidosPorUsuario(usuarioId: \$usuarioId) { $CAMPOS_PEDIDO_CLIENTE } }"
private const val Q_ESTIMAR_RECOGIDA = "query(\$cafeteriaId: ID!, \$items: [ItemPedidoInput!]!, \$horaRecogida: String) { estimarRecogida(cafeteriaId: \$cafeteriaId, items: \$items, horaRecogida: \$horaRecogida) { tiempoEstimadoMin horaRecogida pedidosEnCola masTemprana disponible } }"
private const val M_CANCELAR_PEDIDO = "mutation(\$pedidoId: ID!) { cancelarPedido(pedidoId: \$pedidoId) { $CAMPOS_PEDIDO_CLIENTE } }"
private const val Q_MIS_NOTIFICACIONES = "query(\$limite: Int) { misNotificaciones(limite: \$limite) { pedidoId estado mensaje fecha } }"
private const val M_REGISTRAR_DISPOSITIVO = "mutation(\$token: String!) { registrarDispositivo(token: \$token) }"
private const val M_QUITAR_DISPOSITIVO = "mutation(\$token: String!) { quitarDispositivo(token: \$token) }"
private const val M_SOLICITAR_FIRMA = "mutation(\$tipo: TipoRecursoImagen!, \$cafeteriaId: ID) { solicitarFirmaSubida(tipo: \$tipo, cafeteriaId: \$cafeteriaId) { signature timestamp apiKey cloudName folder uploadPreset } }"
// ---- Cuenta: recuperar y cambiar contraseña, cambiar nombre ----
private const val M_SOLICITAR_RECUPERACION = "mutation(\$correo: String!) { solicitarRecuperacionPassword(correo: \$correo) }"
private const val M_RESTABLECER_PASSWORD = "mutation(\$correo: String!, \$codigo: String!, \$nuevaPassword: String!) { restablecerPassword(correo: \$correo, codigo: \$codigo, nuevaPassword: \$nuevaPassword) }"
private const val M_CAMBIAR_PASSWORD = "mutation(\$actual: String!, \$nueva: String!) { cambiarPassword(actual: \$actual, nueva: \$nueva) }"
private const val M_ACTUALIZAR_MI_NOMBRE = "mutation(\$nombre: String!) { actualizarMiNombre(nombre: \$nombre) { id nombre correo cafeteriaId fotoPerfilUrl } }"
private const val M_ACTUALIZAR_FOTO_PERFIL = "mutation(\$fotoUrl: String!) { actualizarFotoPerfil(fotoUrl: \$fotoUrl) { id nombre correo cafeteriaId fotoPerfilUrl } }"

// ---- Vendedor ----
private const val CAMPOS_PEDIDO_VENDEDOR = "id estado total { monto moneda } items { nombreProducto cantidad } notas horaRecogida tiempoEstimadoMin programado"
private const val CAMPOS_PRODUCTO_VENDEDOR = "id nombre disponible precio { monto moneda } inventario { stock requiereReposicion puntoReorden cantidadReposicion } descripcion categoria imagenUrl destacado etiqueta tiempoPreparacionMin"
private const val Q_COLA = "query(\$cafeteriaId: ID!) { colaCafeteria(cafeteriaId: \$cafeteriaId) { $CAMPOS_PEDIDO_VENDEDOR } }"
private const val M_ESTADO_PEDIDO = "mutation(\$pedidoId: ID!, \$nuevoEstado: String!, \$codigoRecogida: String) { actualizarEstadoPedido(pedidoId: \$pedidoId, nuevoEstado: \$nuevoEstado, codigoRecogida: \$codigoRecogida) { $CAMPOS_PEDIDO_VENDEDOR } }"
private fun mRegistrarProducto(campos: String, opcionales: Set<String>): String {
    // Los campos opcionales solo se mandan si el servidor los conoce (ver conOpcionales)
    val variable = buildString {
        if ("aplicaA" in opcionales) append(", \$aplicaA: [String!]")
        if ("extras" in opcionales) append(", \$extras: [ID!]")
        if ("sinPreparacion" in opcionales) append(", \$sinPreparacion: Boolean")
    }
    val argumento = buildString {
        if ("aplicaA" in opcionales) append(", aplicaA: \$aplicaA")
        if ("extras" in opcionales) append(", extras: \$extras")
        if ("sinPreparacion" in opcionales) append(", sinPreparacion: \$sinPreparacion")
    }
    return "mutation(\$nombre: String!, \$precio: DineroInput!, \$inventario: InventarioInput!, \$cafeteriaId: ID!, \$descripcion: String, \$categoria: String, \$imagenUrl: String, \$destacado: Boolean, \$etiqueta: String, \$tiempoPreparacionMin: Int$variable) { registrarProducto(nombre: \$nombre, precio: \$precio, inventario: \$inventario, cafeteriaId: \$cafeteriaId, descripcion: \$descripcion, categoria: \$categoria, imagenUrl: \$imagenUrl, destacado: \$destacado, etiqueta: \$etiqueta, tiempoPreparacionMin: \$tiempoPreparacionMin$argumento) { $campos } }"
}
private fun mActualizarProducto(campos: String) = "mutation(\$productoId: ID!, \$cambios: ProductoCambiosInput!) { actualizarProducto(productoId: \$productoId, cambios: \$cambios) { $campos } }"
private fun mDisponibilidad(campos: String) = "mutation(\$productoId: ID!, \$disponible: Boolean!) { cambiarDisponibilidadProducto(productoId: \$productoId, disponible: \$disponible) { $campos } }"
private fun qPorReponer(campos: String) = "query(\$cafeteriaId: ID!) { productosPorReponer(cafeteriaId: \$cafeteriaId) { $campos } }"
private fun mReponer(campos: String) = "mutation(\$productoId: ID!, \$cantidad: Int) { reponerInventario(productoId: \$productoId, cantidad: \$cantidad) { $campos } }"
// ---- Negocios (dueño y administrador de la plataforma) ----
private const val CAMPOS_SESION = "token expiraEn usuario { id nombre correo rol escuelaId cafeteriaId }"
private const val CAMPOS_NEGOCIO = "id nombre estado motivoRechazo creadoEn dueno { id nombre correo cafeteriaId } cafeterias { id nombre ubicacion activa escuela { id clave nombre ciudad } }"
private const val CAMPOS_CAFETERIA_NEGOCIO = "id nombre ubicacion activa escuela { id clave nombre ciudad }"
private const val M_REGISTRAR_MI_CAFETERIA = "mutation(\$input: RegistroCafeteriaInput!) { registrarMiCafeteria(input: \$input) { negocio { $CAMPOS_NEGOCIO } sesion { $CAMPOS_SESION } } }"
private const val Q_MI_NEGOCIO = "query { miNegocio { $CAMPOS_NEGOCIO } }"
private const val Q_MIS_VENDEDORES = "query { misVendedores { id nombre correo cafeteriaId } }"
private const val M_REGISTRAR_VENDEDOR = "mutation(\$cafeteriaId: ID!, \$cuenta: CuentaInput!) { registrarVendedor(cafeteriaId: \$cafeteriaId, cuenta: \$cuenta) { id nombre correo cafeteriaId } }"
private const val M_REGISTRAR_CAFETERIA = "mutation(\$nombre: String!, \$ubicacion: String, \$escuelaId: ID, \$nombreEscuela: String, \$ciudadEscuela: String) { registrarCafeteria(nombre: \$nombre, ubicacion: \$ubicacion, escuelaId: \$escuelaId, nombreEscuela: \$nombreEscuela, ciudadEscuela: \$ciudadEscuela) { $CAMPOS_CAFETERIA_NEGOCIO } }"
private const val Q_NEGOCIOS_POR_ESTADO = "query(\$estado: EstadoNegocio!) { negociosPorEstado(estado: \$estado) { $CAMPOS_NEGOCIO } }"
private const val M_APROBAR_NEGOCIO = "mutation(\$negocioId: ID!) { aprobarNegocio(negocioId: \$negocioId) { $CAMPOS_NEGOCIO } }"
private const val M_RECHAZAR_NEGOCIO = "mutation(\$negocioId: ID!, \$motivo: String!) { rechazarNegocio(negocioId: \$negocioId, motivo: \$motivo) { $CAMPOS_NEGOCIO } }"

// ---- Reportes (dueño y administrador de escuela) ----
private const val CAMPOS_RESUMEN = "cafeteriaId nombreCafeteria pedidos entregados cancelados ingresos { monto moneda } ticketPromedio { monto moneda }"
private const val Q_RESUMEN_NEGOCIO = "query { resumenNegocio { $CAMPOS_RESUMEN } }"
private const val Q_RESUMEN_ESCUELA = "query(\$escuelaId: ID!) { resumenEscuela(escuelaId: \$escuelaId) { $CAMPOS_RESUMEN } }"
private const val Q_TIEMPOS = "query(\$cafeteriaId: ID!) { tiemposCafeteria(cafeteriaId: \$cafeteriaId) { pedidosMedidos promedioPreparacionMin promedioTotalMin } }"
private const val Q_HORAS_PICO = "query(\$cafeteriaId: ID!, \$dia: String) { horasPico(cafeteriaId: \$cafeteriaId, dia: \$dia) { hora pedidos piezas entregados ingresos } }"
private const val Q_MAS_VENDIDOS = "query(\$cafeteriaId: ID!) { productosMasVendidos(cafeteriaId: \$cafeteriaId) { nombreProducto unidadesVendidas ingresosTotales { monto moneda } } }"

// ---- Plataforma: escuelas y monedas ----
private const val CAMPOS_ESCUELA_ADMIN = "id clave nombre ciudad activa cafeterias { id nombre }"
private const val Q_ESCUELAS_PLATAFORMA = "query { escuelasPlataforma { $CAMPOS_ESCUELA_ADMIN } }"
private const val Q_ESCUELAS_ACTIVAS = "query { escuelas { $CAMPOS_ESCUELA_ADMIN } }"
private const val M_ESTADO_ESCUELA = "mutation(\$escuelaId: ID!, \$activa: Boolean!) { cambiarEstadoEscuela(escuelaId: \$escuelaId, activa: \$activa) { $CAMPOS_ESCUELA_ADMIN } }"
private const val CAMPOS_MONEDA = "id codigo nombre simbolo decimales activa"
private const val Q_MONEDAS = "query { monedas { $CAMPOS_MONEDA } }"
private const val M_REGISTRAR_MONEDA = "mutation(\$codigo: String!, \$nombre: String!, \$simbolo: String!, \$decimales: Int) { registrarMoneda(codigo: \$codigo, nombre: \$nombre, simbolo: \$simbolo, decimales: \$decimales) { $CAMPOS_MONEDA } }"

// El vendedor no tiene permiso de reportes (es del JEFE): el resumen se calcula con sus pedidos
private const val Q_PEDIDOS_CAFETERIA = "query(\$cafeteriaId: ID!) { pedidosPorCafeteria(cafeteriaId: \$cafeteriaId) { id estado creadoEn total { monto moneda } items { nombreProducto cantidad precioUnitario { monto moneda } } historial { estado fecha } } }"

object ApiClient {

    /**
     * Token en memoria. Para que sobreviva al cerrar la app, guardalo cifrado
     * (EncryptedSharedPreferences o DataStore), no en SharedPreferences normal.
     */
    @Volatile
    var token: String? = null

    private val gson = Gson()

    // 90 s de margen: Render gratis se duerme y tarda ~1 min en despertar.
    private val http = OkHttpClient.Builder()
        .connectTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val t = token
            val peticion = if (t != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $t").build()
            } else chain.request()
            chain.proceed(peticion)
        })
        .build()

    private val service: GraphQLService = Retrofit.Builder()
        .baseUrl(BuildConfig.API_URL)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(GraphQLService::class.java)

    // -------------------------------------------------------------------
    // Sesion
    // -------------------------------------------------------------------

    suspend fun login(correo: String, password: String): Sesion {
        // Tu backend rechaza con 401 CUALQUIER peticion con token invalido, incluso el login.
        token = null
        val sesion: Sesion = ejecutar("login", Q_LOGIN, mapOf("correo" to correo, "password" to password), sesionRequerida = false)
        token = sesion.token
        return sesion
    }

    /**
     * Despierta al servidor (Render gratis se duerme tras un rato sin uso). Se
     * llama en la pantalla de arranque; cualquier error se ignora.
     */
    suspend fun despertarServidor() {
        try {
            service.ejecutar(GraphQLRequest("query { __typename }"))
        } catch (e: Exception) {
            // Sin internet o servidor caído: la app sigue y cada pantalla avisa si falla
        }
    }

    /** Manda al correo un código de 6 dígitos para cambiar la contraseña (no hace falta sesión). */
    suspend fun solicitarRecuperacionPassword(correo: String) {
        token = null
        ejecutar<Boolean>("solicitarRecuperacionPassword", M_SOLICITAR_RECUPERACION, mapOf("correo" to correo), sesionRequerida = false)
    }

    /** Cambia la contraseña con el código del correo; el servidor cierra las sesiones abiertas. */
    suspend fun restablecerPassword(correo: String, codigo: String, nuevaPassword: String) {
        token = null
        ejecutar<Boolean>(
            "restablecerPassword", M_RESTABLECER_PASSWORD,
            mapOf("correo" to correo, "codigo" to codigo, "nuevaPassword" to nuevaPassword),
            sesionRequerida = false
        )
    }

    /** Con sesión: cambia la contraseña pidiendo la actual. Las demás sesiones se cierran. */
    suspend fun cambiarPassword(actual: String, nueva: String) {
        ejecutar<Boolean>("cambiarPassword", M_CAMBIAR_PASSWORD, mapOf("actual" to actual, "nueva" to nueva))
    }

    suspend fun actualizarMiNombre(nombre: String): Usuario =
        ejecutar("actualizarMiNombre", M_ACTUALIZAR_MI_NOMBRE, mapOf("nombre" to nombre))

    /**
     * Crea la cuenta y deja la sesion iniciada (el servidor responde igual que en login).
     * Con [escuelaId] usa una escuela del catalogo; sin el, el servidor busca la escuela
     * por [nombreEscuela] y, si no existe, la crea con [ciudadEscuela] y la agrega al catalogo.
     */
    suspend fun registro(
        nombre: String,
        correo: String,
        password: String,
        escuelaId: String?,
        nombreEscuela: String,
        ciudadEscuela: String?
    ): Sesion {
        token = null
        val cuenta = mapOf("nombre" to nombre, "correo" to correo, "password" to password)
        val sesion: Sesion = if (escuelaId != null) {
            ejecutar("registro", Q_REGISTRO, cuenta + ("escuelaId" to escuelaId), sesionRequerida = false)
        } else {
            ejecutar(
                "registro", Q_REGISTRO_ESCUELA_NUEVA,
                cuenta + mapOf("nombreEscuela" to nombreEscuela, "ciudadEscuela" to ciudadEscuela),
                sesionRequerida = false
            )
        }
        token = sesion.token
        return sesion
    }

    suspend fun logout() {
        try {
            ejecutar<Boolean>("logout", Q_LOGOUT)
        } finally {
            token = null
        }
    }

    suspend fun me(): Usuario = ejecutar("me", Q_ME)

    // -------------------------------------------------------------------
    // Catalogos y productos
    // -------------------------------------------------------------------

    suspend fun escuelas(): List<Escuela> = ejecutar("escuelas", Q_ESCUELAS)

    /** Escuelas que un alumno puede elegir al registrarse: las que ya tienen cafeterías. */
    suspend fun escuelasConCafeterias(): List<Escuela> =
        ejecutar("escuelas", Q_ESCUELAS_CON_CAFETERIAS, sesionRequerida = false)

    /** Manda al correo el código de 6 dígitos para confirmar que es suyo antes de crear la cuenta. */
    suspend fun solicitarCodigoRegistro(correo: String, nombre: String) {
        token = null
        ejecutar<Boolean>(
            "solicitarCodigoRegistro", M_SOLICITAR_CODIGO_REGISTRO,
            mapOf("correo" to correo, "nombre" to nombre), sesionRequerida = false
        )
    }

    /** Alumno: crea la cuenta en una escuela del catálogo con el código que llegó al correo. */
    /** [aceptaTerminos]: marcó la casilla; sin ella el servidor no crea la cuenta. */
    suspend fun registroAlumno(
        nombre: String,
        correo: String,
        password: String,
        escuelaId: String,
        codigo: String,
        aceptaTerminos: Boolean
    ): Sesion {
        token = null
        val sesion: Sesion = ejecutar(
            "registro", Q_REGISTRO,
            mapOf(
                "nombre" to nombre, "correo" to correo, "password" to password,
                "escuelaId" to escuelaId, "codigoVerificacion" to codigo, "aceptaTerminos" to aceptaTerminos
            ),
            sesionRequerida = false
        )
        token = sesion.token
        return sesion
    }

    suspend fun cafeteriasPorEscuela(escuelaId: String): List<Cafeteria> =
        ejecutar("cafeteriasPorEscuela", Q_CAFETERIAS, mapOf("escuelaId" to escuelaId))

    suspend fun cafeteria(id: String): Cafeteria =
        ejecutar("cafeteria", Q_CAFETERIA, mapOf("id" to id))

    suspend fun productos(cafeteriaId: String): List<Producto> =
        conOpcionales { op ->
            ejecutar("productosPorCafeteria", qProductos(campos(CAMPOS_PRODUCTO_MENU, op)), mapOf("cafeteriaId" to cafeteriaId))
        }

    // -------------------------------------------------------------------
    // Pedidos
    // -------------------------------------------------------------------

    /** carrito: productoId -> cantidad. [notas] llega a la cocina (vacía = sin notas). */
    /** [horaRecogida] (ISO) es la hora que eligió el alumno; null = lo antes posible. */
    suspend fun crearPedido(
        usuarioId: String,
        cafeteriaId: String,
        carrito: Map<String, Int>,
        notas: String = "",
        horaRecogida: String? = null
    ): Pedido =
        ejecutar(
            "crearPedido", Q_CREAR_PEDIDO,
            mapOf(
                "usuarioId" to usuarioId,
                "cafeteriaId" to cafeteriaId,
                "items" to itemsPedido(carrito),
                "notas" to notas.takeIf { it.isNotBlank() },
                "horaRecogida" to horaRecogida
            )
        )

    suspend fun pedidosDelUsuario(usuarioId: String): List<Pedido> =
        ejecutar("pedidosPorUsuario", Q_PEDIDOS, mapOf("usuarioId" to usuarioId))

    /**
     * A qué hora se recogería si se pide ahora (no crea nada). Con [horaRecogida] (ISO)
     * dice si a esa hora la cocina tiene lugar o cuál es la siguiente hora libre.
     */
    suspend fun estimarRecogida(cafeteriaId: String, carrito: Map<String, Int>, horaRecogida: String? = null): EstimacionRecogida =
        ejecutar(
            "estimarRecogida", Q_ESTIMAR_RECOGIDA,
            mapOf("cafeteriaId" to cafeteriaId, "items" to itemsPedido(carrito), "horaRecogida" to horaRecogida),
            sesionRequerida = false
        )

    /** Solo mientras siga PENDIENTE; el servidor regresa el stock. */
    suspend fun cancelarPedido(pedidoId: String): Pedido =
        ejecutar("cancelarPedido", M_CANCELAR_PEDIDO, mapOf("pedidoId" to pedidoId))

    private fun itemsPedido(carrito: Map<String, Int>) =
        carrito.map { (id, cantidad) -> mapOf("productoId" to id, "cantidad" to cantidad) }

    // -------------------------------------------------------------------
    // Notificaciones
    // -------------------------------------------------------------------

    /** Avisos de cambios de estado de los pedidos del usuario, los más recientes primero. */
    suspend fun misNotificaciones(limite: Int = 30): List<Notificacion> =
        ejecutar("misNotificaciones", Q_MIS_NOTIFICACIONES, mapOf("limite" to limite))

    /** Guarda en el servidor el token de FCM de este teléfono para recibir push. */
    suspend fun registrarDispositivo(tokenFcm: String) {
        ejecutar<Boolean>("registrarDispositivo", M_REGISTRAR_DISPOSITIVO, mapOf("token" to tokenFcm))
    }

    /** Este teléfono deja de recibir push de la cuenta (se llama antes del logout). */
    suspend fun quitarDispositivo(tokenFcm: String) {
        ejecutar<Boolean>("quitarDispositivo", M_QUITAR_DISPOSITIVO, mapOf("token" to tokenFcm))
    }

    // -------------------------------------------------------------------
    // Reportes
    // -------------------------------------------------------------------

    /** Dueño: ventas de cada cafetería de su negocio. */
    suspend fun resumenNegocio(): List<ResumenCafeteria> = ejecutar("resumenNegocio", Q_RESUMEN_NEGOCIO)

    /** Administrador de escuela: ventas de cada cafetería de la escuela. */
    suspend fun resumenEscuela(escuelaId: String): List<ResumenCafeteria> =
        ejecutar("resumenEscuela", Q_RESUMEN_ESCUELA, mapOf("escuelaId" to escuelaId))

    suspend fun tiemposCafeteria(cafeteriaId: String): TiemposCafeteria =
        ejecutar("tiemposCafeteria", Q_TIEMPOS, mapOf("cafeteriaId" to cafeteriaId))

    /** [dia] con formato AAAA-MM-DD; null = hoy (en la zona horaria de la escuela). */
    suspend fun horasPico(cafeteriaId: String, dia: String? = null): List<VentaPorHora> =
        ejecutar("horasPico", Q_HORAS_PICO, mapOf("cafeteriaId" to cafeteriaId, "dia" to dia))

    suspend fun productosMasVendidos(cafeteriaId: String): List<ProductoMasVendido> =
        ejecutar("productosMasVendidos", Q_MAS_VENDIDOS, mapOf("cafeteriaId" to cafeteriaId))

    // -------------------------------------------------------------------
    // Cloudinary e Imágenes
    // -------------------------------------------------------------------

    /**
     * Solicita una firma de subida autorizada al backend para Cloudinary.
     * Para perfil: tipo = TipoRecursoImagen.PERFIL (sube a perfiles/<usuarioId>).
     */
    suspend fun solicitarFirmaSubida(
        tipo: TipoRecursoImagen,
        cafeteriaId: String? = null
    ): FirmaCloudinary = ejecutar(
        campo = "solicitarFirmaSubida",
        query = M_SOLICITAR_FIRMA,
        variables = mapOf("tipo" to tipo.name, "cafeteriaId" to cafeteriaId)
    )

    /**
     * Persiste en el backend la URL de Cloudinary de la foto de perfil del usuario
     * de la sesion, para que se conserve entre dispositivos.
     */
    suspend fun actualizarFotoPerfil(fotoUrl: String): Usuario = ejecutar(
        campo = "actualizarFotoPerfil",
        query = M_ACTUALIZAR_FOTO_PERFIL,
        variables = mapOf("fotoUrl" to fotoUrl)
    )

    // -------------------------------------------------------------------
    // Vendedor: cola de pedidos, menu, inventario y reportes de su cafeteria
    // -------------------------------------------------------------------

    /** Pedidos activos (PENDIENTE, ACEPTADO, EN_PREPARACION, LISTO) por hora de recogida. */
    suspend fun colaCafeteria(cafeteriaId: String): List<Pedido> =
        ejecutar("colaCafeteria", Q_COLA, mapOf("cafeteriaId" to cafeteriaId))

    /** Para ENTREGADO el servidor exige el [codigoRecogida] que muestra el comprador. */
    suspend fun actualizarEstadoPedido(pedidoId: String, nuevoEstado: String, codigoRecogida: String? = null): Pedido =
        ejecutar(
            "actualizarEstadoPedido", M_ESTADO_PEDIDO,
            mapOf("pedidoId" to pedidoId, "nuevoEstado" to nuevoEstado, "codigoRecogida" to codigoRecogida)
        )

    /** Todos los productos de la cafeteria, también los pausados (a diferencia del menú del cliente). */
    suspend fun productosVendedor(cafeteriaId: String): List<Producto> =
        conOpcionales { op ->
            ejecutar("productosPorCafeteria", qProductos(campos(CAMPOS_PRODUCTO_VENDEDOR, op)), mapOf("cafeteriaId" to cafeteriaId))
        }

    suspend fun registrarProducto(cafeteriaId: String, datos: ProductoInput): Producto =
        conOpcionales { op ->
        ejecutar(
            "registrarProducto", mRegistrarProducto(campos(CAMPOS_PRODUCTO_VENDEDOR, op), op),
            mapOf(
                "cafeteriaId" to cafeteriaId,
                "nombre" to datos.nombre,
                "precio" to mapOf("monto" to datos.precio, "moneda" to datos.moneda),
                "inventario" to mapOf(
                    "stock" to datos.stockInicial,
                    "puntoReorden" to datos.puntoReorden,
                    // Al reponer sin cantidad se suma esto; se toma el stock inicial como referencia
                    "cantidadReposicion" to datos.stockInicial.coerceAtLeast(1)
                ),
                "descripcion" to datos.descripcion,
                "categoria" to datos.categoria,
                "imagenUrl" to datos.imagenUrl,
                "destacado" to datos.destacado,
                "etiqueta" to datos.etiqueta,
                "tiempoPreparacionMin" to datos.tiempoPreparacionMin
            ) + opcionales(op, datos)
        )
        }

    /** Edita un producto. El inventario no se cambia aquí (se usa [reponerInventario]). */
    suspend fun actualizarProducto(productoId: String, datos: ProductoInput): Producto =
        conOpcionales { op ->
        ejecutar(
            "actualizarProducto", mActualizarProducto(campos(CAMPOS_PRODUCTO_VENDEDOR, op)),
            mapOf(
                "productoId" to productoId,
                "cambios" to mapOf(
                    "nombre" to datos.nombre,
                    "precio" to mapOf("monto" to datos.precio, "moneda" to datos.moneda),
                    "descripcion" to datos.descripcion,
                    "categoria" to datos.categoria,
                    // "" quita la imagen; el servidor ignora null
                    "imagenUrl" to (datos.imagenUrl ?: ""),
                    "destacado" to datos.destacado,
                    "etiqueta" to datos.etiqueta,
                    "tiempoPreparacionMin" to datos.tiempoPreparacionMin
                ) + opcionales(op, datos)
            )
        )
        }

    suspend fun cambiarDisponibilidadProducto(productoId: String, disponible: Boolean): Producto =
        conOpcionales { op ->
            ejecutar(
                "cambiarDisponibilidadProducto", mDisponibilidad(campos(CAMPOS_PRODUCTO_VENDEDOR, op)),
                mapOf("productoId" to productoId, "disponible" to disponible)
            )
        }

    suspend fun productosPorReponer(cafeteriaId: String): List<Producto> =
        conOpcionales { op ->
            ejecutar("productosPorReponer", qPorReponer(campos(CAMPOS_PRODUCTO_VENDEDOR, op)), mapOf("cafeteriaId" to cafeteriaId))
        }

    /** Suma [cantidad] al stock; sin cantidad usa la cantidad de reposición del producto. */
    suspend fun reponerInventario(productoId: String, cantidad: Int?): Producto =
        conOpcionales { op ->
            ejecutar("reponerInventario", mReponer(campos(CAMPOS_PRODUCTO_VENDEDOR, op)), mapOf("productoId" to productoId, "cantidad" to cantidad))
        }

    /** Todos los pedidos de la cafetería (también entregados y cancelados), con su historial. */
    suspend fun pedidosCafeteria(cafeteriaId: String): List<Pedido> =
        ejecutar("pedidosPorCafeteria", Q_PEDIDOS_CAFETERIA, mapOf("cafeteriaId" to cafeteriaId))

    // -------------------------------------------------------------------
    // Negocios: alta de cafeterías por su dueño y aprobación de la plataforma
    // -------------------------------------------------------------------

    /** Crea el negocio (en revisión), su primera cafetería y la cuenta del dueño; deja la sesión iniciada. */
    suspend fun registrarMiCafeteria(datos: RegistroCafeteriaInput): Sesion {
        token = null
        val input = mapOf(
            "dueno" to mapOf(
                "nombre" to datos.nombreDueno, "correo" to datos.correo, "password" to datos.password,
                "codigoVerificacion" to datos.codigoVerificacion
            ),
            "nombreNegocio" to datos.nombreNegocio,
            "nombreCafeteria" to datos.nombreCafeteria,
            "ubicacion" to datos.ubicacion,
            "escuelaId" to datos.escuelaId,
            "nombreEscuela" to datos.nombreEscuela.takeIf { datos.escuelaId == null },
            "ciudadEscuela" to datos.ciudadEscuela,
            "aceptaTerminos" to datos.aceptaTerminos
        )
        val payload: RegistroNegocioPayload = ejecutar(
            "registrarMiCafeteria", M_REGISTRAR_MI_CAFETERIA, mapOf("input" to input), sesionRequerida = false
        )
        token = payload.sesion.token
        return payload.sesion
    }

    suspend fun miNegocio(): Negocio = ejecutar("miNegocio", Q_MI_NEGOCIO)

    suspend fun misVendedores(): List<Usuario> = ejecutar("misVendedores", Q_MIS_VENDEDORES)

    /** El dueño da de alta a un vendedor con el código que le llegó al correo del vendedor. */
    suspend fun registrarVendedor(cafeteriaId: String, nombre: String, correo: String, password: String, codigo: String): Usuario =
        ejecutar(
            "registrarVendedor", M_REGISTRAR_VENDEDOR,
            mapOf(
                "cafeteriaId" to cafeteriaId,
                "cuenta" to mapOf("nombre" to nombre, "correo" to correo, "password" to password, "codigoVerificacion" to codigo)
            )
        )

    /** Igual que [solicitarCodigoRegistro], pero sin cerrar la sesión (el dueño da de alta a un vendedor). */
    suspend fun solicitarCodigoVendedor(correo: String, nombre: String) {
        ejecutar<Boolean>(
            "solicitarCodigoRegistro", M_SOLICITAR_CODIGO_REGISTRO,
            mapOf("correo" to correo, "nombre" to nombre), sesionRequerida = false
        )
    }

    /** Abre otra cafetería del negocio. La escuela va por [escuelaId] o por [nombreEscuela] (se crea si es nueva). */
    suspend fun registrarCafeteria(
        nombre: String,
        ubicacion: String,
        escuelaId: String?,
        nombreEscuela: String,
        ciudadEscuela: String?
    ): CafeteriaNegocio = ejecutar(
        "registrarCafeteria", M_REGISTRAR_CAFETERIA,
        mapOf(
            "nombre" to nombre,
            "ubicacion" to ubicacion,
            "escuelaId" to escuelaId,
            "nombreEscuela" to nombreEscuela.takeIf { escuelaId == null },
            "ciudadEscuela" to ciudadEscuela
        )
    )

    suspend fun negociosPorEstado(estado: String): List<Negocio> =
        ejecutar("negociosPorEstado", Q_NEGOCIOS_POR_ESTADO, mapOf("estado" to estado))

    suspend fun aprobarNegocio(negocioId: String): Negocio =
        ejecutar("aprobarNegocio", M_APROBAR_NEGOCIO, mapOf("negocioId" to negocioId))

    suspend fun rechazarNegocio(negocioId: String, motivo: String): Negocio =
        ejecutar("rechazarNegocio", M_RECHAZAR_NEGOCIO, mapOf("negocioId" to negocioId, "motivo" to motivo))

    /**
     * Todas las escuelas, también las suspendidas. Si el servidor desplegado todavía
     * no tiene escuelasPlataforma, se muestran solo las activas.
     */
    suspend fun escuelasPlataforma(): List<Escuela> =
        try {
            ejecutar("escuelasPlataforma", Q_ESCUELAS_PLATAFORMA)
        } catch (e: ApiException) {
            if (e.message?.contains("escuelasPlataforma") != true) throw e
            ejecutar("escuelas", Q_ESCUELAS_ACTIVAS)
        }

    /** Suspende (false) o reactiva (true) una escuela: sus alumnos dejan de poder pedir. */
    suspend fun cambiarEstadoEscuela(escuelaId: String, activa: Boolean): Escuela =
        ejecutar("cambiarEstadoEscuela", M_ESTADO_ESCUELA, mapOf("escuelaId" to escuelaId, "activa" to activa))

    suspend fun monedas(): List<Moneda> = ejecutar("monedas", Q_MONEDAS, sesionRequerida = false)

    suspend fun registrarMoneda(codigo: String, nombre: String, simbolo: String, decimales: Int): Moneda =
        ejecutar(
            "registrarMoneda", M_REGISTRAR_MONEDA,
            mapOf("codigo" to codigo, "nombre" to nombre, "simbolo" to simbolo, "decimales" to decimales)
        )

    // -------------------------------------------------------------------
    // Compatibilidad: aplicaA (en qué categorías se ofrece un extra), extras (los
    // extras de cada producto) y sinPreparacion (productos ya listos) son campos nuevos. Si el servidor desplegado todavía
    // no conoce uno, la consulta se repite sin él y ya no se vuelve a pedir mientras
    // la app siga abierta.
    // -------------------------------------------------------------------

    private val CAMPOS_OPCIONALES = setOf("aplicaA", "extras", "sinPreparacion")

    @Volatile
    private var noSoportados: Set<String> = emptySet()

    private fun campos(base: String, opcionales: Set<String>) =
        (listOf(base) + opcionales.sorted()).joinToString(" ")

    /** Variables de los campos opcionales que el servidor sí conoce. */
    private fun opcionales(soportados: Set<String>, datos: ProductoInput): Map<String, Any?> = buildMap {
        if ("aplicaA" in soportados) put("aplicaA", datos.aplicaA)
        if ("extras" in soportados) put("extras", datos.extras)
        if ("sinPreparacion" in soportados) put("sinPreparacion", datos.sinPreparacion)
    }

    private suspend inline fun <T> conOpcionales(llamada: (Set<String>) -> T): T {
        while (true) {
            val soportados = CAMPOS_OPCIONALES - noSoportados
            try {
                return llamada(soportados)
            } catch (e: ApiException) {
                // GraphQL nombra entre comillas el campo que no conoce: Cannot query field "extras"...
                val desconocido = soportados.firstOrNull { e.message?.contains("\"$it\"") == true } ?: throw e
                noSoportados = noSoportados + desconocido
            }
        }
    }

    // -------------------------------------------------------------------
    // Envia la consulta y traduce los fallos a excepciones claras para la UI
    // -------------------------------------------------------------------

    /** La sesión ya no sirve: se olvida el token y la app regresa al login. */
    private fun sesionVencida(): Nothing {
        val teniaSesion = token != null
        token = null
        if (teniaSesion) SesionEvents.avisarExpirada()
        throw SesionExpiradaException()
    }

    private suspend inline fun <reified T> ejecutar(
        campo: String,
        query: String,
        variables: Map<String, Any?> = emptyMap(),
        sesionRequerida: Boolean = true
    ): T {
        val respuesta = try {
            service.ejecutar(GraphQLRequest(query, variables))
        } catch (e: IOException) {
            throw SinConexionException()
        }

        if (respuesta.code() == 401 && sesionRequerida) {
            sesionVencida()
        }

        val cuerpo: JsonObject? = respuesta.body() ?: respuesta.errorBody()?.string()?.let {
            runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
        }

        val errores = cuerpo?.getAsJsonArray("errors")
        if (errores != null && errores.size() > 0) {
            val primero = errores[0].asJsonObject
            val mensaje = primero.get("message")?.asString
            val codigo = primero.getAsJsonObject("extensions")?.get("code")?.asString
            // El servidor puede rechazar la sesión dentro del cuerpo (código UNAUTHENTICATED)
            if (codigo == "UNAUTHENTICATED" && sesionRequerida && token != null) sesionVencida()
            throw ApiException(mensaje ?: "Error del servidor", codigo)
        }
        if (!respuesta.isSuccessful || cuerpo == null) {
            throw ApiException("El servidor respondio con error ${respuesta.code()}.")
        }

        val dato = cuerpo.getAsJsonObject("data")?.get(campo)
        if (dato == null || dato.isJsonNull) throw ApiException("El servidor devolvio una respuesta vacia.")

        return gson.fromJson(dato, object : TypeToken<T>() {}.type)
    }
}