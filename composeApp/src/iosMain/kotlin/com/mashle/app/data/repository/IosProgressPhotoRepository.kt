package com.mashle.app.data.repository

import com.mashle.app.domain.model.ProgressPhoto
import com.mashle.app.domain.repository.ProgressPhotoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class IosProgressPhotoRepository : ProgressPhotoRepository {
    private val photos = MutableStateFlow<List<ProgressPhoto>>(emptyList())
    override fun observePhotos(): Flow<List<ProgressPhoto>> = photos
    override suspend fun savePhotoBytes(imageBytes: ByteArray, label: String, weightKgSnapshot: Double?): ProgressPhoto? = null
    override suspend fun readPhotoBytes(photoId: String): ByteArray? = null
    override suspend fun deletePhoto(photoId: String) = Unit
    override suspend fun deleteAll() { photos.value = emptyList() }
}
