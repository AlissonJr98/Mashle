package com.mashle.app.domain.export

/**
 * Controlador multiplataforma para escolher e ler um arquivo CSV local (sem precisar de permissão de armazenamento).
 */
interface CsvFilePickerController {
    fun pickCsvFile(
        onContentLoaded: (String) -> Unit,
        onError: (String) -> Unit
    )
}

object UnavailableCsvFilePickerController : CsvFilePickerController {
    override fun pickCsvFile(
        onContentLoaded: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        onError("Importação de CSV indisponível nesta plataforma.")
    }
}
