package com.mashle.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.theme.MashleCyan
import com.mashle.app.ui.theme.MashleNeonMint
import kotlin.math.max

/**
 * Gráfico moderno de evolução de peso em Canvas com curva Bézier suave,
 * animação fluida de revelação horizontal e brilho nos pontos de dados.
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
                .height(175.dp),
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

    val animationKey = remember(entriesAscending, weightUnit) {
        "${entriesAscending.size}_${entriesAscending.first().id}_${entriesAscending.last().id}_${entriesAscending.last().weightKg}_${weightUnit.name}"
    }
    val revealProgress = remember { Animatable(0f) }

    LaunchedEffect(animationKey) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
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
    val fillTopColor = lineColor.copy(alpha = 0.28f)
    val fillMidColor = MashleNeonMint.copy(alpha = 0.08f)
    val fillBottomColor = lineColor.copy(alpha = 0.0f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val targetLineColor = MaterialTheme.colorScheme.tertiary
    val dotCenterColor = MaterialTheme.colorScheme.surfaceContainer

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
        ) {
            // Rótulos do eixo Y (máximo, médio e mínimo)
            Column(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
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

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val verticalPad = 12.dp.toPx()
                val horizontalPad = 10.dp.toPx()
                val usableWidth = (size.width - horizontalPad * 2).coerceAtLeast(1f)
                val usableHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)

                fun yForValue(v: Double): Float {
                    val ratio = ((v - chartMin) / (chartMax - chartMin)).toFloat().coerceIn(0f, 1f)
                    return verticalPad + usableHeight * (1f - ratio)
                }

                // 1) Linhas de grade sutis (tracejadas finas)
                listOf(chartMax, chartMid, chartMin).forEach { level ->
                    val y = yForValue(level)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                // 2) Linha tracejada da meta
                if (targetDisplay != null && targetDisplay in chartMin..chartMax) {
                    val targetY = yForValue(targetDisplay)
                    drawLine(
                        color = targetLineColor,
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                // 3) Coordenadas (x, y) de cada ponto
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

                // 4) Revelação animada da curva Bézier + preenchimento em degradê + pontos com brilho
                val clipRight = size.width * revealProgress.value
                clipRect(left = 0f, top = 0f, right = clipRight, bottom = size.height) {
                    if (points.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val controlX = (p0.x + p1.x) / 2f
                                cubicTo(
                                    x1 = controlX,
                                    y1 = p0.y,
                                    x2 = controlX,
                                    y2 = p1.y,
                                    x3 = p1.x,
                                    y3 = p1.y
                                )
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
                                colors = listOf(fillTopColor, fillMidColor, fillBottomColor),
                                startY = verticalPad,
                                endY = size.height - verticalPad
                            )
                        )

                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(lineColor, MashleCyan)
                            ),
                            style = Stroke(
                                width = 3.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    val dotsToDraw = if (points.size <= 24) points else listOf(points.first(), points.last())
                    dotsToDraw.forEachIndexed { idx, pt ->
                        val isLast = idx == dotsToDraw.lastIndex
                        drawCircle(
                            color = lineColor.copy(alpha = if (isLast) 0.28f else 0.16f),
                            radius = if (isLast) 9.dp.toPx() else 6.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isLast) 5.dp.toPx() else 4.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = dotCenterColor,
                            radius = if (isLast) 2.2.dp.toPx() else 1.8.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Rótulos de data do eixo X
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (entriesAscending.size == 1) {
                Text(
                    text = "${DateTimeUtils.formatShortDateBr(entriesAscending.first().recordedAtEpochMillis)} • Adicione mais registros para ver a curva",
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
