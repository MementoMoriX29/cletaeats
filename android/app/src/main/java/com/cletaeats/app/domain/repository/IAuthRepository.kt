package com.cletaeats.app.domain.repository

import com.cletaeats.app.domain.model.User

/** Resultado de ingresar o crear la cuenta: la persona, o el mensaje y los errores por campo. */
sealed class AuthResult {
    data class Ok(val user: User) : AuthResult()
    data class Failed(val message: String, val fields: Map<String, String> = emptyMap()) : AuthResult()
}

interface IAuthRepository {
    suspend fun login(email: String, password: String): AuthResult
    suspend fun register(name: String, email: String, phone: String, password: String): AuthResult
}
