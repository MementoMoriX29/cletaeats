package com.cletaeats.app.presentation.courier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.location.GeoPoint
import com.cletaeats.app.core.location.hasLocationPermission
import com.cletaeats.app.core.location.locationUpdates
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.session.SessionManager
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.CourierDashboardDto
import com.cletaeats.app.data.remote.dto.CourierHistoryItemDto
import com.cletaeats.app.data.remote.dto.CourierOrderDto
import com.cletaeats.app.data.remote.dto.OfferDto
import com.cletaeats.app.presentation.components.Toasts
import com.cletaeats.app.presentation.components.money
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Ubicación del repartidor: sin permiso no le llegan pedidos cerca ni el cliente lo ve en el mapa. */
enum class GpsStatus { Idle, Locating, Watching, Denied }

private const val DASHBOARD_POLL_MS = 15_000L
private const val WAITING_READY_POLL_MS = 5_000L
private const val OFFERS_POLL_MS = 15_000L
private const val SEND_EVERY_MS = 4_000L

/**
 * Inicio del repartidor, igual que la web: conectarse, pedidos disponibles y la entrega en curso.
 * El estado de la solicitud sale siempre del servidor (soporte la puede aprobar con la pantalla abierta).
 */
class CourierHomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp
    private val repository = app.courierRepository

    private val _dashboard = MutableStateFlow<UiState<CourierDashboardDto>>(UiState.Loading)
    val dashboard: StateFlow<UiState<CourierDashboardDto>> = _dashboard.asStateFlow()

    private val _offers = MutableStateFlow<UiState<List<OfferDto>>>(UiState.Loading)
    val offers: StateFlow<UiState<List<OfferDto>>> = _offers.asStateFlow()

    private val _toggling = MutableStateFlow(false)
    val toggling: StateFlow<Boolean> = _toggling.asStateFlow()

    private val _claiming = MutableStateFlow<Int?>(null)
    val claiming: StateFlow<Int?> = _claiming.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _gps = MutableStateFlow(GpsStatus.Idle)
    val gps: StateFlow<GpsStatus> = _gps.asStateFlow()

    private val _position = MutableStateFlow<GeoPoint?>(null)
    val position: StateFlow<GeoPoint?> = _position.asStateFlow()

    private val _simulating = MutableStateFlow(false)
    val simulating: StateFlow<Boolean> = _simulating.asStateFlow()

    private var tracking: Job? = null
    private var simulation: Job? = null
    private var lastSent = 0L

    init {
        viewModelScope.launch { app.sessionManager.setMode(SessionManager.MODE_COURIER) }
        viewModelScope.launch {
            while (isActive) {
                loadDashboard()
                // Mientras espera que el restaurante lo marque listo, revisa más seguido
                delay(if (current()?.activeOrder?.status == "accepted") WAITING_READY_POLL_MS else DASHBOARD_POLL_MS)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                if (shouldShowOffers()) loadOffers()
                delay(OFFERS_POLL_MS)
            }
        }
    }

    private fun current(): CourierDashboardDto? = (_dashboard.value as? UiState.Success)?.data

    private fun isOnline(data: CourierDashboardDto?) = data != null && data.profile.availability != "offline"

    private fun shouldShowOffers(): Boolean {
        val data = current() ?: return false
        return data.profile.status == "active" && isOnline(data) && data.activeOrder == null
    }

    fun retry() {
        _dashboard.value = UiState.Loading
        viewModelScope.launch { loadDashboard() }
    }

    private suspend fun loadDashboard() {
        when (val result = repository.dashboard()) {
            is ApiResult.Ok -> {
                _dashboard.value = UiState.Success(result.data)
                syncTracking()
            }
            // Si ya había datos, se siguen mostrando hasta la próxima consulta
            is ApiResult.Failure -> if (current() == null) _dashboard.value = UiState.Error(result.message)
        }
    }

    private suspend fun loadOffers() {
        when (val result = repository.offers()) {
            is ApiResult.Ok -> _offers.value = UiState.Success(result.data.offers)
            is ApiResult.Failure -> if (_offers.value !is UiState.Success) _offers.value = UiState.Error(result.message)
        }
    }

    fun retryOffers() {
        _offers.value = UiState.Loading
        viewModelScope.launch { loadOffers() }
    }

    fun setOnline(online: Boolean) {
        if (_toggling.value) return
        viewModelScope.launch {
            _toggling.value = true
            when (val result = repository.setOnline(online)) {
                is ApiResult.Ok -> {
                    _dashboard.update { state ->
                        if (state is UiState.Success) UiState.Success(state.data.copy(profile = result.data)) else state
                    }
                    syncTracking()
                    if (online) loadOffers()
                }
                is ApiResult.Failure -> Toasts.error(result.message)
            }
            _toggling.value = false
        }
    }

    fun claim(offer: OfferDto) {
        if (_claiming.value != null) return
        viewModelScope.launch {
            _claiming.value = offer.id
            when (val result = repository.claim(offer.id)) {
                is ApiResult.Ok -> {
                    Toasts.success("Pedido aceptado. Andá a retirarlo.")
                    setActiveOrder(result.data)
                    loadDashboard()
                }
                is ApiResult.Failure -> {
                    Toasts.error(if (result.code == "ORDER_TAKEN") "Otro repartidor lo aceptó primero" else result.message)
                    loadOffers()
                }
            }
            _claiming.value = null
        }
    }

    fun pickup() {
        val order = current()?.activeOrder ?: return
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            when (val result = repository.pickup(order.id)) {
                is ApiResult.Ok -> setActiveOrder(result.data)
                is ApiResult.Failure -> Toasts.error(result.message)
            }
            _busy.value = false
        }
    }

    /** Marca la entrega; [onDone] cierra la confirmación cuando el servidor la aceptó. */
    fun deliver(onDone: () -> Unit) {
        val order = current()?.activeOrder ?: return
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            when (val result = repository.deliver(order.id)) {
                is ApiResult.Ok -> {
                    stopSimulation()
                    Toasts.success("Entrega lista. Ganaste ${money(order.earnings ?: 0)}.")
                    onDone()
                    setActiveOrder(null)
                    loadDashboard()
                    loadOffers()
                }
                is ApiResult.Failure -> Toasts.error(result.message)
            }
            _busy.value = false
        }
    }

    private fun setActiveOrder(order: CourierOrderDto?) {
        _dashboard.update { state ->
            if (state is UiState.Success) UiState.Success(state.data.copy(activeOrder = order)) else state
        }
    }

    // ── Ubicación ────────────────────────────────────────────────────────────

    /** La pantalla avisa cuando el permiso cambia (lo pide al conectarse). */
    fun onLocationPermission(granted: Boolean) {
        if (granted) syncTracking(force = true) else _gps.value = GpsStatus.Denied
    }

    fun recheckLocationPermission() {
        if (_gps.value == GpsStatus.Denied && hasLocationPermission(app)) syncTracking(force = true)
    }

    // Conectado y con perfil activo: se escucha el GPS y se manda al servidor cada pocos segundos
    private fun syncTracking(force: Boolean = false) {
        val data = current()
        val shouldTrack = data != null && data.profile.status == "active" && isOnline(data)
        if (!shouldTrack) {
            tracking?.cancel()
            tracking = null
            if (_gps.value != GpsStatus.Denied) _gps.value = GpsStatus.Idle
            return
        }
        if (tracking?.isActive == true && !force) return
        if (!hasLocationPermission(app)) {
            _gps.value = GpsStatus.Denied
            return
        }
        tracking?.cancel()
        _gps.value = GpsStatus.Locating
        tracking = viewModelScope.launch {
            locationUpdates(app).collect { point ->
                if (_simulating.value) return@collect
                _gps.value = GpsStatus.Watching
                _position.value = point
                send(point)
            }
        }
    }

    private suspend fun send(point: GeoPoint, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastSent < SEND_EVERY_MS) return
        lastSent = now
        repository.sendLocation(point.lat, point.lng)
    }

    /** Demo: en el emulador el GPS no se mueve, así que se simula el recorrido en línea recta (~40 s). */
    fun simulate(from: GeoPoint, to: GeoPoint) {
        stopSimulation()
        simulation = viewModelScope.launch {
            _simulating.value = true
            val steps = 14
            for (step in 0..steps) {
                val t = step.toDouble() / steps
                val point = GeoPoint(from.lat + (to.lat - from.lat) * t, from.lng + (to.lng - from.lng) * t)
                _position.value = point
                send(point, force = true)
                if (step < steps) delay(3_000)
            }
            _simulating.value = false
        }
    }

    fun stopSimulation() {
        simulation?.cancel()
        simulation = null
        _simulating.value = false
    }
}

/** Ganancias e historial de entregas. */
class CourierEarningsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as CletaEatsApp).courierRepository

    private val _dashboard = MutableStateFlow<UiState<CourierDashboardDto>>(UiState.Loading)
    val dashboard: StateFlow<UiState<CourierDashboardDto>> = _dashboard.asStateFlow()

    private val _history = MutableStateFlow<UiState<List<CourierHistoryItemDto>>>(UiState.Loading)
    val history: StateFlow<UiState<List<CourierHistoryItemDto>>> = _history.asStateFlow()

    // La pantalla llama refresh() cada vez que se muestra: al volver a la pestaña las cifras
    // ya incluyen las entregas recientes, sin poner el spinner si ya había datos.
    fun refresh() {
        if (_dashboard.value is UiState.Success && _history.value is UiState.Success) fetch(keepOnError = true) else load()
    }

    fun load() {
        _dashboard.value = UiState.Loading
        _history.value = UiState.Loading
        fetch()
    }

    // Si una actualización en segundo plano falla, se quedan las cifras que ya se veían
    private fun fetch(keepOnError: Boolean = false) {
        viewModelScope.launch {
            when (val result = repository.dashboard()) {
                is ApiResult.Ok -> _dashboard.value = UiState.Success(result.data)
                is ApiResult.Failure -> if (!keepOnError) _dashboard.value = UiState.Error(result.message)
            }
        }
        viewModelScope.launch {
            when (val result = repository.history()) {
                is ApiResult.Ok -> _history.value = UiState.Success(result.data)
                is ApiResult.Failure -> if (!keepOnError) _history.value = UiState.Error(result.message)
            }
        }
    }
}

/** Formulario de "Repartí con nosotros": cédula y vehículo (la cuenta ya existe). */
data class ApplyState(
    val nationalId: String = "",
    val vehicle: String = "bicicleta",
    val sending: Boolean = false,
    val fields: Map<String, String> = emptyMap(),
    val error: String? = null
)

class CourierApplyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp

    private val _state = MutableStateFlow(ApplyState())
    val state: StateFlow<ApplyState> = _state.asStateFlow()

    fun setNationalId(value: String) {
        // Solo números y guiones, como se escribe la cédula (1-2345-0678)
        _state.update { it.copy(nationalId = value.filter { c -> c.isDigit() || c == '-' }.take(14), fields = it.fields - "national_id") }
    }

    fun setVehicle(value: String) = _state.update { it.copy(vehicle = value) }

    fun send(onSent: () -> Unit) {
        val current = _state.value
        if (current.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true, fields = emptyMap(), error = null) }
            when (val result = app.courierRepository.apply(current.nationalId, current.vehicle)) {
                is ApiResult.Ok -> {
                    _state.update { it.copy(sending = false) }
                    Toasts.success(result.data.message, 5000)
                    app.sessionManager.setMode(SessionManager.MODE_COURIER)
                    onSent()
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(sending = false, fields = result.fields, error = if (result.fields.isEmpty()) result.message else null)
                }
            }
        }
    }
}
