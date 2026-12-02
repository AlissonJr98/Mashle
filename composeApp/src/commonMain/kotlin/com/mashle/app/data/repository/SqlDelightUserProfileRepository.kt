package com.mashle.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mashle.app.data.local.MashleDatabase
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementação do repositório de perfil utilizando SQLDelight.
 */
class SqlDelightUserProfileRepository(
    private val database: MashleDatabase
) : UserProfileRepository {

    private val queries = database.mashleDatabaseQueries

    override fun observeProfile(): Flow<UserProfile?> =
        queries.selectProfile()
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { row ->
                row?.let {
                    UserProfile(
                        name = it.name,
                        birthDateIso = it.birth_date,
                        sex = parseSex(it.sex),
                        heightCm = it.height_cm,
                        targetWeightKg = it.target_weight_kg
                    )
                }
            }

    override suspend fun getProfile(): UserProfile? = withContext(Dispatchers.IO) {
        queries.selectProfile().executeAsOneOrNull()?.let {
            UserProfile(
                name = it.name,
                birthDateIso = it.birth_date,
                sex = parseSex(it.sex),
                heightCm = it.height_cm,
                targetWeightKg = it.target_weight_kg
            )
        }
    }

    override suspend fun saveProfile(profile: UserProfile) {
        withContext(Dispatchers.IO) {
            queries.upsertProfile(
                name = profile.name.trim(),
                birthDate = profile.birthDateIso,
                sex = profile.sex.name,
                heightCm = profile.heightCm,
                targetWeightKg = profile.targetWeightKg
            )
        }
    }

    override suspend fun deleteProfile() {
        withContext(Dispatchers.IO) {
            queries.deleteProfile()
        }
    }

    private fun parseSex(raw: String): Sex =
        Sex.entries.firstOrNull { it.name == raw } ?: Sex.OTHER
}
