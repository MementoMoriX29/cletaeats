package com.cletaeats.app

import android.app.Application
import com.cletaeats.app.core.network.RetrofitClient
import com.cletaeats.app.core.session.DeliveryPlaceStore
import com.cletaeats.app.core.session.SessionManager
import com.cletaeats.app.core.utils.ConnectivityObserver
import com.cletaeats.app.core.utils.DeviceNetwork
import com.cletaeats.app.data.local.db.CletaEatsDatabase
import com.cletaeats.app.data.repository.AddressRepository
import com.cletaeats.app.data.repository.AuthRepository
import com.cletaeats.app.data.repository.CartRepository
import com.cletaeats.app.data.repository.CatalogRepository
import com.cletaeats.app.data.repository.CourierRepository
import com.cletaeats.app.data.repository.OrderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Contenedor de dependencias de la app (inyección manual): una sola instancia de la base local,
 * la sesión, Retrofit y los repositorios. Los ViewModels los toman de aquí.
 * Todo es lazy para no hacer trabajo al abrir la app que todavía no se necesita.
 */
class CletaEatsApp : Application() {

    val database by lazy { CletaEatsDatabase.getDatabase(this) }
    val sessionManager by lazy { SessionManager.getInstance(this) }
    val deliveryPlaceStore by lazy { DeliveryPlaceStore.getInstance(this) }
    val connectivityObserver by lazy { ConnectivityObserver(this) }

    /** Para trabajo que no debe cortarse al salir de una pantalla (por ejemplo, "Deshacer" en un aviso). */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val retrofitClient by lazy { RetrofitClient.getInstance(sessionManager) }
    val authRepository by lazy { AuthRepository(retrofitClient.authApiService, sessionManager) }
    val catalogRepository by lazy { CatalogRepository(retrofitClient.catalogApiService) }
    val orderRepository by lazy { OrderRepository(retrofitClient.orderApiService) }
    val addressRepository by lazy { AddressRepository(retrofitClient.addressApiService, deliveryPlaceStore) }
    val cartRepository by lazy { CartRepository(database.cartDao()) }
    val courierRepository by lazy { CourierRepository(retrofitClient.courierApiService) }

    override fun onCreate() {
        super.onCreate()
        DeviceNetwork.init(this)
        // Mapa (osmdroid + OpenStreetMap). La política de uso de las teselas pide identificar la app,
        // y el caché va en la carpeta privada de la app (no necesita permisos de almacenamiento).
        Configuration.getInstance().apply {
            load(this@CletaEatsApp, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }
    }

    /** Al cerrar sesión o al entrar con otra cuenta: carrito y dirección eran de la cuenta anterior. */
    suspend fun clearAccountData() {
        cartRepository.clear()
        deliveryPlaceStore.clear()
        addressRepository.forget()
    }
}
