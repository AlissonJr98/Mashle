package com.mashle.app.data.repository

import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.model.AuthUser
import com.mashle.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Implementação base para iOS (será conectada ao Firebase iOS SDK quando compilado no Mac).
 */
class IosAuthRepository : AuthRepository {
    private val current = MutableStateFlow<AuthUser?>(null)

    override fun observeCurrentUser(): Flow<AuthUser?> = current
    override fun getCurrentUser(): AuthUser? = current.value

    override suspend fun signInWithEmail(email: String, password: String): AuthResult =
        AuthResult.Error("Autenticação iOS pendente de configuração no Xcode.")

    override suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult =
        AuthResult.Error("Autenticação iOS pendente de configuração no Xcode.")

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthResult =
        AuthResult.Error("Autenticação iOS pendente de configuração no Xcode.")

    override suspend fun sendPasswordReset(email: String): AuthResult =
        AuthResult.Error("Autenticação iOS pendente de configuração no Xcode.")

    override suspend fun signOut() {
        current.value = null
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend () -> Unit): AuthResult =
        AuthResult.Error("Exclusão de conta iOS pendente de configuração no Xcode.")
}
