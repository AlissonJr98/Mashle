package com.mashle.app.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mashle.app.ui.components.MashleLogoMark
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.theme.MashleLogoDeep
import com.mashle.app.ui.theme.MashleLogoSlate
import com.mashle.app.ui.theme.MashleObsidian

/**
 * Tela de bloqueio estilizada com a identidade oficial do Mashle, exibida sempre
 * que a proteção biométrica está ativa e o app é aberto ou retorna do segundo plano.
 */
@Composable
fun AppLockScreen(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(MashleLogoSlate, MashleLogoDeep, MashleObsidian)
                )
            )
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MashleLogoMark(size = 86.dp, cornerRadius = 22.dp)
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Mashle bloqueado",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Use sua biometria ou o PIN do aparelho para acessar seus registros.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC5D2D6),
                textAlign = TextAlign.Center
            )
            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(30.dp))
            MashlePrimaryButton(
                text = "Desbloquear",
                icon = Icons.Filled.Fingerprint,
                onClick = onUnlockClick,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
