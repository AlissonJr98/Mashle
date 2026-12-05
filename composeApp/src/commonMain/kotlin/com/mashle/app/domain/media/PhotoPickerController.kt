package com.mashle.app.domain.media

/**
 * Seletor multiplataforma de imagem (PickVisualMedia no Android — zero permissão de armazenamento).
 */
interface PhotoPickerController {
    fun pickPhoto(
        onImageBytes: (ByteArray) -> Unit,
        onError: (String) -> Unit
    )
}

object UnavailablePhotoPickerController : PhotoPickerController {
    override fun pickPhoto(
        onImageBytes: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        onError("Seleção de foto indisponível nesta plataforma.")
    }
}
