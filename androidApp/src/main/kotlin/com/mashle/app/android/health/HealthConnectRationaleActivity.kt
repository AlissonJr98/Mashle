package com.mashle.app.android.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.theme.MashleTheme

/**
 * Tela de explicação de privacidade exigida pelo Android 14+ e pela Google Play
 * quando o usuário toca em "Política de privacidade" dentro das permissões do Health Connect.
 */
class HealthConnectRationaleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MashleTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Mashle e Health Connect",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "O Mashle solicita permissões de peso (leitura READ_WEIGHT e escrita opcional WRITE_WEIGHT) de forma 100% opcional, exclusivamente para importar pesagens de balanças inteligentes ou enviar suas pesagens manuais para o Health Connect.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Seus registros de peso ficam criptografados localmente (SQLCipher + Android Keystore) e sincronizados de forma privada na sua conta Firebase. Nunca exibimos anúncios nem vendemos ou compartilhamos seus dados de saúde com terceiros.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MashlePrimaryButton(
                            text = "Entendi",
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
