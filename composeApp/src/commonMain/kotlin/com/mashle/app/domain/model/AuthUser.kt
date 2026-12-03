package com.mashle.app.domain.model

/**
 * Representa o usuário autenticado no Firebase Authentication.
 */
data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val isEmailVerified: Boolean
)

/**
 * Resultado seguro de operações de autenticação (login, cadastro, redefinição de senha).
 */
sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult
    data object EmailSent : AuthResult
    data object AccountDeleted : AuthResult
    data class Error(val message: String) : AuthResult
}
