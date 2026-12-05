package com.mashle.app.ui.photos

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.ProgressPhoto
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.ProgressPhotoRepository
import com.mashle.app.domain.repository.WeightRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProgressPhotosUiState(
    val photos: List<ProgressPhoto> = emptyList(),
    val bitmapsById: Map<String, ImageBitmap> = emptyMap(),
    val beforePhotoId: String? = null,
    val afterPhotoId: String? = null,
    val selectedLabel: String = "Frente",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val discreteModeEnabled: Boolean = false,
    val isSaving: Boolean = false,
    val pendingDeletePhoto: ProgressPhoto? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val beforePhoto: ProgressPhoto? get() = photos.firstOrNull { it.id == beforePhotoId }
    val afterPhoto: ProgressPhoto? get() = photos.firstOrNull { it.id == afterPhotoId }
}

private data class ProgressPhotosLocalState(
    val bitmapsById: Map<String, ImageBitmap> = emptyMap(),
    val beforePhotoId: String? = null,
    val afterPhotoId: String? = null,
    val selectedLabel: String = "Frente",
    val isSaving: Boolean = false,
    val pendingDeletePhoto: ProgressPhoto? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel da Galeria Privada de Fotos de Progresso e Comparador Antes × Depois.
 */
class ProgressPhotosViewModel(
    private val progressPhotoRepository: ProgressPhotoRepository,
    private val weightRepository: WeightRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val localState = MutableStateFlow(ProgressPhotosLocalState())

    val uiState: StateFlow<ProgressPhotosUiState> = combine(
        progressPhotoRepository.observePhotos(),
        preferencesRepository.observePreferences(),
        localState
    ) { photos, prefs, local ->
        // Garante seleção padrão (Antes = foto mais antiga, Depois = foto mais recente)
        val validIds = photos.map { it.id }.toSet()
        val resolvedBefore = local.beforePhotoId?.takeIf { it in validIds }
            ?: photos.lastOrNull()?.id
        val resolvedAfter = local.afterPhotoId?.takeIf { it in validIds && it != resolvedBefore }
            ?: photos.firstOrNull { it.id != resolvedBefore }?.id
            ?: photos.firstOrNull()?.id

        ProgressPhotosUiState(
            photos = photos,
            bitmapsById = local.bitmapsById,
            beforePhotoId = resolvedBefore,
            afterPhotoId = resolvedAfter,
            selectedLabel = local.selectedLabel,
            weightUnit = prefs.weightUnit,
            discreteModeEnabled = prefs.discreteModeEnabled,
            isSaving = local.isSaving,
            pendingDeletePhoto = local.pendingDeletePhoto,
            feedbackMessage = local.feedbackMessage,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressPhotosUiState()
    )

    init {
        viewModelScope.launch {
            progressPhotoRepository.observePhotos().collect { photos ->
                loadMissingBitmaps(photos)
            }
        }
    }

    private fun loadMissingBitmaps(photos: List<ProgressPhoto>) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentMap = localState.value.bitmapsById
            val validIds = photos.map { it.id }.toSet()
            val cleanedMap = currentMap.filterKeys { it in validIds }.toMutableMap()

            var changed = cleanedMap.size != currentMap.size
            for (photo in photos) {
                if (photo.id !in cleanedMap) {
                    val bytes = progressPhotoRepository.readPhotoBytes(photo.id) ?: continue
                    val decoded = decodeImageBitmap(bytes) ?: continue
                    cleanedMap[photo.id] = decoded
                    changed = true
                }
            }
            if (changed) {
                withContext(Dispatchers.Main) {
                    localState.update { it.copy(bitmapsById = cleanedMap) }
                }
            }
        }
    }

    fun onLabelSelected(label: String) {
        localState.update { it.copy(selectedLabel = label, feedbackMessage = null, errorMessage = null) }
    }

    fun onPhotoPicked(bytes: ByteArray) {
        if (localState.value.isSaving) return
        viewModelScope.launch {
            localState.update { it.copy(isSaving = true, feedbackMessage = null, errorMessage = null) }
            val latestWeight = weightRepository.observeAll().first().firstOrNull()?.weightKg
            val saved = progressPhotoRepository.savePhotoBytes(
                imageBytes = bytes,
                label = localState.value.selectedLabel,
                weightKgSnapshot = latestWeight
            )
            if (saved != null) {
                localState.update {
                    it.copy(
                        isSaving = false,
                        afterPhotoId = saved.id,
                        feedbackMessage = "Foto salva com segurança no armazenamento privado do Mashle!"
                    )
                }
            } else {
                localState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Não foi possível salvar a foto selecionada."
                    )
                }
            }
        }
    }

    fun onPickerError(message: String) {
        localState.update { it.copy(errorMessage = message, feedbackMessage = null) }
    }

    fun onSelectBefore(photoId: String) {
        localState.update { it.copy(beforePhotoId = photoId) }
    }

    fun onSelectAfter(photoId: String) {
        localState.update { it.copy(afterPhotoId = photoId) }
    }

    fun onRequestDelete(photo: ProgressPhoto) {
        localState.update { it.copy(pendingDeletePhoto = photo) }
    }

    fun onCancelDelete() {
        localState.update { it.copy(pendingDeletePhoto = null) }
    }

    fun onConfirmDelete() {
        val target = localState.value.pendingDeletePhoto ?: return
        localState.update { it.copy(pendingDeletePhoto = null) }
        viewModelScope.launch {
            progressPhotoRepository.deletePhoto(target.id)
            localState.update { it.copy(feedbackMessage = "Foto removida permanentemente do aparelho.") }
        }
    }

    companion object {
        val PHOTO_LABELS = listOf("Frente", "Perfil", "Costas", "Geral")
    }
}
