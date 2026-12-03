package com.mashle.app.export

import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.util.PdfReportData

class IosReportExporter : ReportExporter {
    override suspend fun exportCsv(csvContent: String, fileName: String): ExportResult =
        ExportResult.Error("Exportação CSV iOS será conectada ao compilar no Xcode.")

    override suspend fun exportPdf(reportData: PdfReportData, fileName: String): ExportResult =
        ExportResult.Error("Exportação PDF iOS será conectada ao compilar no Xcode.")
}
