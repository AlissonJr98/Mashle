package com.mashle.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.SyncStatus
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela definitiva de Configurações do Mashle:
 * - Unidades (kg/lb e cm/in)
 * - Tema (Sistema, Claro e Escuro)
 * - Edição da meta de peso
 * - Bloqueio por biometria / PIN nativo
 * - Apagar todos os meus dados (com dupla confirmação)
 */
@Composable
fun SettingsScreen(
    onAllDataCleared: () -> Unit,
    onSignedOut: () -> Unit = {},
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.dataCleared) {
        if (state.dataCleared) {
            onAllDataCleared()
        }
    }

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            onSignedOut()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Configurações",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        state.statusMessage?.let { message ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 0. Conta autenticada (Firebase)
        state.authUser?.let { account ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = account.displayName?.takeIf { it.isNotBlank() } ?: "Conta Mashle",
                                style = MaterialTheme.typography.titleMedium
                            )
                            account.email?.let { email ->
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val syncLabel = when (val status = state.syncStatus) {
                        SyncStatus.Idle -> "Sincronização na nuvem pronta"
                        SyncStatus.Syncing -> "Sincronizando com a nuvem..."
                        is SyncStatus.Synced -> "Sincronizado às ${DateTimeUtils.formatTimeBr(status.atEpochMillis)}"
                        is SyncStatus.Error -> status.message
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::onSyncNowClick,
                            enabled = state.syncStatus !is SyncStatus.Syncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Filled.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Sincronizar")
                        }

                        OutlinedButton(
                            onClick = viewModel::onRequestSignOut,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Sair")
                        }
                    }
                }
            }
        }

        // 1. Meta e perfil
        state.userProfile?.let { profile ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Perfil e meta",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Nome: ${profile.name}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Altura: ${UnitConverter.formatLength(profile.heightCm, state.preferences.lengthUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Meta de peso: ${UnitConverter.formatWeight(profile.targetWeightKg, state.preferences.weightUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = viewModel::onOpenEditGoalDialog,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Editar meta de peso")
                    }
                }
            }
        }

        // 2. Unidades
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Unidades",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Peso", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = state.preferences.weightUnit == unit,
                                onClick = { viewModel.onWeightUnitChange(unit) },
                                label = { Text(unit.symbol) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Altura e medidas", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LengthUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = state.preferences.lengthUnit == unit,
                                onClick = { viewModel.onLengthUnitChange(unit) },
                                label = { Text(unit.symbol) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Aparência (Tema Material 3)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tema",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text("Sistema") }
                    )
                    FilterChip(
                        selected = state.preferences.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text("Claro") }
                    )
                    FilterChip(
                        selected = state.preferences.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.onThemeModeChange(ThemeMode.DARK) },
                        label = { Text("Escuro") }
                    )
                }
            }
        }

        // 4. Privacidade e segurança (SQLCipher + Biometria/PIN)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Segurança e privacidade",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Banco criptografado localmente (SQLCipher + Android Keystore).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Bloqueio por biometria / PIN",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Trava o app automaticamente ao ir para segundo plano e protege a tela de recentes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.preferences.biometricLockEnabled,
                        onCheckedChange = { targetEnabled ->
                            if (!biometricAuthController.isAvailable()) {
                                viewModel.onBiometricError(
                                    "Configure uma biometria, PIN ou senha de tela no aparelho antes de ativar o bloqueio."
                                )
                                return@Switch
                            }
                            biometricAuthController.authenticate(
                                title = if (targetEnabled) "Ativar bloqueio do Mashle" else "Desativar bloqueio do Mashle",
                                subtitle = "Confirme sua identidade com biometria ou PIN do aparelho",
                                onSuccess = { viewModel.onBiometricLockConfirmed(targetEnabled) },
                                onError = { msg -> viewModel.onBiometricError(msg) }
                            )
                        }
                    )
                }
            }
        }

        // 5. Zona de perigo: Apagar todos os meus dados
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Seus dados",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Você pode apagar permanentemente seu perfil, todo o histórico de peso, todas as medidas e preferências deste aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                OutlinedButton(
                    onClick = viewModel::onStartResetAllData,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Apagar todos os meus dados")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    // Diálogo de confirmação para sair da conta
    if (state.showSignOutDialog) {
        AlertDialog(
            onDismissRequest = viewModel::onCancelSignOut,
            title = { Text("Sair da conta?") },
            text = {
                Text("Seus dados já sincronizados ficam salvos na sua conta Firebase e serão restaurados quando você entrar novamente.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmSignOut) {
                    Text("Sair")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelSignOut) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo para editar meta de peso
    if (state.showEditGoalDialog) {
        val unitSymbol = state.preferences.weightUnit.symbol
        AlertDialog(
            onDismissRequest = viewModel::onDismissEditGoalDialog,
            title = { Text("Editar meta de peso") },
            text = {
                OutlinedTextField(
                    value = state.goalInput,
                    onValueChange = viewModel::onGoalInputChange,
                    label = { Text("Nova meta ($unitSymbol)") },
                    suffix = { Text(unitSymbol) },
                    isError = state.goalError != null,
                    supportingText = state.goalError?.let { { Text(it) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSavingGoal,
                    onClick = viewModel::onSaveGoal
                ) {
                    Text(if (state.isSavingGoal) "Salvando..." else "Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSavingGoal,
                    onClick = viewModel::onDismissEditGoalDialog
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Confirmação dupla para "Apagar todos os meus dados"
    when (state.resetStep) {
        ResetConfirmationStep.NONE -> Unit

        ResetConfirmationStep.FIRST_WARNING -> {
            AlertDialog(
                onDismissRequest = viewModel::onCancelReset,
                title = { Text("Apagar todos os dados?") },
                text = {
                    Text("Isso vai remover seu perfil, todos os registros de peso, todas as medidas corporais e suas preferências. Como o app é 100% local, não há backup na nuvem para recuperar depois.")
                },
                confirmButton = {
                    TextButton(onClick = viewModel::onAdvanceResetConfirmation) {
                        Text(
                            text = "Continuar",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::onCancelReset) {
                        Text("Cancelar")
                    }
                }
            )
        }

        ResetConfirmationStep.FINAL_CONFIRMATION -> {
            AlertDialog(
                onDismissRequest = viewModel::onCancelReset,
                title = { Text("Confirmação final") },
                text = {
                    Text("Tem certeza absoluta? Todos os dados serão excluídos permanentemente e o aplicativo voltará para a tela inicial de cadastro.")
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isResetting,
                        onClick = viewModel::onConfirmResetAllData
                    ) {
                        Text(
                            text = if (state.isResetting) "Apagando..." else "Sim, apagar tudo",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !state.isResetting,
                        onClick = viewModel::onCancelReset
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
