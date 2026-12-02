package com.mashle.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mashle.composeapp.generated.resources.Res
import mashle.composeapp.generated.resources.mashle_logo
import org.jetbrains.compose.resources.painterResource

/**
 * Logo oficial do aplicativo Mashle (gerada a partir de Logo.jfif).
 */
@Composable
fun MashleLogoMark(
    size: Dp = 88.dp,
    cornerRadius: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(Res.drawable.mashle_logo),
        contentDescription = "Logo do Mashle",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
    )
}
