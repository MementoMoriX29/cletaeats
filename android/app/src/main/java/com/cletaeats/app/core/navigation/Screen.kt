package com.cletaeats.app.core.navigation

/** Rutas de la app en un solo lugar (evita textos sueltos al navegar). */
sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")

    // Pestañas del cliente
    object Home : Screen("home")
    object Orders : Screen("orders")
    object Account : Screen("account")

    object Restaurant : Screen("restaurant/{restaurantId}") {
        fun createRoute(restaurantId: Int) = "restaurant/$restaurantId"
    }

    object Checkout : Screen("checkout")

    /** Dirección nueva (addressId = -1) o editada. Con select, la nueva queda elegida para entregar. */
    object AddressForm : Screen("address?addressId={addressId}&select={select}") {
        fun create(select: Boolean) = "address?addressId=-1&select=$select"
        fun edit(addressId: Int) = "address?addressId=$addressId&select=false"
    }

    object OrderDetail : Screen("order/{orderId}") {
        fun createRoute(orderId: Int) = "order/$orderId"
    }

    // Modo repartidor (la misma cuenta): pestañas Inicio, Ganancias y Cuenta, y la solicitud
    object CourierHome : Screen("courier")
    object CourierEarnings : Screen("courier/earnings")
    object CourierAccount : Screen("courier/account")
    object CourierApply : Screen("courier/apply")
}
