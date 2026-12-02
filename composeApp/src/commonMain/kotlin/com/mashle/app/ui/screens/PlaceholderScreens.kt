package com.mashle.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter

/**
 * Telas provisórias das etapas 6, 7 e 8.
 * A tela inicial já exibe os últimos dados reais de peso e medidas salvos no banco local.
 */

@Composable
fun HomePlaceholderScreen(
    userProfile: UserProfile?,
    preferences: AppPreferences,
    latestWeight: WeightEntry?,
    latestMeasurement: MeasurementEntry?,
    onAddWeightClick: () -> Unit,
    onAddMeasurementClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (userProfile != null) "Olá, ${userProfile.name}!" else "Mashle",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (latestWeight != null) {
                    val weightFormatted = UnitConverter.formatWeight(
                        weightKg = latestWeight.weightKg,
                        unit = preferences.weightUnit
                    )
                    Text(
                        text = "Último peso registrado",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = weightFormatted,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(latestWeight.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    latestWeight.note?.let { note ->
                        Text(
                            text = "Nota: $note",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else if (userProfile != null) {
                    val targetFormatted = UnitConverter.formatWeight(
                        weightKg = userProfile.targetWeightKg,
                        unit = preferences.weightUnit
                    )
                    Text(
                        text = "Nenhum peso registrado ainda",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Sua meta é $targetFormatted. Toque em \"Peso\" abaixo para começar!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    Text(
                        text = "Carregando perfil...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (latestMeasurement != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Últimas medidas corporais",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(latestMeasurement.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val unit = preferences.lengthUnit
                    val parts = buildList {
                        latestMeasurement.waistCm?.let { add("Cintura: ${UnitConverter.formatLength(it, unit)}") }
                        latestMeasurement.hipCm?.let { add("Quadril: ${UnitConverter.formatLength(it, unit)}") }
                        latestMeasurement.chestCm?.let { add("Peito: ${UnitConverter.formatLength(it, unit)}") }
                        latestMeasurement.armCm?.let { add("Braço: ${UnitConverter.formatLength(it, unit)}") }
                        latestMeasurement.thighCm?.let { add("Coxa: ${UnitConverter.formatLength(it, unit)}") }
                        latestMeasurement.neckCm?.let { add("Pescoço: ${UnitConverter.formatLength(it, unit)}") }
                    }
                    Text(
                        text = parts.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onAddWeightClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Peso")
            }

            OutlinedButton(
                onClick = onAddMeasurementClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Straighten,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Medidas")
            }
        }
    }
}

@Composable
fun HistoryPlaceholderScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Histórico",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Na Etapa 7, esta tela listará todos os seus registros de peso e medidas com opção de editar e excluir.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsPlaceholderScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Configurações",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Aparência (Tema Material 3)",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text("Sistema") }
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text("Claro") }
                    )
                    FilterChip(
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        label = { Text("Escuro") }
                    )
                }
            }
        }

        Text(
            text = "Na Etapa 8, também teremos unidades (kg/lb, cm/in), edição de meta e apagar todos os dados.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
