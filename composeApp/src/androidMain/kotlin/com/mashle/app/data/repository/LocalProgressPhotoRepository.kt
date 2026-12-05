package com.mashle.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.mashle.app.domain.model.ProgressPhoto
import com.mashle.app.domain.repository.ProgressPhotoRepository
import com.mashle.app.domain.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * Armazenamento Android 100% privado em `context.filesDir/progress_photos/`:
 * - Invisível na galeria pública do celular.
 * - Nunca sincronizado com a nuvem (custo zero e privacidade máxima).
 * - Redimensiona com segurança (máx. 1440 px) para economizar espaço e evitar OOM.
 */
class LocalProgressPhotoRepository(
    private val context: Context
) : ProgressPhotoRepository {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val photosDir: File
        get() = File(context.filesDir, DIR_NAME).apply { mkdirs() }
    private val indexFile: File
        get() = File(photosDir, INDEX_FILE)

    private val _photos = MutableStateFlow(loadIndexSync())

    override fun observePhotos(): Flow<List<ProgressPhoto>> = _photos.asStateFlow()

    override suspend fun savePhotoBytes(
        imageBytes: ByteArray,
        label: String,
        weightKgSnapshot: Double?
    ): ProgressPhoto? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmap(imageBytes, MAX_DIMENSION_PX) ?: return@withContext null
            val id = UUID.randomUUID().toString().replace("-", "").take(16)
            val fileName = "photo_$id.jpg"
            val targetFile = File(photosDir, fileName)

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()

            val entry = ProgressPhoto(
                id = id,
                fileName = fileName,
                takenAtEpochMillis = DateTimeUtils.nowEpochMillis(),
                label = label.trim().take(32),
                weightKgSnapshot = weightKgSnapshot
            )
            val updated = (listOf(entry) + _photos.value)
                .sortedByDescending { it.takenAtEpochMillis }
            saveIndexSync(updated)
            _photos.value = updated
            entry
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun readPhotoBytes(photoId: String): ByteArray? = withContext(Dispatchers.IO) {
        val meta = _photos.value.firstOrNull { it.id == photoId } ?: return@withContext null
        val file = File(photosDir, meta.fileName)
        if (!file.exists()) return@withContext null
        runCatching { file.readBytes() }.getOrNull()
    }

    override suspend fun deletePhoto(photoId: String) {
        withContext(Dispatchers.IO) {
            val current = _photos.value
            val target = current.firstOrNull { it.id == photoId } ?: return@withContext
            runCatching { File(photosDir, target.fileName).delete() }
            val updated = current.filterNot { it.id == photoId }
            saveIndexSync(updated)
            _photos.value = updated
        }
    }

    override suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            runCatching {
                photosDir.listFiles()?.forEach { it.delete() }
            }
            _photos.value = emptyList()
        }
    }

    private fun loadIndexSync(): List<ProgressPhoto> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val raw = indexFile.readText(Charsets.UTF_8)
            json.decodeFromString<List<ProgressPhoto>>(raw)
                .filter { File(photosDir, it.fileName).exists() }
                .sortedByDescending { it.takenAtEpochMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveIndexSync(items: List<ProgressPhoto>) {
        runCatching {
            indexFile.writeText(json.encodeToString(items), Charsets.UTF_8)
        }
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        val largest = max(decoded.width, decoded.height)
        if (largest <= maxDim) return decoded

        val scale = maxDim.toFloat() / largest.toFloat()
        val newW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val newH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, newW, newH, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }

    private companion object {
        const val DIR_NAME = "progress_photos"
        const val INDEX_FILE = "index.json"
        const val MAX_DIMENSION_PX = 1440
        const val JPEG_QUALITY = 88
    }
}
