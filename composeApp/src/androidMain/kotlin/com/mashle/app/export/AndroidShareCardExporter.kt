package com.mashle.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ShareCardData
import com.mashle.app.domain.export.ShareCardExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Renderizador Android 100% local de cartões compartilháveis (1080×1350 PNG)
 * com a identidade visual do Mashle (#293237 + #7CE7AA), pronto para WhatsApp e Instagram Stories.
 */
class AndroidShareCardExporter(
    private val context: Context
) : ShareCardExporter {

    override suspend fun shareAchievementCard(data: ShareCardData): ExportResult =
        withContext(Dispatchers.IO) {
            val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            try {
                drawCard(Canvas(bitmap), data)
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportsDir, "mashle_conquista.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }

                val authority = "${context.packageName}.share.fileprovider"
                val uri = FileProvider.getUriForFile(context, authority, outFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Desbloqueei \"${data.badgeTitle}\" no Mashle! ${data.badgeEmoji}"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Compartilhar conquista do Mashle").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                ExportResult.Success("Cartão pronto para compartilhar!")
            } catch (_: Exception) {
                ExportResult.Error("Não foi possível gerar o cartão compartilhável agora.")
            } finally {
                bitmap.recycle()
            }
        }

    private fun drawCard(canvas: Canvas, data: ShareCardData) {
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()

        // 1. Fundo em gradiente escuro alinhado à logo oficial (#293237 -> #11171A)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.parseColor("#293237"),
                    Color.parseColor("#192024"),
                    Color.parseColor("#11171A")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Halo radial menta neon atrás da medalha
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, 480f, 380f,
                intArrayOf(
                    Color.argb(95, 124, 231, 170),
                    Color.argb(25, 76, 201, 240),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w / 2f, 480f, 380f, glowPaint)

        // 3. Moldura interna com borda em gradiente menta -> ciano
        val cardRect = RectF(72f, 72f, w - 72f, h - 72f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 26, 34, 38)
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardFillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    Color.parseColor("#7CE7AA"),
                    Color.parseColor("#4CC9F0"),
                    Color.parseColor("#7CE7AA")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // 4. Cabeçalho da marca MASHLE
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CE7AA")
            textSize = 42f
            letterSpacing = 0.22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MASHLE", w / 2f, 178f, brandPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B5C4C9")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("CONQUISTA DESBLOQUEADA", w / 2f, 224f, tagPaint)

        // 5. Círculo central com emoji da conquista
        val badgeCircleBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 124, 231, 170)
        }
        val badgeCircleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#7CE7AA")
        }
        canvas.drawCircle(w / 2f, 470f, 150f, badgeCircleBg)
        canvas.drawCircle(w / 2f, 470f, 150f, badgeCircleStroke)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 148f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.badgeEmoji, w / 2f, 522f, emojiPaint)

        // 6. Título e descrição da conquista
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(data.badgeTitle.take(26), w / 2f, 718f, titlePaint)

        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5E3E7")
            textSize = 32f
            textAlign = Paint.Align.CENTER
        }
        drawWrappedCenteredText(canvas, data.badgeDescription, w / 2f, 778f, w - 220f, 44f, descPaint)

        // 7. Pílulas de métricas (sem nunca revelar peso exato)
        val pills = buildList {
            add("🔥 ${data.streakDays} dia(s) de sequência")
            add("🏆 ${data.unlockedCount}/${data.totalAchievements} conquistas")
            data.goalProgressPercent?.let { pct ->
                add("🎯 $pct% da meta")
            }
        }
        var pillY = 920f
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 255, 255, 255)
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(95, 124, 231, 170)
        }
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C4FADF")
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        pills.forEach { label ->
            val rect = RectF(180f, pillY, w - 180f, pillY + 74f)
            canvas.drawRoundRect(rect, 37f, 37f, pillBg)
            canvas.drawRoundRect(rect, 37f, 37f, pillStroke)
            canvas.drawText(label, w / 2f, pillY + 49f, pillText)
            pillY += 94f
        }

        // 8. Rodapé com nome / @usuario
        val userText = if (!data.username.isNullOrBlank()) {
            "${data.displayName}  •  @${data.username}"
        } else {
            data.displayName
        }
        val userPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(userText.take(36), w / 2f, h - 156f, userPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A9A9E")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Constância todos os dias • Mashle", w / 2f, h - 114f, footerPaint)
    }

    private fun drawWrappedCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)

        var y = startY
        lines.take(2).forEach { line ->
            canvas.drawText(line, centerX, y, paint)
            y += lineHeight
        }
    }

    private companion object {
        const val WIDTH = 1080
        const val HEIGHT = 1350
    }
}
