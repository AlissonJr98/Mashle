package com.mashle.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Emblema vetorial oficial do Mashle (mesmo desenho do ícone do aplicativo Android).
 * 100% multiplataforma via Canvas do Compose.
 */
@Composable
fun MashleLogoMark(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.26f

        // Fundo arredondado em degradê verde-esmeralda
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF19826E), Color(0xFF0C4A3E)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(corner, corner)
        )

        // Brilho sutil no canto superior esquerdo
        drawCircle(
            color = Color(0x22A5F2DC),
            radius = w * 0.42f,
            center = Offset(w * 0.2f, h * 0.18f)
        )

        // "M" estilizado com traço branco firme
        val mPath = Path().apply {
            moveTo(w * 0.25f, h * 0.69f)
            lineTo(w * 0.25f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.57f)
            lineTo(w * 0.75f, h * 0.36f)
            lineTo(w * 0.75f, h * 0.69f)
        }
        drawPath(
            path = mPath,
            color = Color.White,
            style = Stroke(
                width = w * 0.095f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Ponto menta de conquista/meta no ápice direito
        drawCircle(
            color = Color(0xFF89D6C0),
            radius = w * 0.062f,
            center = Offset(w * 0.75f, h * 0.23f)
        )

        // Barra base suave simbolizando equilíbrio e constância
        val barWidth = w * 0.26f
        val barHeight = h * 0.055f
        drawRoundRect(
            color = Color(0xFFA5F2DC),
            topLeft = Offset((w - barWidth) / 2f, h * 0.74f),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )
    }
}
