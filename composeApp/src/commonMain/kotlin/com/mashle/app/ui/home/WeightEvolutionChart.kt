package com.mashle.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.ChartDataPoint
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.theme.MashleAmber
import com.mashle.app.ui.theme.MashleCyan
import com.mashle.app.ui.theme.MashleNeonMint
import kotlin.math.abs
import kotlin.math.max

/**
 * Gráfico interativo de evolução de peso com curva Bézier animada,
 * toque/arraste para inspecionar pontos e linha opcional de tendência (média móvel 7 dias).
 */
@Composable
fun WeightEvolutionChart(
    pointsAscending: List<ChartDataPoint>,
    weightUnit: WeightUnit,
    targetWeightKg: Double?,
    showTrendLine: Boolean,
    hideExactValues: Boolean = false,
    modifier: Modifier = Modifier
) {
    val convertedPoints = remember(pointsAscending, weightUnit) {
        pointsAscending.map { pt ->
            pt.copy(
                value = UnitConverter.toDisplayWeight(pt.value, weightUnit),
                trendValue = pt.trendValue?.let { UnitConverter.toDisplayWeight(it, weightUnit) }
            )
        }
    }
    val targetDisplay = targetWeightKg?.let { UnitConverter.toDisplayWeight(it, weightUnit) }

    InteractiveEvolutionChart(
        pointsAscending = convertedPoints,
        unitSymbol = weightUnit.symbol,
        emptyMessage = "Nenhum registro de peso neste período.",
        targetDisplayValue = targetDisplay,
        showTrendLine = showTrendLine,
        primaryLineColor = MaterialTheme.colorScheme.primary,
        secondaryLineColor = MashleCyan,
        trendLineColor = MashleAmber,
        hideExactValues = hideExactValues,
        modifier = modifier
    )
}

/**
 * Gráfico interativo de evolução de medidas corporais (cintura, quadril, peito, braço, coxa, pescoço).
 */
@Composable
fun MeasurementEvolutionChart(
    pointsAscending: List<ChartDataPoint>,
    lengthUnit: LengthUnit,
    measurementLabel: String,
    modifier: Modifier = Modifier
) {
    val convertedPoints = remember(pointsAscending, lengthUnit) {
        pointsAscending.map { pt ->
            pt.copy(
                value = UnitConverter.toDisplayLength(pt.value, lengthUnit),
                trendValue = null
            )
        }
    }

    InteractiveEvolutionChart(
        pointsAscending = convertedPoints,
        unitSymbol = lengthUnit.symbol,
        emptyMessage = "Nenhum registro de $measurementLabel neste período.",
        targetDisplayValue = null,
        showTrendLine = false,
        primaryLineColor = MaterialTheme.colorScheme.tertiary,
        secondaryLineColor = MashleNeonMint,
        trendLineColor = MashleAmber,
        modifier = modifier
    )
}

/**
 * Motor reutilizável de gráfico interativo em Canvas do Compose:
 * - Curva cubic Bézier suave com animação de revelação horizontal.
 * - Toque ou arraste horizontal para selecionar qualquer ponto com linha guia vertical e tooltip.
 * - Linha de média móvel (tendência 7 dias) opcional em cor âmbar.
 * - Linha tracejada de meta opcional.
 */
@Composable
fun InteractiveEvolutionChart(
    pointsAscending: List<ChartDataPoint>,
    unitSymbol: String,
    emptyMessage: String,
    targetDisplayValue: Double?,
    showTrendLine: Boolean,
    primaryLineColor: Color,
    secondaryLineColor: Color,
    trendLineColor: Color,
    hideExactValues: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (pointsAscending.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(175.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val animationKey = remember(pointsAscending, unitSymbol) {
        "${pointsAscending.size}_${pointsAscending.first().id}_${pointsAscending.last().id}_${pointsAscending.last().value}_$unitSymbol"
    }
    val revealProgress = remember { Animatable(0f) }
    var selectedIndex by remember(animationKey) { mutableStateOf<Int?>(null) }

    LaunchedEffect(animationKey) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }

    val allValues = buildList {
        pointsAscending.forEach { pt ->
            add(pt.value)
            if (showTrendLine && pt.trendValue != null) {
                add(pt.trendValue)
            }
        }
    }

    val rawMin = allValues.min()
    val rawMax = allValues.max()
    val spread = max(rawMax - rawMin, 1.0)
    val padding = spread * 0.18
    val chartMin = (rawMin - padding).coerceAtLeast(0.0)
    val chartMax = rawMax + padding
    val chartMid = (chartMin + chartMax) / 2.0

    val fillTopColor = primaryLineColor.copy(alpha = 0.26f)
    val fillMidColor = secondaryLineColor.copy(alpha = 0.08f)
    val fillBottomColor = primaryLineColor.copy(alpha = 0.0f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val targetLineColor = MaterialTheme.colorScheme.tertiary
    val dotCenterColor = MaterialTheme.colorScheme.surfaceContainer

    // Pré-calcula proporções X (0..1) para alinhar toque e desenho com precisão
    val xRatios = remember(pointsAscending) {
        if (pointsAscending.size == 1) {
            listOf(0.5f)
        } else {
            val minTime = pointsAscending.first().recordedAtEpochMillis
            val maxTime = pointsAscending.last().recordedAtEpochMillis
            val timeSpan = (maxTime - minTime).coerceAtLeast(1L)
            pointsAscending.mapIndexed { index, pt ->
                if (maxTime == minTime) {
                    index.toFloat() / (pointsAscending.size - 1).toFloat()
                } else {
                    (pt.recordedAtEpochMillis - minTime).toFloat() / timeSpan.toFloat()
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Tooltip interativo ao tocar/arrastar ou dica sutil
        AnimatedVisibility(
            visible = selectedIndex != null && selectedIndex!! in pointsAscending.indices,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140))
        ) {
            val idx = selectedIndex?.takeIf { it in pointsAscending.indices }
            if (idx != null) {
                val pt = pointsAscending[idx]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, primaryLineColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = DateTimeUtils.formatDateTimeBr(pt.recordedAtEpochMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hideExactValues) "••• $unitSymbol" else "${UnitConverter.formatDecimal(pt.value, 1)} $unitSymbol",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryLineColor
                                )
                                if (showTrendLine && pt.trendValue != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(trendLineColor)
                                        )
                                        Text(
                                            text = if (hideExactValues) {
                                                "Média 7d: •••"
                                            } else {
                                                "Média 7d: ${UnitConverter.formatDecimal(pt.trendValue, 1)} $unitSymbol"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { selectedIndex = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Fechar detalhe",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            // Rótulos do eixo Y (máximo, médio e mínimo)
            Column(
                modifier = Modifier
                    .widthIn(min = 46.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (hideExactValues) "•••" else UnitConverter.formatDecimal(chartMax, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (hideExactValues) "•••" else UnitConverter.formatDecimal(chartMid, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (hideExactValues) "•••" else UnitConverter.formatDecimal(chartMin, 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val chartAccessibilitySummary = remember(pointsAscending, unitSymbol, hideExactValues, rawMin, rawMax) {
                if (hideExactValues) {
                    "Gráfico de evolução com ${pointsAscending.size} registros. Modo discreto ativo, valores exatos ocultos."
                } else {
                    val firstVal = UnitConverter.formatDecimal(pointsAscending.first().value, 1)
                    val lastVal = UnitConverter.formatDecimal(pointsAscending.last().value, 1)
                    val minVal = UnitConverter.formatDecimal(rawMin, 1)
                    val maxVal = UnitConverter.formatDecimal(rawMax, 1)
                    "Gráfico com ${pointsAscending.size} registros: início em $firstVal $unitSymbol, último em $lastVal $unitSymbol, mínimo $minVal e máximo $maxVal $unitSymbol."
                }
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { contentDescription = chartAccessibilitySummary }
                    .pointerInput(pointsAscending, xRatios) {
                        fun findNearestIndex(touchX: Float): Int {
                            val hPad = 10.dp.toPx()
                            val usableW = (size.width - hPad * 2).coerceAtLeast(1f)
                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            xRatios.forEachIndexed { i, ratio ->
                                val px = hPad + usableW * ratio
                                val dist = abs(touchX - px)
                                if (dist < bestDist) {
                                    bestDist = dist
                                    bestIdx = i
                                }
                            }
                            return bestIdx
                        }

                        detectTapGestures { offset ->
                            val nearest = findNearestIndex(offset.x)
                            selectedIndex = if (selectedIndex == nearest) null else nearest
                        }
                    }
                    .pointerInput(pointsAscending, xRatios) {
                        fun findNearestIndex(touchX: Float): Int {
                            val hPad = 10.dp.toPx()
                            val usableW = (size.width - hPad * 2).coerceAtLeast(1f)
                            var bestIdx = 0
                            var bestDist = Float.MAX_VALUE
                            xRatios.forEachIndexed { i, ratio ->
                                val px = hPad + usableW * ratio
                                val dist = abs(touchX - px)
                                if (dist < bestDist) {
                                    bestDist = dist
                                    bestIdx = i
                                }
                            }
                            return bestIdx
                        }

                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                selectedIndex = findNearestIndex(offset.x)
                            },
                            onHorizontalDrag = { change, _ ->
                                selectedIndex = findNearestIndex(change.position.x)
                            }
                        )
                    }
            ) {
                val verticalPad = 12.dp.toPx()
                val horizontalPad = 10.dp.toPx()
                val usableWidth = (size.width - horizontalPad * 2).coerceAtLeast(1f)
                val usableHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)

                fun yForValue(v: Double): Float {
                    val ratio = ((v - chartMin) / (chartMax - chartMin)).toFloat().coerceIn(0f, 1f)
                    return verticalPad + usableHeight * (1f - ratio)
                }

                // 1) Linhas de grade sutis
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

                // 2) Linha tracejada da meta (se visível na faixa)
                if (targetDisplayValue != null && targetDisplayValue in chartMin..chartMax) {
                    val targetY = yForValue(targetDisplayValue)
                    drawLine(
                        color = targetLineColor,
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                // 3) Coordenadas principais e de tendência
                val points = pointsAscending.mapIndexed { i, pt ->
                    Offset(
                        x = horizontalPad + usableWidth * xRatios[i],
                        y = yForValue(pt.value)
                    )
                }

                val trendPoints = if (showTrendLine) {
                    pointsAscending.mapIndexedNotNull { i, pt ->
                        pt.trendValue?.let { tv ->
                            Offset(
                                x = horizontalPad + usableWidth * xRatios[i],
                                y = yForValue(tv)
                            )
                        }
                    }
                } else {
                    emptyList()
                }

                // 4) Curva principal + preenchimento + tendência 7d revelados com animação
                val clipRight = size.width * revealProgress.value
                clipRect(left = 0f, top = 0f, right = clipRight, bottom = size.height) {
                    if (points.size >= 2) {
                        val linePath = buildSmoothBezierPath(points)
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
                                colors = listOf(primaryLineColor, secondaryLineColor)
                            ),
                            style = Stroke(
                                width = 3.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Curva de tendência (média móvel 7 dias) em âmbar
                    if (trendPoints.size >= 2) {
                        val trendPath = buildSmoothBezierPath(trendPoints)
                        drawPath(
                            path = trendPath,
                            color = trendLineColor,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Pontos de dados
                    val activeIdx = selectedIndex
                    val showAllDots = points.size <= 24
                    points.forEachIndexed { idx, pt ->
                        val isSelected = activeIdx == idx
                        val isEdge = idx == 0 || idx == points.lastIndex
                        if (showAllDots || isEdge || isSelected) {
                            val haloRadius = when {
                                isSelected -> 12.dp.toPx()
                                idx == points.lastIndex -> 8.5.dp.toPx()
                                else -> 6.dp.toPx()
                            }
                            val dotRadius = when {
                                isSelected -> 6.dp.toPx()
                                idx == points.lastIndex -> 4.8.dp.toPx()
                                else -> 3.8.dp.toPx()
                            }
                            drawCircle(
                                color = primaryLineColor.copy(alpha = if (isSelected) 0.35f else 0.20f),
                                radius = haloRadius,
                                center = pt
                            )
                            drawCircle(
                                color = primaryLineColor,
                                radius = dotRadius,
                                center = pt
                            )
                            drawCircle(
                                color = dotCenterColor,
                                radius = if (isSelected) 2.6.dp.toPx() else 1.8.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // 5) Linha vertical guia no ponto selecionado (por cima de tudo)
                val selIdx = selectedIndex
                if (selIdx != null && selIdx in points.indices) {
                    val pt = points[selIdx]
                    drawLine(
                        color = primaryLineColor.copy(alpha = 0.55f),
                        start = Offset(pt.x, verticalPad),
                        end = Offset(pt.x, size.height - verticalPad),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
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
            if (pointsAscending.size == 1) {
                Text(
                    text = "${DateTimeUtils.formatShortDateBr(pointsAscending.first().recordedAtEpochMillis)} • Toque no ponto ou adicione mais registros",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = DateTimeUtils.formatShortDateBr(pointsAscending.first().recordedAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pointsAscending.size >= 3) {
                    val midEntry = pointsAscending[pointsAscending.size / 2]
                    Text(
                        text = DateTimeUtils.formatShortDateBr(midEntry.recordedAtEpochMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = DateTimeUtils.formatShortDateBr(pointsAscending.last().recordedAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (selectedIndex == null && pointsAscending.size >= 2) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dica: toque ou arraste sobre o gráfico para inspecionar cada data.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 54.dp)
            )
        }
    }
}

private fun buildSmoothBezierPath(points: List<Offset>): Path = Path().apply {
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
