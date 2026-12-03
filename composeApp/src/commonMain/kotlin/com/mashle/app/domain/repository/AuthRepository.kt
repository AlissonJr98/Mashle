package com.mashle.app.domain.repository

import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow

/**
 * Contrato multiplataforma de autenticação.
 * A camada de UI depende apenas desta interface (nunca diretamente do SDK do Firebase).
 */
interface AuthRepository {
    fun observeCurrentUser(): Flow<AuthUser?>
    fun getCurrentUser(): AuthUser?
    suspend fun signInWithEmail(email: String, password: String): AuthResult
    suspend fun signUpWithEmail(name: String, email: String, password: String): AuthResult
    suspend fun signInWithGoogleIdToken(idToken: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun signOut()

    /**
     * Exclui permanentemente a conta autenticada.
     * Executa [beforeAuthDelete] (limpeza dos dados em nuvem enquanto o token ainda é válido)
     * somente depois de verificar que o login é recente o suficiente para a operação.
     */
    suspend fun deleteAccount(beforeAuthDelete: suspend () -> Unit): AuthResult
}
