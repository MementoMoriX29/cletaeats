package com.cletaeats.app.data.repository

import com.cletaeats.app.core.network.ApiResult
import com.cletaeats.app.core.network.apiCall
import com.cletaeats.app.core.session.SessionManager
import com.cletaeats.app.data.remote.api.AuthApiService
import com.cletaeats.app.data.remote.dto.ChangePasswordRequest
import com.cletaeats.app.data.remote.dto.LoginRequest
import com.cletaeats.app.data.remote.dto.RegisterRequest
import com.cletaeats.app.data.remote.dto.SessionResponse
import com.cletaeats.app.data.remote.dto.UpdateProfileRequest
import com.cletaeats.app.data.remote.dto.UserDto
import com.cletaeats.app.domain.model.User
import com.cletaeats.app.domain.repository.AuthResult
import com.cletaeats.app.domain.repository.IAuthRepository

/**
 * Patrón Repository: cuentas y sesión. La sesión persiste con SessionManager (DataStore) y el JWT.
 *
 * Un solo login para todos: el backend responde { token, user } y el rol sale de la cuenta.
 * Una persona es cliente y, si soporte aprobó su solicitud, también repartidora con la misma cuenta.
 * Las cuentas de restaurante y de soporte trabajan desde la web.
 */
class AuthRepository(
    private val api: AuthApiService,
    private val sessionManager: SessionManager
) : IAuthRepository {

    override suspend fun login(email: String, password: String): AuthResult =
        startSession(apiCall { api.login(LoginRequest(email.trim(), password)) })

    override suspend fun register(name: String, email: String, phone: String, password: String): AuthResult =
        startSession(apiCall { api.register(RegisterRequest(name.trim(), email.trim(), phone, password)) })

    suspend fun profile(): ApiResult<UserDto> = apiCall { api.getProfile() }

    suspend fun updateProfile(name: String, phone: String): ApiResult<UserDto> =
        apiCall { api.updateProfile(UpdateProfileRequest(name.trim(), phone)) }

    /** Cambia la contraseña y guarda la sesión nueva (el servidor cierra las demás). */
    suspend fun changePassword(current: String, new: String): ApiResult<Unit> =
        when (val result = apiCall { api.changePassword(ChangePasswordRequest(current, new)) }) {
            is ApiResult.Ok -> {
                save(result.data)
                ApiResult.Ok(Unit)
            }
            is ApiResult.Failure -> result
        }

    private suspend fun startSession(result: ApiResult<SessionResponse>): AuthResult {
        val session = when (result) {
            is ApiResult.Ok -> result.data
            is ApiResult.Failure -> return AuthResult.Failed(result.message, result.fields)
        }
        if (session.user.role != "client") {
            return AuthResult.Failed("Las cuentas de restaurantes y de soporte se usan desde la web.")
        }
        if (session.user.status != "active") return AuthResult.Failed("Tu cuenta está suspendida. Contactá a soporte.")
        return AuthResult.Ok(save(session))
    }

    private suspend fun save(session: SessionResponse): User {
        val courierStatus = session.user.courier?.status
        val role = if (courierStatus == "active") ROLE_REPARTIDOR else ROLE_CLIENTE
        val user = User(
            id = session.user.id,
            nombre = session.user.name,
            email = session.user.email,
            role = role,
            telefono = session.user.phone,
            estado = if (courierStatus == null || courierStatus == "active") "active" else courierStatus
        )
        sessionManager.saveSession(token = session.token, userId = user.id, role = role, name = user.nombre, email = user.email)
        return user
    }

    companion object {
        const val ROLE_CLIENTE = "cliente"
        const val ROLE_REPARTIDOR = "repartidor"
    }
}
