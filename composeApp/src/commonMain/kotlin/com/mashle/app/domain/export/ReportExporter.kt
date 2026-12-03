package com.mashle.app.domain.export

import com.mashle.app.domain.util.PdfReportData

sealed interface ExportResult {
    data class Success(val message: String) : ExportResult
    data class Error(val message: String) : ExportResult
}

/**
 * Contrato multiplataforma para exportar e compartilhar relatórios locais (CSV e PDF).
 */
interface ReportExporter {
    suspend fun exportCsv(csvContent: String, fileName: String): ExportResult
    suspend fun exportPdf(reportData: PdfReportData, fileName: String): ExportResult
}
