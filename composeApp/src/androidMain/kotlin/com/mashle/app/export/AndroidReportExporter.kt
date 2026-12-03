package com.mashle.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.util.PdfReportData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Exportador Android 100% local e gratuito:
 * - Gera CSV (UTF-8 com BOM) e PDF A4 estilizado com a identidade Mashle usando PdfDocument nativo.
 * - Abre a folha de compartilhamento nativa do Android (WhatsApp, Drive, Gmail, Arquivos, etc.).
 */
class AndroidReportExporter(
    private val context: Context
) : ReportExporter {

    override suspend fun exportCsv(csvContent: String, fileName: String): ExportResult =
        withContext(Dispatchers.IO) {
            try {
                val file = createExportFile(fileName)
                file.writeText(csvContent, Charsets.UTF_8)
                shareFile(file, "text/csv", "Compartilhar relatório CSV do Mashle")
                ExportResult.Success("Relatório CSV pronto para compartilhar!")
            } catch (_: Exception) {
                ExportResult.Error("Não foi possível exportar o arquivo CSV agora.")
            }
        }

    override suspend fun exportPdf(reportData: PdfReportData, fileName: String): ExportResult =
        withContext(Dispatchers.IO) {
            val document = PdfDocument()
            try {
                renderPdfDocument(document, reportData)
                val file = createExportFile(fileName)
                FileOutputStream(file).use { out ->
                    document.writeTo(out)
                }
                shareFile(file, "application/pdf", "Compartilhar relatório PDF do Mashle")
                ExportResult.Success("Relatório PDF pronto para compartilhar!")
            } catch (_: Exception) {
                ExportResult.Error("Não foi possível gerar o relatório PDF agora.")
            } finally {
                document.close()
            }
        }

    private fun createExportFile(fileName: String): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Remove arquivos antigos do cache de exportação para manter o aparelho limpo
        exportsDir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                old.delete()
            }
        }
        return File(exportsDir, fileName)
    }

    private fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val authority = "${context.packageName}.share.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Relatório Mashle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderPdfDocument(document: PdfDocument, data: PdfReportData) {
        val pageWidth = 595 // A4 em pontos (72 dpi)
        val pageHeight = 842
        val margin = 36f
        val maxY = pageHeight - 48f

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#293237") }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7CE7AA") }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2F6F5") }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D3DFDC")
            strokeWidth = 1f
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C4FADF")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0C7A59")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141D20")
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5B5F")
            textSize = 9.5f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > maxY) {
                canvas.drawText("Mashle • Página $pageNumber", margin, pageHeight - 20f, mutedPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 12f
            }
        }

        // Cabeçalho escuro da marca Mashle
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerBgPaint)
        canvas.drawRect(0f, 84f, pageWidth.toFloat(), 88f, accentPaint)
        canvas.drawText(data.title, margin, 42f, titlePaint)
        canvas.drawText("${data.userName}  •  ${data.generatedAtLabel}", margin, 64f, subtitlePaint)
        y = 112f

        // Bloco 1: Perfil e Resumo
        val summaryCardHeight = 26f + (data.profileSummaryLines.size * 17f) + 10f
        canvas.drawRoundRect(
            RectF(margin, y, pageWidth - margin, y + summaryCardHeight),
            12f,
            12f,
            cardBgPaint
        )
        var cardY = y + 22f
        canvas.drawText("Resumo do Perfil", margin + 14f, cardY, sectionPaint)
        cardY += 18f
        data.profileSummaryLines.forEach { line ->
            canvas.drawText(line, margin + 14f, cardY, bodyPaint)
            cardY += 16f
        }
        y += summaryCardHeight + 16f

        // Bloco 2: Indicadores de Saúde (IMC, US Navy % Gordura, RCA, Resumo 30d)
        if (data.healthHighlightsLines.isNotEmpty()) {
            val healthCardHeight = 26f + (data.healthHighlightsLines.size * 17f) + 10f
            ensureSpace(healthCardHeight + 16f)
            canvas.drawRoundRect(
                RectF(margin, y, pageWidth - margin, y + healthCardHeight),
                12f,
                12f,
                cardBgPaint
            )
            var hY = y + 22f
            canvas.drawText("Indicadores de Saúde", margin + 14f, hY, sectionPaint)
            hY += 18f
            data.healthHighlightsLines.forEach { line ->
                canvas.drawText("• $line", margin + 14f, hY, bodyPaint)
                hY += 16f
            }
            y += healthCardHeight + 20f
        }

        // Bloco 3: Histórico de Peso
        if (data.weightRows.isNotEmpty()) {
            ensureSpace(36f)
            canvas.drawText(data.weightHeader, margin, y, sectionPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 16f

            data.weightRows.forEach { row ->
                ensureSpace(16f)
                canvas.drawText(row, margin, y, bodyPaint)
                y += 15f
            }
            y += 14f
        }

        // Bloco 4: Histórico de Medidas
        if (data.measurementRows.isNotEmpty()) {
            ensureSpace(36f)
            canvas.drawText(data.measurementHeader, margin, y, sectionPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 16f

            data.measurementRows.forEach { row ->
                ensureSpace(16f)
                canvas.drawText(row.take(96), margin, y, bodyPaint)
                y += 15f
            }
        }

        // Rodapé da última página
        canvas.drawText(
            "Mashle • Relatório informativo (estimativas como US Navy não substituem avaliação clínica). Página $pageNumber",
            margin,
            pageHeight - 20f,
            mutedPaint
        )
        document.finishPage(page)
    }
}
