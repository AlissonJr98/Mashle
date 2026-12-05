package com.mashle.app.domain.repository

import com.mashle.app.domain.model.ProgressPhoto
import kotlinx.coroutines.flow.Flow

/**
 * Repositório 100% local e privado para fotos de progresso corporal.
 */
interface ProgressPhotoRepository {
    fun observePhotos(): Flow<List<ProgressPhoto>>
    suspend fun savePhotoBytes(
        imageBytes: ByteArray,
        label: String,
        weightKgSnapshot: Double?
    ): ProgressPhoto?
    suspend fun readPhotoBytes(photoId: String): ByteArray?
    suspend fun deletePhoto(photoId: String)
    suspend fun deleteAll()
}
