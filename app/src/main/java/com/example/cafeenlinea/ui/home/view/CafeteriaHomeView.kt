package com.example.cafeenlinea.ui.home.view

import com.example.cafeenlinea.ui.designsystem.CargaPantalla
import com.example.cafeenlinea.ui.designsystem.EsqueletoMenu
import com.example.cafeenlinea.ui.home.model.paraProducto

import androidx.compose.foundation.layout.WindowInsets


import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

import kotlinx.coroutines.launch

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.foundation.lazy.rememberLazyListState

import com.example.cafeenlinea.ui.designsystem.Formas

import com.example.cafeenlinea.ui.designsystem.Espacio

import com.example.cafeenlinea.ui.designsystem.BotonPrimario
import com.example.cafeenlinea.ui.designsystem.BotonTexto

import com.example.cafeenlinea.ui.designsystem.AppSearchField

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cafeenlinea.R
import com.example.cafeenlinea.ui.cart.model.CartItem
import com.example.cafeenlinea.ui.cart.viewmodel.CartViewModel
import androidx.compose.material3.AlertDialog
import com.example.cafeenlinea.ui.home.model.CafeteriaHomeUiState
import com.example.cafeenlinea.ui.home.model.CafeteriaListItemUiState
import com.example.cafeenlinea.ui.home.model.Extra
import com.example.cafeenlinea.ui.home.model.para
import com.example.cafeenlinea.ui.home.model.Shop
import com.example.cafeenlinea.ui.home.viewmodel.CafeteriaHomeViewModel

@Composable
fun CafeteriaHomeView(
    onBack: () -> Unit = {},
    viewModel: CafeteriaHomeViewModel = viewModel(),
    cartViewModel: CartViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var selected by remember { mutableStateOf<ProductoElegido?>(null) }
    val pendiente by cartViewModel.pendiente.collectAsState()
    val carrito by cartViewModel.cafeteria.collectAsState()
    val listState = rememberLazyListState()

    // Sin márgenes de sistema propios: la pantalla principal ya deja el espacio de la
    // barra de estado; si se aplica dos veces, el buscador queda muy abajo
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading && uiState.cafeterias.isEmpty() -> {
                    CargaPantalla(stringResource(R.string.carga_cafeterias))
                }

                uiState.error != null && uiState.cafeterias.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(Espacio.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Espacio.m)
                    ) {
                        Text(uiState.error!!, color = MaterialTheme.colorScheme.error)
                        BotonPrimario(onClick = viewModel::cargarCafeterias) { Text(stringResource(R.string.action_retry)) }
                    }
                }

                uiState.emptyMessage != null -> {
                    Text(
                        text = uiState.emptyMessage!!,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(Espacio.xl),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    val scope = rememberCoroutineScope()
                    // Posición del buscador de cada cafetería en la lista (para regresar a él)
                    val indiceBuscador = remember(uiState.cafeterias) {
                        var indice = 0
                        buildMap {
                            uiState.cafeterias.forEach { item ->
                                indice++ // encabezado de la cafetería
                                if (item.expanded && item.menu != null) {
                                    indice++ // datos de la tienda
                                    put(item.id, indice)
                                    indice += 3 // buscador + categorías + menú
                                }
                                indice++ // línea divisoria
                            }
                        }
                    }
                    // Al buscar o elegir categoría estando abajo, se vuelve al inicio de los resultados
                    fun irAResultados(cafeteriaId: String) {
                        val destino = indiceBuscador[cafeteriaId] ?: return
                        if (listState.firstVisibleItemIndex > destino) {
                            scope.launch { listState.animateScrollToItem(destino) }
                        }
                    }

                    // Deslizar hacia abajo vuelve a pedir el menú (precios, agotados)
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = viewModel::refresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = Espacio.l)
                        ) {
                            uiState.cafeterias.forEach { item ->
                                val visibleMenu = viewModel.menuVisible(item)
                                item(key = item.id) {
                                    CafeteriaHeader(
                                        item = item,
                                        onToggle = { viewModel.toggleExpand(item.id) },
                                        onRetry = { viewModel.reintentarMenu(item.id) }
                                    )
                                }
                                if (item.expanded && item.menu != null && visibleMenu != null) {
                                    item(key = item.id + "_tienda") {
                                        visibleMenu.shop?.let { ShopHeader(it, Modifier.padding(bottom = Espacio.m)) }
                                    }
                                    // Solo el buscador queda fijo arriba mientras se baja por el menú
                                    stickyHeader(key = item.id + "_buscador") {
                                        MenuSearchBar(
                                            query = visibleMenu.searchQuery,
                                            onSearch = { query ->
                                                viewModel.onSearchQueryChange(item.id, query)
                                                irAResultados(item.id)
                                            }
                                        )
                                    }
                                    item(key = item.id + "_categorias") {
                                        // Categorías en burbujas redondas de color, como en las apps de comida
                                        CategoryBubbleRow(
                                            categorias = visibleMenu.sectionNames,
                                            seleccionada = visibleMenu.selectedSection,
                                            onSelect = { name -> viewModel.onSectionSelected(item.id, name) }
                                        )
                                    }
                                    item(key = item.id + "_menu") {
                                        CafeteriaMenuContent(
                                            menu = visibleMenu,
                                            // Cada producto se agrega con su cafetería: el pedido va a esa
                                            onAddToCart = { cartItem -> cartViewModel.addItem(cartItem, item.id, item.nombre) },
                                            onSelectProduct = { target, extras ->
                                                selected = ProductoElegido(target, extras, item.id, item.nombre)
                                            }
                                        )
                                    }
                                }
                                item(key = item.id + "_linea") {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { elegido ->
        ProductDetailSheet(
            target = elegido.target,
            extras = elegido.extras,
            onDismiss = { selected = null },
            onAdd = { item ->
                cartViewModel.addItem(item, elegido.cafeteriaId, elegido.cafeteriaNombre)
                selected = null
            }
        )
    }

    // Un pedido va a una sola cafetería, como en las apps de comida a domicilio
    pendiente?.let { producto ->
        AlertDialog(
            onDismissRequest = cartViewModel::dismissPending,
            title = { Text(stringResource(R.string.cart_replace_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.cart_replace_body,
                        carrito?.nombre.orEmpty(),
                        producto.cafeteria.nombre
                    )
                )
            },
            confirmButton = {
                BotonTexto(onClick = cartViewModel::replaceCartWithPending) {
                    Text(stringResource(R.string.cart_replace_confirm))
                }
            },
            dismissButton = {
                BotonTexto(onClick = cartViewModel::dismissPending) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

/** Producto abierto en el detalle, con la cafetería de donde se eligió. */
private data class ProductoElegido(
    val target: DetailTarget,
    val extras: List<Extra>,
    val cafeteriaId: String,
    val cafeteriaNombre: String
)

/**
 * Fila de la cafetería (se toca para abrir o cerrar su menú) y, abierta, los
 * estados de carga, error o menú vacío. El menú va en sus propias filas de la lista.
 */
@Composable
private fun CafeteriaHeader(
    item: CafeteriaListItemUiState,
    onToggle: () -> Unit,
    onRetry: () -> Unit
) {
    // Sin tarjeta: cada cafetería es una fila plana separada por una línea, como en las apps de comida
    Column(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = Espacio.l, vertical = Espacio.l),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null)
                }
                Spacer(Modifier.width(Espacio.m))
                Text(
                    text = item.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (item.expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            if (item.expanded) {
                when {
                    // Mientras llega el menú se ve su forma (buscador, categorías y productos)
                    item.isLoading -> EsqueletoMenu()

                    item.error != null -> {
                        Column(
                            modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.s),
                            verticalArrangement = Arrangement.spacedBy(Espacio.s)
                        ) {
                            Text(item.error, color = MaterialTheme.colorScheme.error)
                            BotonPrimario(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                        }
                    }

                    item.isEmpty -> {
                        Text(
                            text = stringResource(R.string.home_menu_empty),
                            modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.m),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                }
            }
        }
    }
}

/**
 * Buscador del menú. Va fijo arriba de la lista mientras se baja, con fondo
 * para que los productos no se vean por debajo.
 */
@Composable
private fun MenuSearchBar(query: String, onSearch: (String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        AppSearchField(
            value = query,
            onValueChange = onSearch,
            placeholder = stringResource(R.string.home_search_placeholder),
            modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.s)
        )
    }
}

@Composable
private fun CafeteriaMenuContent(
    menu: CafeteriaHomeUiState,
    onAddToCart: (CartItem) -> Unit,
    onSelectProduct: (DetailTarget, List<Extra>) -> Unit
) {
    val extrasDeMenu = menu.extras
    Column(
        verticalArrangement = Arrangement.spacedBy(Espacio.l),
        modifier = Modifier.padding(top = Espacio.l, bottom = Espacio.l)
    ) {

        if (menu.noResults) {
            Text(
                text = stringResource(R.string.home_no_results),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Espacio.l)
            )
        }

        if (menu.featured.isNotEmpty()) {
            SectionTitle(stringResource(R.string.home_section_featured))
            LazyRow(
                contentPadding = PaddingValues(horizontal = Espacio.l),
                horizontalArrangement = Arrangement.spacedBy(Espacio.l)
            ) {
                items(menu.featured) { featured ->
                    FeaturedCard(
                        item = featured,
                        onClick = {
                            onSelectProduct(
                                DetailTarget(
                                    cartId = "featured_${featured.productId.ifBlank { featured.id.toString() }}",
                                    name = featured.name,
                                    description = "",
                                    badge = featured.badge,
                                    sectionNote = "",
                                    price = featured.price,
                                    priceText = featured.priceText,
                                    image = featured.image,
                                    productId = featured.productId,
                                    prepMin = featured.prepMin
                                ),
                                // Los extras que el vendedor le puso a este producto (o a su categoría)
                                extrasDeMenu.paraProducto(featured.extrasIds, featured.section)
                            )
                        }
                    )
                }
            }
        }

        menu.sections.forEach { section ->
            Column(
                modifier = Modifier.padding(horizontal = Espacio.l)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                    Text(
                        text = section.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (section.note.isNotBlank()) {
                        Text(
                            text = section.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                section.products.forEach { product ->
                    MenuItemCard(
                        product = product,
                        onClick = {
                            onSelectProduct(
                                DetailTarget(
                                    cartId = "product_${product.productId.ifBlank { "${section.name}_${product.id}" }}",
                                    name = product.name,
                                    description = product.description,
                                    badge = product.badge,
                                    sectionNote = section.note,
                                    price = product.price,
                                    priceText = product.priceText,
                                    image = product.image,
                                    productId = product.productId,
                                    prepMin = product.prepMin
                                ),
                                extrasDeMenu.paraProducto(product.extrasIds, section.name)
                            )
                        }
                    )
                }
            }
        }

        if (menu.combos.isNotEmpty()) {
            SectionTitle(stringResource(R.string.home_section_combos))
            LazyRow(
                contentPadding = PaddingValues(horizontal = Espacio.l),
                horizontalArrangement = Arrangement.spacedBy(Espacio.l)
            ) {
                items(menu.combos) { combo ->
                    ComboCard(
                        combo = combo,
                        onAdd = onAddToCart,
                        // Tocar el combo abre su detalle, igual que un producto
                        onClick = {
                            onSelectProduct(
                                DetailTarget(
                                    cartId = "combo_${combo.id}",
                                    name = combo.name,
                                    description = combo.includes,
                                    badge = "",
                                    sectionNote = menu.combosNote,
                                    price = combo.price,
                                    priceText = combo.priceText,
                                    image = combo.image,
                                    productId = combo.productId
                                ),
                                extrasDeMenu.paraProducto(emptyList(), "Combos")
                            )
                        }
                    )
                }
            }
            if (menu.combosNote.isNotBlank()) {
                Text(
                    text = menu.combosNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Espacio.l)
                )
            }
        }

        if (menu.extras.isNotEmpty()) {
            SectionTitle(stringResource(R.string.home_section_extras))
            Column(modifier = Modifier.padding(horizontal = Espacio.l)) {
                menu.extras.forEach { extra ->
                    Row(
                        modifier = Modifier
                            .padding(vertical = Espacio.l)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(extra.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = extra.priceText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

/** Encabezado con el nombre de la cafetería, su lema y el banner de promoción. */
@Composable
private fun ShopHeader(shop: Shop, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = Espacio.l),
        verticalArrangement = Arrangement.spacedBy(Espacio.s)
    ) {
        if (shop.tagline.isNotBlank()) {
            Text(
                text = shop.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (shop.promo.isNotBlank()) {
            // Promo en el verde de acento, como las ofertas de las apps de comida
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Formas.mediana)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .padding(Espacio.m),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.LocalOffer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(Espacio.s))
                Text(
                    text = shop.promo,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Encabezado de sección dentro del scroll. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = Espacio.l)
    )
}