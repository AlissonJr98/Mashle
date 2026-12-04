package com.mashle.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.ui.theme.MashleAmber
import com.mashle.app.ui.theme.MashleCyan
import com.mashle.app.ui.theme.MashleMintGlow
import com.mashle.app.ui.theme.MashleNeonMint
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startXFraction: Float,
    val startYFraction: Float,
    val speedY: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

/**
 * Overlay comemorativo com explosão de confete em Canvas + vibração sutil (haptics)
 * exibido automaticamente sempre que uma nova conquista é desbloqueada.
 */
@Composable
fun ConfettiCelebrationOverlay(
    achievement: AchievementId?,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val progress = remember(achievement) { Animatable(0f) }

    val particles = remember(achievement) {
        if (achievement == null) {
            emptyList()
        } else {
            val palette = listOf(
                MashleNeonMint,
                MashleMintGlow,
                MashleCyan,
                MashleAmber,
                Color(0xFFF472B6),
                Color.White
            )
            val rng = Random(achievement.ordinal * 97 + 13)
            List(72) {
                ConfettiParticle(
                    startXFraction = rng.nextFloat(),
                    startYFraction = -0.05f - rng.nextFloat() * 0.45f,
                    speedY = 0.85f + rng.nextFloat() * 0.75f,
                    swayAmp = 14f + rng.nextFloat() * 26f,
                    swayFreq = 2f + rng.nextFloat() * 3f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    sizeDp = 6f + rng.nextFloat() * 6f,
                    rotationSpeed = (rng.nextFloat() - 0.5f) * 520f,
                    color = palette[rng.nextInt(palette.size)],
                    isCircle = rng.nextFloat() < 0.35f
                )
            }
        }
    }

    LaunchedEffect(achievement) {
        if (achievement != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 3200, easing = LinearEasing)
            )
        }
    }

    AnimatedVisibility(
        visible = achievement != null,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f, animationSpec = tween(260)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
    ) {
        val unlocked = achievement ?: return@AnimatedVisibility
        val scrimInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // Chuva de confete em Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value
                val alpha = if (t > 0.78f) ((1f - t) / 0.22f).coerceIn(0f, 1f) else 1f
                particles.forEach { p ->
                    val y = (p.startYFraction + t * p.speedY * 1.45f) * size.height
                    if (y in -40f..(size.height + 40f)) {
                        val sway = sin(t * p.swayFreq * 2f * PI.toFloat() + p.phase) * p.swayAmp.dp.toPx()
                        val x = p.startXFraction * size.width + sway
                        val pxSize = p.sizeDp.dp.toPx()
                        val drawColor = p.color.copy(alpha = alpha)

                        if (p.isCircle) {
                            drawCircle(
                                color = drawColor,
                                radius = pxSize * 0.5f,
                                center = Offset(x, y)
                            )
                        } else {
                            rotate(degrees = t * p.rotationSpeed, pivot = Offset(x, y)) {
                                drawRect(
                                    color = drawColor,
                                    topLeft = Offset(x - pxSize * 0.5f, y - pxSize * 0.3f),
                                    size = Size(pxSize, pxSize * 0.6f)
                                )
                            }
                        }
                    }
                }
            }

            // Cartão comemorativo da conquista
            MashleHeroCard(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "NOVA CONQUISTA DESBLOQUEADA!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MashleNeonMint,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MashleNeonMint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = unlocked.badgeEmoji,
                            fontSize = 42.sp
                        )
                    }

                    Text(
                        text = unlocked.titlePtBr,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = unlocked.descriptionPtBr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFC5D2D6),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    MashlePrimaryButton(
                        text = "Incrível!",
                        onClick = onDismiss,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
