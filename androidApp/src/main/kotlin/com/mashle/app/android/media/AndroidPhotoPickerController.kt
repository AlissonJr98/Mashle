package com.mashle.app.android.media

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.mashle.app.domain.media.PhotoPickerController

/**
 * Seletor moderno de fotos do Android (Photo Picker / PickVisualMedia):
 * - Não exige permissão READ_EXTERNAL_STORAGE nem READ_MEDIA_IMAGES.
 * - Limite de 20 MB de entrada antes da compressão local.
 */
class AndroidPhotoPickerController(
    private val activity: AppCompatActivity
) : PhotoPickerController {

    private var onImageCallback: ((ByteArray) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    private val launcher: ActivityResultLauncher<PickVisualMediaRequest> =
        activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val onImage = onImageCallback
            val onError = onErrorCallback
            onImageCallback = null
            onErrorCallback = null

            if (uri == null) return@registerForActivityResult
            try {
                val bytes = activity.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes()
                } ?: run {
                    onError?.invoke("Não foi possível abrir a imagem selecionada.")
                    return@registerForActivityResult
                }

                if (bytes.size > MAX_IMAGE_BYTES) {
                    onError?.invoke("A foto escolhida é muito grande (máximo 20 MB).")
                    return@registerForActivityResult
                }

                onImage?.invoke(bytes)
            } catch (_: Exception) {
                onError?.invoke("Erro ao carregar a foto selecionada.")
            }
        }

    override fun pickPhoto(
        onImageBytes: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        onImageCallback = onImageBytes
        onErrorCallback = onError
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private companion object {
        const val MAX_IMAGE_BYTES = 20 * 1024 * 1024
    }
}
