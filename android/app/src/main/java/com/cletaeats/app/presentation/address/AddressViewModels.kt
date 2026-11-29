package com.cletaeats.app.presentation.address

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.location.GeoPoint
import com.cletaeats.app.core.location.ReverseGeocoder
import com.cletaeats.app.core.location.currentLocation
import com.cletaeats.app.core.location.isLocationEnabled
import com.cletaeats.app.core.location.isInCostaRica
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.data.remote.dto.AddressRequest
import com.cletaeats.app.presentation.components.Toasts
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nombres sugeridos para una dirección (los mismos de la web). */
val ADDRESS_LABELS = listOf("Casa", "Trabajo", "Universidad")

data class AddressDraft(
    val point: GeoPoint? = null,
    val line: String = "",
    val details: String = "",
    val label: String = "Casa"
)

/**
 * Dirección nueva o editada, como en la web: primero el punto en el mapa (tocándolo o con
 * "Mi ubicación") y la dirección se completa sola a partir de ese punto. Las señas son para el repartidor.
 *
 * Argumentos de la ruta: addressId (-1 = nueva) y select (la dirección nueva queda elegida para entregar,
 * cuando se agrega desde el inicio o desde el pago).
 */
class AddressEditorViewModel(application: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp
    private val addressId: Int? = savedStateHandle.get<Int>("addressId")?.takeIf { it > 0 }
    private val selectWhenSaved: Boolean = savedStateHandle.get<Boolean>("select") ?: false

    val isEditing = addressId != null

    private val _draft = MutableStateFlow(AddressDraft())
    val draft: StateFlow<AddressDraft> = _draft.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    private val _looking = MutableStateFlow(false)
    val looking: StateFlow<Boolean> = _looking.asStateFlow()

    private val _locating = MutableStateFlow(false)
    val locating: StateFlow<Boolean> = _locating.asStateFlow()

    // Punto al que el mapa se mueve (después de "Mi ubicación")
    private val _focus = MutableStateFlow<GeoPoint?>(null)
    val focus: StateFlow<GeoPoint?> = _focus.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val savedChannel = Channel<Unit>(Channel.BUFFERED)
    val saved = savedChannel.receiveAsFlow()

    // Si la persona escribió la dirección a mano, mover el punto ya no se la cambia
    private var typedLine = false
    private var geocodeJob: Job? = null

    init {
        // Al editar, el formulario empieza con los datos guardados
        val existing = addressId?.let { id -> app.addressRepository.addresses.value?.firstOrNull { it.id == id } }
        if (existing != null) {
            _draft.value = AddressDraft(GeoPoint(existing.lat, existing.lng), existing.line, existing.details ?: "", existing.label)
            typedLine = true
        }
    }

    fun setPoint(point: GeoPoint) {
        _draft.update { it.copy(point = point) }
        _errors.update { it - "point" - "lat" - "lng" }
        if (typedLine) return
        geocodeJob?.cancel()
        geocodeJob = viewModelScope.launch {
            delay(600) // pausa para no consultar en cada toque (Nominatim permite una consulta por segundo)
            _looking.value = true
            val line = ReverseGeocoder.lookup(point)
            if (line != null && !typedLine) {
                _draft.update { it.copy(line = line) }
                _errors.update { it - "line" }
            }
            _looking.value = false
        }
    }

    fun useMyLocation() {
        if (!isLocationEnabled(app)) {
            Toasts.error("La ubicación del celular está apagada. Activala en los ajustes o marcá el punto en el mapa.", 6000)
            return
        }
        viewModelScope.launch {
            _locating.value = true
            val point = currentLocation(app)
            _locating.value = false
            when {
                point == null -> Toasts.error("No pudimos obtener tu ubicación. Revisá que aceptaste el permiso o marcá el punto en el mapa.", 6000)
                !point.isInCostaRica() -> Toasts.error("Tu ubicación parece estar fuera de Costa Rica. Marcá el punto en el mapa.", 6000)
                else -> {
                    _focus.value = point
                    setPoint(point)
                }
            }
        }
    }

    // Sin permiso de ubicación igual se puede marcar el punto a mano
    fun locationDenied() {
        Toasts.error("No diste permiso para usar tu ubicación. Marcá el punto en el mapa.", 6000)
    }

    fun setLine(value: String) {
        typedLine = true
        _draft.update { it.copy(line = value.take(200)) }
        _errors.update { it - "line" }
    }

    fun setDetails(value: String) {
        _draft.update { it.copy(details = value.take(150)) }
        _errors.update { it - "details" }
    }

    fun setLabel(value: String) {
        _draft.update { it.copy(label = value.take(30)) }
        _errors.update { it - "label" }
    }

    fun save() {
        val draft = _draft.value
        val point = draft.point
        val errors = buildMap {
            if (point == null) put("point", "Marcá en el mapa dónde hay que entregar")
            if (draft.line.trim().length < 5) put("line", "Escribí la dirección")
            if (draft.label.isBlank()) put("label", "Ponele un nombre")
        }
        _errors.value = errors
        _formError.value = null
        if (errors.isNotEmpty() || point == null || _saving.value) return
        viewModelScope.launch {
            _saving.value = true
            val request = AddressRequest(draft.label.trim(), draft.line.trim(), draft.details.trim().ifBlank { null }, point.lat, point.lng)
            val result = if (addressId != null) app.addressRepository.update(addressId, request) else app.addressRepository.create(request)
            when (result) {
                is ApiResult.Ok -> {
                    if (selectWhenSaved) {
                        // La dirección nueva queda elegida para entregar (como en la web)
                        app.addressRepository.select(result.data)
                    } else {
                        Toasts.success(if (addressId != null) "Dirección actualizada" else "Dirección guardada")
                    }
                    savedChannel.send(Unit)
                }
                is ApiResult.Failure -> {
                    _errors.value = result.fields
                    if (result.fields.isEmpty()) _formError.value = result.message
                }
            }
            _saving.value = false
        }
    }
}
