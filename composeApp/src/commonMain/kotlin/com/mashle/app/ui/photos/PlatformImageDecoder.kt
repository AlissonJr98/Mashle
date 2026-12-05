package com.mashle.app.ui.photos

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Decodificador multiplataforma de bytes de imagem para Compose ImageBitmap.
 */
expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?
