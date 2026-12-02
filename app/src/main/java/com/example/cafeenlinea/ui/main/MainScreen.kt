package com.example.cafeenlinea.ui.main



import com.example.cafeenlinea.ui.designsystem.AppNavigationBar
import com.example.cafeenlinea.ui.designsystem.appNavigationBarItemColors

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cafeenlinea.data.remote.ApiClient
import com.example.cafeenlinea.ui.auth.data.SessionPreferences
import com.example.cafeenlinea.ui.cart.view.CartView
import com.example.cafeenlinea.ui.cart.viewmodel.CartViewModel
import com.example.cafeenlinea.ui.home.view.CafeteriaHomeView
import com.example.cafeenlinea.ui.orders.view.OrdersView
import com.example.cafeenlinea.ui.orders.viewmodel.OrdersViewModel
import com.example.cafeenlinea.ui.profile.view.ProfileView
import com.example.cafeenlinea.fcm.PushEvents
import com.example.cafeenlinea.fcm.TipoPush
import com.example.cafeenlinea.ui.notifications.data.NotificationPreferences
import com.example.cafeenlinea.ui.notifications.view.NotificationsView
import com.example.cafeenlinea.ui.notifications.viewmodel.NotificationsViewModel
import androidx.compose.ui.res.stringResource
import com.example.cafeenlinea.R
import androidx.annotation.StringRes

private object MainRoutes {
    const val HOME = "main_home"
    const val CART = "main_cart"
    const val ORDERS = "main_orders"
    const val PROFILE = "main_profile"
    /** Mis pedidos › Notificaciones (se abre desde la campanita de Pedidos). */
    const val NOTIFICATIONS = "main_notifications"
}

private data class BottomTab(val route: String, @StringRes val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val bottomTabs = listOf(
    BottomTab(MainRoutes.HOME, R.string.tab_home, Icons.Filled.Home),
    BottomTab(MainRoutes.CART, R.string.tab_cart, Icons.Filled.ShoppingCart),
    BottomTab(MainRoutes.ORDERS, R.string.tab_orders, Icons.AutoMirrored.Filled.ReceiptLong),
    BottomTab(MainRoutes.PROFILE, R.string.tab_profile, Icons.Filled.Person)
)

/** Cambia de tab conservando el estado de cada uno. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Pantalla contenedora tras el login: barra inferior (Home / Carrito / Pedidos / Perfil)
 * con su propio NavHost anidado. El [CartViewModel] y el [OrdersViewModel] se crean
 * aquí (una sola vez) para que su estado sobreviva al cambiar de pestaña.
 *
 * Al confirmar un pedido desde el Carrito, se recargan los pedidos y se abre el tab Pedidos.
 *
 * @param onLogout Se propaga hasta ProfileView; navega de vuelta a Login.
 */
@Composable
fun MainScreen(
    onLogout: () -> Unit
) {
    val innerNavController = rememberNavController()
    val context = LocalContext.current
    val session = remember { SessionPreferences(context) }

    val cartViewModel: CartViewModel = viewModel()
    val ordersViewModel: OrdersViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                OrdersViewModel(
                    usuarioId = { session.userId() },
                    cargarPedidos = ApiClient::pedidosDelUsuario,
                    cancelarPedido = ApiClient::cancelarPedido
                )
            }
        }
    )
    val notificationsViewModel: NotificationsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val prefs = NotificationPreferences(context, session.userId())
                NotificationsViewModel(
                    cargar = { ApiClient.misNotificaciones() },
                    leerUltimaVista = prefs::ultimaVista,
                    guardarUltimaVista = prefs::guardarUltimaVista
                )
            }
        }
    )
    val notificationsState by notificationsViewModel.uiState.collectAsState()

    // Push con la app abierta: pedidos y avisos se actualizan al momento
    LaunchedEffect(Unit) {
        PushEvents.eventos.collect { evento ->
            if (evento.tipo == TipoPush.PEDIDO_ESTADO) {
                ordersViewModel.onPushRecibido()
                notificationsViewModel.refresh()
            }
        }
    }
    // Tocó una notificación: se abre la pestaña de pedidos
    val notificacionTocada by PushEvents.abrirDesdeNotificacion.collectAsState()
    LaunchedEffect(notificacionTocada) {
        if (notificacionTocada != null) {
            ordersViewModel.onPushRecibido()
            innerNavController.navigateToTab(MainRoutes.ORDERS)
            PushEvents.consumirNotificacionTocada()
        }
    }

    // Pedido recién creado: actualiza la lista y lleva al usuario a verlo
    val createdOrder by cartViewModel.createdOrder.collectAsState()
    LaunchedEffect(createdOrder) {
        if (createdOrder != null) {
            ordersViewModel.load()
            innerNavController.navigateToTab(MainRoutes.ORDERS)
            cartViewModel.consumeCreatedOrder()
        }
    }

    Scaffold(
        bottomBar = {
            AppNavigationBar {
                val backStackEntry by innerNavController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination

                bottomTabs.forEach { tab ->
                    val label = stringResource(tab.label)
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        colors = appNavigationBarItemColors(),
                        selected = selected,
                        onClick = { innerNavController.navigateToTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = innerNavController,
            startDestination = MainRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(MainRoutes.HOME) {
                CafeteriaHomeView(cartViewModel = cartViewModel)
            }
            composable(MainRoutes.CART) {
                CartView(
                    cartViewModel = cartViewModel,
                    onCheckout = {
                        // La cafetería sale del carrito: los alumnos no tienen una en su cuenta
                        cartViewModel.confirmOrder(session.userId())
                    }
                )
            }
            composable(MainRoutes.ORDERS) {
                OrdersView(
                    viewModel = ordersViewModel,
                    onGoToMenu = { innerNavController.navigateToTab(MainRoutes.HOME) },
                    avisosSinLeer = notificationsState.sinLeer,
                    onOpenNotifications = { innerNavController.navigate(MainRoutes.NOTIFICATIONS) }
                )
            }
            composable(MainRoutes.NOTIFICATIONS) {
                NotificationsView(
                    viewModel = notificationsViewModel,
                    onBack = { innerNavController.popBackStack() }
                )
            }
            composable(MainRoutes.PROFILE) {
                ProfileView(onLogout = onLogout)
            }
        }
    }
}