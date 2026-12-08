package com.example.cafeenlinea.ui.home.model

import com.example.cafeenlinea.common.TextoBusqueda

/**
 * Modelos de la pantalla de la cafeteria. Ahora el menu se arma en la app a partir
 * de los productos de tu servidor (ver CafeteriaRepository), pero la pantalla sigue
 * usando estos mismos modelos.
 *
 * Los `id` (Int) son LOCALES de cada lista, igual que antes: solo sirven para las
 * claves de la UI. El id REAL del producto en el servidor viaja en `productId`
 * (lo necesita crearPedido en la siguiente etapa).
 */

/** Encabezado de la cafeteria. */
data class Shop(
    val name: String,
    val tagline: String,
    val promo: String
)

/** Un platillo destacado (carrusel superior). */
data class FeaturedItem(
    val id: Int,
    val name: String,
    val badge: String,
    val price: Double,
    val priceText: String,
    val image: String,
    val productId: String = "",
    /** Seccion (categoria) del platillo, para saber que extras le tocan. */
    val section: String = "",
    /** Minutos que tarda en prepararse (los pone el dueño o el vendedor). */
    val prepMin: Int = 0,
    /** Extras que el vendedor le marcó; vacía = los de su categoría. */
    val extrasIds: List<String> = emptyList()
)

/** Un producto del menu dentro de una seccion. */
data class CafeteriaProduct(
    val id: Int,
    val name: String,
    val description: String,
    val badge: String,
    val section: String,
    val price: Double,
    val priceText: String,
    val image: String,
    val productId: String = "",
    /** Minutos que tarda en prepararse (los pone el dueño o el vendedor). */
    val prepMin: Int = 0,
    /** Extras que el vendedor le marcó; vacía = los de su categoría. */
    val extrasIds: List<String> = emptyList()
)

/** Una seccion del menu (en el servidor es la `categoria` del producto). */
data class CafeteriaSection(
    val name: String,
    val note: String,
    val products: List<CafeteriaProduct>
)

/** Un combo (platillo + bebida a precio cerrado). `includes` sale de la descripcion. */
data class Combo(
    val id: Int,
    val name: String,
    val includes: String,
    val price: Double,
    val priceText: String,
    val image: String,
    val productId: String = ""
)

/**
 * Un extra que se cobra aparte (ej. leche vegetal).
 * [aplicaA]: categorias donde se ofrece (las elige el vendedor); vacia = en todo el menu.
 */
data class Extra(
    val id: Int,
    val name: String,
    val price: Double,
    val priceText: String,
    val productId: String = "",
    val aplicaA: List<String> = emptyList()
)

/** true si el extra se ofrece en un producto de la [categoria] dada (sin importar acentos ni mayusculas). */
fun Extra.seOfreceEn(categoria: String): Boolean =
    aplicaA.isEmpty() || aplicaA.any { TextoBusqueda.normalizar(it) == TextoBusqueda.normalizar(categoria) }

/** Los extras que se ofrecen en un producto de la [categoria] dada. */
fun List<Extra>.para(categoria: String): List<Extra> = filter { it.seOfreceEn(categoria) }

/**
 * Los extras de UN producto: los que el vendedor le marcó a ese producto; si no le
 * marcó ninguno, los que se ofrecen en su categoría.
 */
fun List<Extra>.paraProducto(extrasIds: List<String>, categoria: String): List<Extra> =
    if (extrasIds.isNotEmpty()) filter { it.productId in extrasIds } else para(categoria)

/** Menu completo ya armado para la pantalla. */
data class CafeteriaHomeResponse(
    val shop: Shop,
    val featured: List<FeaturedItem>,
    val sections: List<CafeteriaSection>,
    val combos: List<Combo>,
    val combosNote: String,
    val extras: List<Extra>
)

/**
 * Contenido del menu de una cafeteria (datos crudos/cargados). Se reutiliza
 * con [com.example.cafeenlinea.ui.home.viewmodel.applyFilters] para busqueda y chips.
 */
data class CafeteriaHomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val shop: Shop? = null,
    val featured: List<FeaturedItem> = emptyList(),
    val sections: List<CafeteriaSection> = emptyList(),
    val combos: List<Combo> = emptyList(),
    val combosNote: String = "",
    val extras: List<Extra> = emptyList(),
    val searchQuery: String = "",
    val selectedSection: String? = null,
    val sectionNames: List<String> = emptyList(),
    val noResults: Boolean = false
)

/** Estado de una cafeteria en la lista desplegable del Home. */
data class CafeteriaListItemUiState(
    val id: String,
    val nombre: String,
    val expanded: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Menu cacheado en memoria (crudo, sin filtrar) mientras la pantalla siga abierta. */
    val menu: CafeteriaHomeUiState? = null
) {
    val isEmpty: Boolean get() = !isLoading && error == null && menu != null &&
        menu.featured.isEmpty() && menu.sections.isEmpty() && menu.combos.isEmpty() && menu.extras.isEmpty()
}

/** Estado de la pantalla Home con multiples cafeterias desplegables. */
data class HomeScreenUiState(
    val isLoading: Boolean = false,
    /** Deslizar hacia abajo: se vuelven a pedir los menús abiertos (precios, stock, agotados). */
    val isRefreshing: Boolean = false,
    val error: String? = null,
    /** Mensaje informativo cuando no hay cafeterias que mostrar (no es error de sesion). */
    val emptyMessage: String? = null,
    val cafeterias: List<CafeteriaListItemUiState> = emptyList()
)