package com.cletaeats.app.presentation.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.utils.UiState
import com.cletaeats.app.data.remote.dto.AddressDto
import com.cletaeats.app.data.remote.dto.UserDto
import com.cletaeats.app.presentation.components.Toasts
import com.cletaeats.app.presentation.components.formatPhone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un formulario de la cuenta: si está enviando, los errores de cada campo y el mensaje general. */
data class FormState(val saving: Boolean = false, val fields: Map<String, String> = emptyMap(), val error: String? = null)

/**
 * Mi cuenta, igual que la web: datos personales, direcciones guardadas y contraseña.
 * El perfil (GET/PUT /me) es siempre el de la cuenta con sesión: el servidor lo toma del token.
 */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CletaEatsApp

    private val _profile = MutableStateFlow<UiState<UserDto>>(UiState.Loading)
    val profile: StateFlow<UiState<UserDto>> = _profile.asStateFlow()

    val addresses: StateFlow<List<AddressDto>?> = app.addressRepository.addresses

    // Datos personales
    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()
    private val _phone = MutableStateFlow("")
    val phone: StateFlow<String> = _phone.asStateFlow()
    private val _profileForm = MutableStateFlow(FormState())
    val profileForm: StateFlow<FormState> = _profileForm.asStateFlow()

    // Contraseña
    private val _currentPassword = MutableStateFlow("")
    val currentPassword: StateFlow<String> = _currentPassword.asStateFlow()
    private val _newPassword = MutableStateFlow("")
    val newPassword: StateFlow<String> = _newPassword.asStateFlow()
    private val _passwordForm = MutableStateFlow(FormState())
    val passwordForm: StateFlow<FormState> = _passwordForm.asStateFlow()

    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()

    init {
        load()
        viewModelScope.launch { app.addressRepository.refresh() }
    }

    fun load() {
        viewModelScope.launch {
            _profile.value = UiState.Loading
            when (val result = app.authRepository.profile()) {
                is ApiResult.Ok -> {
                    _profile.value = UiState.Success(result.data)
                    _name.value = result.data.name
                    _phone.value = result.data.phone ?: ""
                }
                is ApiResult.Failure -> _profile.value = UiState.Error(result.message)
            }
        }
    }

    fun setName(value: String) {
        _name.value = value.take(120)
        _profileForm.update { it.copy(fields = it.fields - "name") }
    }

    fun setPhone(value: String) {
        _phone.value = formatPhone(value)
        _profileForm.update { it.copy(fields = it.fields - "phone") }
    }

    fun saveProfile() {
        if (_profileForm.value.saving) return
        viewModelScope.launch {
            _profileForm.value = FormState(saving = true)
            when (val result = app.authRepository.updateProfile(_name.value, _phone.value)) {
                is ApiResult.Ok -> {
                    _profile.value = UiState.Success(result.data)
                    _phone.value = result.data.phone ?: ""
                    _profileForm.value = FormState()
                    Toasts.success("Datos guardados")
                }
                is ApiResult.Failure -> _profileForm.value = FormState(fields = result.fields, error = result.message)
            }
        }
    }

    fun setCurrentPassword(value: String) {
        _currentPassword.value = value
        _passwordForm.update { it.copy(fields = it.fields - "current_password") }
    }

    fun setNewPassword(value: String) {
        _newPassword.value = value
        _passwordForm.update { it.copy(fields = it.fields - "new_password") }
    }

    fun changePassword() {
        if (_passwordForm.value.saving) return
        viewModelScope.launch {
            _passwordForm.value = FormState(saving = true)
            when (val result = app.authRepository.changePassword(_currentPassword.value, _newPassword.value)) {
                is ApiResult.Ok -> {
                    _currentPassword.value = ""
                    _newPassword.value = ""
                    _passwordForm.value = FormState()
                    Toasts.success("Contraseña actualizada. Cerramos tu sesión en los demás dispositivos.")
                }
                is ApiResult.Failure -> _passwordForm.value = FormState(fields = result.fields, error = result.message)
            }
        }
    }

    // Se borra al instante, pero durante unos segundos se puede deshacer (como en Gmail)
    fun deleteAddress(address: AddressDto) {
        if (_deleting.value) return
        viewModelScope.launch {
            _deleting.value = true
            val repository = app.addressRepository
            val index = repository.addresses.value?.indexOfFirst { it.id == address.id } ?: 0
            val wasSelected = repository.isSelected(address.id)
            when (val result = repository.delete(address.id)) {
                is ApiResult.Ok -> Toasts.withAction("Borraste «${address.label}»", "Deshacer") {
                    // El aviso vive más que esta pantalla: se recupera aunque ya se haya salido de Mi cuenta
                    app.applicationScope.launch {
                        when (val restored = repository.restore(address, index, wasSelected)) {
                            is ApiResult.Ok -> Toasts.success("Dirección recuperada")
                            is ApiResult.Failure -> Toasts.error(restored.message)
                        }
                    }
                }
                is ApiResult.Failure -> Toasts.error(result.message)
            }
            _deleting.value = false
        }
    }
}
