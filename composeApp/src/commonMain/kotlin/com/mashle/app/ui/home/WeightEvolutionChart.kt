package com.mashle.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import kotlin.math.max

/**
 * Gráfico de linha de evolução de peso desenhado diretamente com o Canvas do Compose.
 *
 * Sem dependências externas pesadas — leve, rápido e 100% compatível com Android e iOS.
 * Exibe:
 * - Linhas de grade horizontais com rótulos mínimo, médio e máximo no eixo Y.
 * - Linha tracejada da meta de peso (quando visível dentro da faixa).
 * - Preenchimento suave em degradê abaixo da curva e pontos destacados.
 * - Datas no eixo X (início, meio e fim).
 */
@Composable
fun WeightEvolutionChart(
    entriesAscending: List<WeightEntry>,
    weightUnit: WeightUnit,
    targetWeightKg: Double?,
    modifier: Modifier = Modifier
) {
    if (entriesAscending.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nenhum registro de peso neste período.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val displayValues = entriesAscending.map { UnitConverter.toDisplayWeight(it.weightKg, weightUnit) }
    val targetDisplay = targetWeightKg?.let { UnitConverter.toDisplayWeight(it, weightUnit) }

    val rawMin = displayValues.min()
    val rawMax = displayValues.max()
    val spread = max(rawMax - rawMin, 1.0)
    val padding = spread * 0.18
    val chartMin = (rawMin - padding).coerceAtLeast(0.0)
    val chartMax = rawMax + padding
    val chartMid = (chartMin + chartMax) / 2.0

    val lineColor = MaterialTheme.colorScheme.primary
    val fillTopColor = lineColor.copy(alpha = 0.24f)
    val fillBottomColor = lineColor.copy(alpha = 0.0f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val targetLineColor = MaterialTheme.colorScheme.tertiary
    val dotCenterColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            // Rótulos do eixo Y (máximo, médio e mínimo)
            Column(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = UnitConverter.formatDecimal(chartMax, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = UnitConverter.formatDecimal(chartMid, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = UnitConverter.formatDecimal(chartMin, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Área de desenho do gráfico (Canvas)
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val verticalPad = 10.dp.toPx()
                val horizontalPad = 8.dp.toPx()
                val usableWidth = (size.width - horizontalPad * 2).coerceAtLeast(1f)
                val usableHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)

                fun yForValue(v: Double): Float {
                    val ratio = ((v - chartMin) / (chartMax - chartMin)).toFloat().coerceIn(0f, 1f)
                    return verticalPad + usableHeight * (1f - ratio)
                }

                // 1) Linhas de grade horizontais (topo, meio, base)
                listOf(chartMax, chartMid, chartMin).forEach { level ->
                    val y = yForValue(level)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 2) Linha tracejada da meta (se estiver dentro da escala visível)
                if (targetDisplay != null && targetDisplay in chartMin..chartMax) {
                    val targetY = yForValue(targetDisplay)
                    drawLine(
                        color = targetLineColor,
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                // 3) Calcula as coordenadas (x, y) de cada ponto
                val points = if (displayValues.size == 1) {
                    listOf(Offset(size.width / 2f, yForValue(displayValues.first())))
                } else {
                    val minTime = entriesAscending.first().recordedAtEpochMillis
                    val maxTime = entriesAscending.last().recordedAtEpochMillis
                    val timeSpan = (maxTime - minTime).coerceAtLeast(1L)

                    displayValues.mapIndexed { index, value ->
                        val xRatio = if (maxTime == minTime) {
                            index.toFloat() / (displayValues.size - 1).toFloat()
                        } else {
                            (entriesAscending[index].recordedAtEpochMillis - minTime).toFloat() / timeSpan.toFloat()
                        }
                        Offset(
                            x = horizontalPad + usableWidth * xRatio,
                            y = yForValue(value)
                        )
                    }
                }

                // 4) Linha de evolução + área suave em degradê
                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, size.height - verticalPad)
                        lineTo(points.first().x, size.height - verticalPad)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(fillTopColor, fillBottomColor),
                            startY = verticalPad,
                            endY = size.height - verticalPad
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 5) Pontos destacados (se houver muitos pontos, destaca início e fim para não poluir)
                val dotsToDraw = if (points.size <= 24) points else listOf(points.first(), points.last())
                dotsToDraw.forEach { pt ->
                    drawCircle(
                        color = lineColor,
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Rótulos de data do eixo X
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (entriesAscending.size == 1) {
                Text(
                    text = "${DateTimeUtils.formatShortDateBr(entriesAscending.first().recordedAtEpochMillis)} • Adicione mais registros para ver a linha",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = DateTimeUtils.formatShortDateBr(entriesAscending.first().recordedAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entriesAscending.size >= 3) {
                    val midEntry = entriesAscending[entriesAscending.size / 2]
                    Text(
                        text = DateTimeUtils.formatShortDateBr(midEntry.recordedAtEpochMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = DateTimeUtils.formatShortDateBr(entriesAscending.last().recordedAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
