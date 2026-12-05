package com.mashle.app.android.export

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.mashle.app.domain.export.CsvFilePickerController

/**
 * Seletor Android nativo via Storage Access Framework (OpenDocument):
 * - Zero permissões invasivas de armazenamento necessárias.
 * - Protegido por limite de tamanho (5 MB) contra travamentos de memória.
 */
class AndroidCsvFilePickerController(
    private val activity: AppCompatActivity
) : CsvFilePickerController {

    private var onLoadedCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null

    private val launcher: ActivityResultLauncher<Array<String>> =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val onLoaded = onLoadedCallback
            val onError = onErrorCallback
            onLoadedCallback = null
            onErrorCallback = null

            if (uri == null) return@registerForActivityResult
            try {
                val bytes = activity.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes()
                } ?: run {
                    onError?.invoke("Não foi possível abrir o arquivo selecionado.")
                    return@registerForActivityResult
                }

                if (bytes.size > MAX_CSV_BYTES) {
                    onError?.invoke("O arquivo CSV selecionado é grande demais (máximo 5 MB).")
                    return@registerForActivityResult
                }

                onLoaded?.invoke(bytes.toString(Charsets.UTF_8))
            } catch (_: Exception) {
                onError?.invoke("Erro ao ler o arquivo CSV selecionado.")
            }
        }

    override fun pickCsvFile(
        onContentLoaded: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        onLoadedCallback = onContentLoaded
        onErrorCallback = onError
        launcher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "*/*"))
    }

    private companion object {
        const val MAX_CSV_BYTES = 5 * 1024 * 1024
    }
}
