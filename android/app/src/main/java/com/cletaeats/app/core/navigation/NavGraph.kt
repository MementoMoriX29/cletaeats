package com.cletaeats.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.AuthEventBus
import com.cletaeats.app.presentation.address.AddressEditorScreen
import com.cletaeats.app.presentation.auth.LoginScreen
import com.cletaeats.app.presentation.auth.RegisterScreen
import com.cletaeats.app.presentation.checkout.CheckoutScreen
import com.cletaeats.app.presentation.components.MainTab
import com.cletaeats.app.presentation.home.HomeScreen
import com.cletaeats.app.presentation.orders.OrderDetailScreen
import com.cletaeats.app.presentation.orders.OrdersScreen
import com.cletaeats.app.presentation.profile.ProfileScreen
import com.cletaeats.app.presentation.restaurant.RestaurantScreen
import com.cletaeats.app.presentation.splash.SplashScreen
import kotlinx.coroutines.launch

/**
 * Toda la navegación de la app. Las pestañas (Inicio, Pedidos, Cuenta) van abajo, como en las apps
 * de delivery. Si el servidor responde 401 (sesión vencida o cerrada desde otro lado), vuelve a ingresar.
 */
@Composable
fun CletaEatsNavGraph() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val app = LocalContext.current.applicationContext as CletaEatsApp

    val toLogin: () -> Unit = { navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } } }

    LaunchedEffect(Unit) {
        AuthEventBus.events.collect { event ->
            when (event) {
                is AuthEventBus.AuthEvent.SessionExpired -> {
                    app.clearAccountData()
                    toLogin()
                }
            }
        }
    }

    // Sesión nueva: el carrito y la dirección de la cuenta anterior no se heredan
    val enterApp: () -> Unit = {
        scope.launch {
            app.clearAccountData()
            navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } }
        }
    }
    val goTab: (MainTab) -> Unit = { tab -> navController.goToTab(tab) }
    val openRestaurant: (Int) -> Unit = { id -> navController.navigate(Screen.Restaurant.createRoute(id)) }

    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onLoggedIn = { navController.navigate(Screen.Home.route) { popUpTo(0) { inclusive = true } } },
                onLoggedOut = toLogin
            )
        }

        // ── Cuenta ────────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(onLoggedIn = enterApp, onRegister = { navController.navigate(Screen.Register.route) })
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered = enterApp,
                onLogin = { if (!navController.popBackStack()) toLogin() }
            )
        }

        // ── Pestañas ──────────────────────────────────────────────────────────
        composable(Screen.Home.route) {
            HomeScreen(
                onRestaurantClick = openRestaurant,
                onCheckout = { navController.navigate(Screen.Checkout.route) },
                onAddAddress = { navController.navigate(Screen.AddressForm.create(select = true)) },
                onTab = goTab
            )
        }
        composable(Screen.Orders.route) {
            OrdersScreen(onOrderClick = { id -> navController.navigate(Screen.OrderDetail.createRoute(id)) }, onTab = goTab)
        }
        composable(Screen.Account.route) {
            ProfileScreen(
                onTab = goTab,
                onAddAddress = { navController.navigate(Screen.AddressForm.create(select = false)) },
                onEditAddress = { id -> navController.navigate(Screen.AddressForm.edit(id)) },
                onLogout = {
                    scope.launch {
                        app.clearAccountData()
                        app.sessionManager.clearSession()
                        toLogin()
                    }
                }
            )
        }

        // ── Pedir ─────────────────────────────────────────────────────────────
        composable(Screen.Restaurant.route, arguments = listOf(navArgument("restaurantId") { type = NavType.IntType })) {
            RestaurantScreen(
                onBack = { navController.popBackStack() },
                onCheckout = { navController.navigate(Screen.Checkout.route) }
            )
        }
        composable(Screen.Checkout.route) {
            CheckoutScreen(
                onBack = { navController.popBackStack() },
                onOpenRestaurant = { id ->
                    // Si se llegó desde el menú, se vuelve a él; si no, se abre
                    if (!navController.popBackStack(Screen.Restaurant.createRoute(id), inclusive = false)) openRestaurant(id)
                },
                onAddAddress = { navController.navigate(Screen.AddressForm.create(select = true)) },
                onOrderPlaced = { orderId ->
                    navController.navigate(Screen.OrderDetail.createRoute(orderId)) { popUpTo(Screen.Home.route) }
                },
                onBrowse = { goTab(MainTab.HOME) }
            )
        }
        composable(
            Screen.AddressForm.route,
            arguments = listOf(
                navArgument("addressId") { type = NavType.IntType; defaultValue = -1 },
                navArgument("select") { type = NavType.BoolType; defaultValue = false }
            )
        ) {
            AddressEditorScreen(onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() })
        }
        composable(Screen.OrderDetail.route, arguments = listOf(navArgument("orderId") { type = NavType.IntType })) {
            OrderDetailScreen(
                onBack = { if (!navController.popBackStack()) goTab(MainTab.HOME) },
                onOrders = { goTab(MainTab.ORDERS) },
                onOpenRestaurant = openRestaurant
            )
        }
    }
}

// Cambiar de pestaña sin apilar pantallas: siempre queda Inicio como base
private fun NavHostController.goToTab(tab: MainTab) {
    val route = when (tab) {
        MainTab.HOME -> Screen.Home.route
        MainTab.ORDERS -> Screen.Orders.route
        MainTab.ACCOUNT -> Screen.Account.route
    }
    navigate(route) {
        popUpTo(Screen.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
