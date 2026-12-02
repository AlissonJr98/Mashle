package com.mashle.app.domain.repository

import com.mashle.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acesso ao perfil do usuário.
 * A camada de UI conversa apenas com esta interface, sem depender diretamente do SQLDelight.
 */
interface UserProfileRepository {
    fun observeProfile(): Flow<UserProfile?>
    suspend fun getProfile(): UserProfile?
    suspend fun saveProfile(profile: UserProfile)
    suspend fun deleteProfile()
}
