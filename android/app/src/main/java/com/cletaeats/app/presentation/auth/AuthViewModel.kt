package com.cletaeats.app.presentation.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cletaeats.app.CletaEatsApp
import com.cletaeats.app.domain.repository.AuthResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lo que muestra el formulario: si está enviando, el mensaje del servidor y los errores de cada campo.
 * Ingresar muestra siempre el mensaje; el registro lo muestra solo si no vino marcado un campo (como la web).
 */
data class AuthFormState(
    val loading: Boolean = false,
    val error: String? = null,
    val fields: Map<String, String> = emptyMap()
)

// Lo mismo que acepta el servidor en lo básico: algo@algo.algo, sin espacios
private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * Ingresar y crear la cuenta. Como en la web, la validación la hace el servidor: sus mensajes
 * (en español) se muestran debajo de cada campo o arriba del botón.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as CletaEatsApp).authRepository

    private val _state = MutableStateFlow(AuthFormState())
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    // Sesión iniciada: la pantalla entra a la app
    private val doneChannel = Channel<Unit>(Channel.BUFFERED)
    val done = doneChannel.receiveAsFlow()

    fun login(email: String, password: String) {
        // Lo obvio se revisa antes de ir al servidor, y el aviso queda debajo del campo que hay que corregir
        val fields = buildMap {
            if (!EMAIL.matches(email.trim())) put("email", "Ingresá un correo válido")
            if (password.isEmpty()) put("password", "Escribí tu contraseña")
        }
        if (fields.isNotEmpty()) {
            _state.value = AuthFormState(fields = fields)
            return
        }
        submit("No pudimos iniciar tu sesión") { repository.login(email.trim(), password) }
    }

    fun register(name: String, email: String, phone: String, password: String) =
        submit("No pudimos crear tu cuenta") { repository.register(name, email, phone, password) }

    /** Al corregir un campo, su error se quita. */
    fun clearField(field: String) = _state.update { it.copy(fields = it.fields - field) }

    private fun submit(fallback: String, call: suspend () -> AuthResult) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = AuthFormState(loading = true)
            when (val result = call()) {
                is AuthResult.Ok -> doneChannel.send(Unit)
                is AuthResult.Failed -> _state.value = AuthFormState(error = result.message.ifBlank { fallback }, fields = result.fields)
            }
            if (_state.value.loading) _state.update { it.copy(loading = false) }
        }
    }
}
