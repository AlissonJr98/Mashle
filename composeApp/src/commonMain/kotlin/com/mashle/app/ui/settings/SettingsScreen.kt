package com.mashle.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.export.CsvFilePickerController
import com.mashle.app.domain.export.UnavailableCsvFilePickerController
import com.mashle.app.domain.health.HealthConnectController
import com.mashle.app.domain.health.UnavailableHealthConnectController
import com.mashle.app.domain.model.AppInfo
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.reminder.GrantedNotificationPermissionController
import com.mashle.app.domain.reminder.NotificationPermissionController
import com.mashle.app.domain.reminder.ReminderScheduleCalculator
import com.mashle.app.domain.repository.SyncStatus
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleDangerButton
import com.mashle.app.ui.components.MashleFadeInItem
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashleLogoMark
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.components.MashleSecondaryButton
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela definitiva de Configurações do Mashle 2.0:
 * - Conta Firebase e status de sincronização automática
 * - Meta de peso
 * - Unidades (kg/lb e cm/in) e Tema (Sistema, Claro e Escuro)
 * - Bloqueio por biometria / PIN nativo + SQLCipher
 * - Apagar todos os dados OU excluir conta permanentemente (Auth + Nuvem + Local)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onAllDataCleared: () -> Unit,
    onSignedOut: () -> Unit = {},
    onAccountDeleted: () -> Unit = {},
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    notificationPermissionController: NotificationPermissionController = GrantedNotificationPermissionController,
    csvFilePickerController: CsvFilePickerController = UnavailableCsvFilePickerController,
    healthConnectController: HealthConnectController = UnavailableHealthConnectController,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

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

    LaunchedEffect(state.accountDeleted) {
        if (state.accountDeleted) {
            onAccountDeleted()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MashleFadeInItem(index = 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(icon = Icons.Filled.Settings, size = 44.dp)
                Column {
                    Text(
                        text = "Configurações",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Conta, preferências, segurança e privacidade",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        MashleFeedbackBanner(message = state.statusMessage, isError = false)
        MashleFeedbackBanner(message = state.errorMessage, isError = true)

        // 1. Conta autenticada (Hero escuro com status de sync)
        state.authUser?.let { account ->
            MashleFadeInItem(index = 1) {
                MashleHeroCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MashleIconBadge(
                            icon = Icons.Filled.AccountCircle,
                            tint = MashleNeonMint,
                            backgroundColor = MashleNeonMint.copy(alpha = 0.16f),
                            size = 46.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = account.displayName?.takeIf { it.isNotBlank() } ?: "Conta Mashle",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            account.email?.let { email ->
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB5C4C9)
                                )
                            }
                        }
                    }

                    val syncLabel = when (val status = state.syncStatus) {
                        SyncStatus.Idle -> "Sincronização automática ativa"
                        SyncStatus.Syncing -> "Sincronizando automaticamente..."
                        is SyncStatus.Synced -> "Sincronizado às ${DateTimeUtils.formatTimeBr(status.atEpochMillis)}"
                        is SyncStatus.Error -> status.message
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = MashleNeonMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = syncLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E3E7)
                            )
                        }
                    }

                    MashleSecondaryButton(
                        text = "Sair da conta",
                        icon = Icons.AutoMirrored.Filled.Logout,
                        onClick = viewModel::onRequestSignOut,
                        height = 46.dp,
                        containerColor = Color.White.copy(alpha = 0.10f),
                        contentColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Meta e perfil físico
        state.userProfile?.let { profile ->
            MashleFadeInItem(index = 2) {
                MashleCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MashleIconBadge(icon = Icons.Filled.Flag)
                        Column {
                            Text(
                                text = "Perfil e meta",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${profile.name} • ${profile.sex.labelPtBr} • ${InputValidator.formatIsoDateToBr(profile.birthDateIso)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Altura",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UnitConverter.formatLength(profile.heightCm, state.preferences.lengthUnit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Meta de peso",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UnitConverter.formatWeight(profile.targetWeightKg, state.preferences.weightUnit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    MashleSecondaryButton(
                        text = "Editar perfil e meta",
                        icon = Icons.Filled.Edit,
                        onClick = viewModel::onOpenEditProfileDialog,
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Unidades e Aparência
        MashleFadeInItem(index = 3) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.Straighten)
                    Text(
                        text = "Unidades",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Peso", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { unit ->
                            val selected = state.preferences.weightUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onWeightUnitChange(unit) },
                                label = {
                                    Text(
                                        text = unit.symbol,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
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
                            val selected = state.preferences.lengthUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onLengthUnitChange(unit) },
                                label = {
                                    Text(
                                        text = unit.symbol,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(
                        icon = Icons.Filled.Palette,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Tema",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themes = listOf(
                        ThemeMode.SYSTEM to "Sistema",
                        ThemeMode.LIGHT to "Claro",
                        ThemeMode.DARK to "Escuro"
                    )
                    themes.forEach { (mode, label) ->
                        val selected = state.preferences.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onThemeModeChange(mode) },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        // 4. Lembretes locais configuráveis (100% offline e gratuito)
        MashleFadeInItem(index = 4) {
            val prefs = state.preferences
            val summaryText = if (prefs.reminderEnabled) {
                ReminderScheduleCalculator.formatSummary(
                    prefs.reminderHour,
                    prefs.reminderMinute,
                    prefs.reminderDaysOfWeek
                )
            } else {
                "Receba um lembrete local no horário escolhido para manter sua sequência."
            }

            MashleCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MashleIconBadge(icon = Icons.Filled.NotificationsActive)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Lembrete de registro",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = prefs.reminderEnabled,
                        onCheckedChange = { targetEnabled ->
                            if (!targetEnabled) {
                                viewModel.onReminderToggle(false)
                            } else if (notificationPermissionController.hasPermission()) {
                                viewModel.onReminderToggle(true)
                            } else {
                                notificationPermissionController.requestPermission { granted ->
                                    if (granted) {
                                        viewModel.onReminderToggle(true)
                                    } else {
                                        viewModel.onReminderPermissionDenied()
                                    }
                                }
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = prefs.reminderEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // Controle fino de horário (-15m / horário / +15m)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Horário",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(onClick = { viewModel.onReminderStepMinutes(-15) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Diminuir 15 minutos"
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = ReminderScheduleCalculator.formatTime(
                                            prefs.reminderHour,
                                            prefs.reminderMinute
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(onClick = { viewModel.onReminderStepMinutes(15) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Aumentar 15 minutos"
                                    )
                                }
                            }
                        }

                        // Atalhos rápidos de horário
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7 to 30, 8 to 0, 12 to 0, 20 to 0).forEach { (h, m) ->
                                val selected = prefs.reminderHour == h && prefs.reminderMinute == m
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.onReminderTimeSelected(h, m) },
                                    label = { Text(ReminderScheduleCalculator.formatTime(h, m)) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }

                        // Dias da semana
                        Text(
                            text = "Dias da semana",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReminderScheduleCalculator.WEEKDAYS_ORDERED.forEach { (dayInt, label) ->
                                val selected = dayInt in prefs.reminderDaysOfWeek
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.onReminderDayToggle(dayInt) },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // Lembrete inteligente: pula automaticamente se o usuário já registrou peso hoje
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Pular se já registrei hoje",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Evita o aviso nos dias em que você já fez sua pesagem.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.reminderSkipIfLoggedToday,
                                onCheckedChange = viewModel::onReminderSkipIfLoggedToggle
                            )
                        }

                        MashleSecondaryButton(
                            text = "Testar lembrete agora",
                            icon = Icons.Filled.NotificationsActive,
                            onClick = {
                                if (notificationPermissionController.hasPermission()) {
                                    viewModel.onTestReminderClick()
                                } else {
                                    notificationPermissionController.requestPermission { granted ->
                                        if (granted) {
                                            viewModel.onTestReminderClick()
                                        } else {
                                            viewModel.onReminderPermissionDenied()
                                        }
                                    }
                                }
                            },
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 5. Privacidade e segurança (SQLCipher + Biometria/PIN)
        MashleFadeInItem(index = 5) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.Lock)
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
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Trava o app ao ir para segundo plano e protege a tela de recentes.",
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

        // 6. Balanças inteligentes (Android Health Connect — 100% opcional e gratuito)
        MashleFadeInItem(index = 6) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.MonitorWeight)
                    Column {
                        Text(
                            text = "Balanças inteligentes (Health Connect)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Importe pesagens da sua balança (Xiaomi, Samsung Health, Garmin, Google Fit) ou envie suas pesagens manuais para a Conexão Saúde — tudo sem duplicar registros.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                MashleSecondaryButton(
                    text = if (state.isSyncingHealthConnect) "Sincronizando..." else "Importar do Health Connect",
                    icon = Icons.Filled.Sync,
                    enabled = !state.isSyncingHealthConnect,
                    onClick = {
                        viewModel.onHealthConnectSyncStarted()
                        healthConnectController.syncRecentWeights(viewModel::onHealthConnectSyncResult)
                    },
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                MashleSecondaryButton(
                    text = "Enviar pesagens para o Health Connect",
                    icon = Icons.Filled.CloudUpload,
                    enabled = !state.isSyncingHealthConnect,
                    onClick = {
                        viewModel.onExportToHealthConnectClick(healthConnectController::exportWeights)
                    },
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 7. Relatórios e exportação (100% local: CSV e PDF)
        MashleFadeInItem(index = 7) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(
                        icon = Icons.Filled.Description,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column {
                        Text(
                            text = "Relatórios e exportação",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Gere um relatório local em PDF (nutricionista/médico) ou planilha CSV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MashlePrimaryButton(
                        text = "Exportar PDF",
                        icon = Icons.Filled.PictureAsPdf,
                        isLoading = state.isExporting,
                        onClick = viewModel::onExportPdfClick,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    )
                    MashleSecondaryButton(
                        text = "Planilha CSV",
                        icon = Icons.Filled.TableChart,
                        enabled = !state.isExporting && !state.isImportingCsv,
                        onClick = viewModel::onExportCsvClick,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    )
                }

                MashleSecondaryButton(
                    text = if (state.isImportingCsv) "Importando CSV..." else "Importar backup CSV",
                    icon = Icons.Filled.UploadFile,
                    enabled = !state.isExporting && !state.isImportingCsv,
                    onClick = {
                        csvFilePickerController.pickCsvFile(
                            onContentLoaded = viewModel::onImportCsvContent,
                            onError = viewModel::onImportCsvError
                        )
                    },
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 8. Sobre o Mashle + Política de Privacidade dentro do app
        MashleFadeInItem(index = 8) {
            MashleCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        MashleLogoMark(size = 42.dp, cornerRadius = 12.dp)
                        Column {
                            Text(
                                text = "Sobre o ${AppInfo.APP_NAME}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Acompanhamento corporal privado e gratuito",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "v${AppInfo.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppInfo.SECURITY_HIGHLIGHTS.forEach { bullet ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                MashleSecondaryButton(
                    text = "Ler Política de Privacidade",
                    icon = Icons.Filled.Policy,
                    onClick = { showPrivacyPolicyDialog = true },
                    height = 44.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 9. Zona de perigo: Apagar dados OU Excluir conta permanentemente (LGPD / Google Play)
        MashleFadeInItem(index = 9) {
            MashleCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(
                        icon = Icons.Filled.WarningAmber,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Column {
                        Text(
                            text = "Seus dados e conta",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Controle total para recomeçar do zero ou encerrar sua conta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                MashleDangerButton(
                    text = "Apagar todos os meus dados",
                    icon = Icons.Filled.DeleteForever,
                    onClick = viewModel::onStartResetAllData,
                    filled = false,
                    modifier = Modifier.fillMaxWidth()
                )

                MashleDangerButton(
                    text = "Excluir minha conta permanentemente",
                    icon = Icons.Filled.PersonOff,
                    onClick = viewModel::onStartDeleteAccount,
                    filled = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }

    // Diálogo da Política de Privacidade completa dentro do app
    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("Política de Privacidade") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${AppInfo.APP_NAME} v${AppInfo.VERSION_NAME} • Transparência e privacidade por padrão.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    AppInfo.PRIVACY_SECTIONS.forEach { (heading, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicyDialog = false }) {
                    Text("Fechar", fontWeight = FontWeight.Bold)
                }
            }
        )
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
                    Text("Sair", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelSignOut) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo completo para editar perfil físico e meta de peso
    if (state.showEditProfileDialog) {
        val weightSymbol = state.preferences.weightUnit.symbol
        val lengthSymbol = state.preferences.lengthUnit.symbol
        AlertDialog(
            onDismissRequest = viewModel::onDismissEditProfileDialog,
            title = { Text("Editar perfil e meta") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.nameInput,
                        onValueChange = viewModel::onProfileNameChange,
                        label = { Text("Seu nome") },
                        isError = state.nameError != null,
                        supportingText = state.nameError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.birthDateInput,
                        onValueChange = viewModel::onProfileBirthDateChange,
                        label = { Text("Data de nascimento") },
                        placeholder = { Text("DD/MM/AAAA") },
                        isError = state.birthDateError != null,
                        supportingText = state.birthDateError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sexo",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Sex.entries.forEach { sexOption ->
                                FilterChip(
                                    selected = state.sexInput == sexOption,
                                    onClick = { viewModel.onProfileSexChange(sexOption) },
                                    label = { Text(sexOption.labelPtBr) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.heightInput,
                        onValueChange = viewModel::onProfileHeightChange,
                        label = { Text("Altura ($lengthSymbol)") },
                        suffix = { Text(lengthSymbol) },
                        isError = state.heightError != null,
                        supportingText = state.heightError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.goalInput,
                        onValueChange = viewModel::onGoalInputChange,
                        label = { Text("Meta de peso ($weightSymbol)") },
                        suffix = { Text(weightSymbol) },
                        isError = state.goalError != null,
                        supportingText = state.goalError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSavingProfile,
                    onClick = viewModel::onSaveProfileDetails
                ) {
                    Text(
                        text = if (state.isSavingProfile) "Salvando..." else "Salvar",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSavingProfile,
                    onClick = viewModel::onDismissEditProfileDialog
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
                    Text("Isso vai remover seu perfil, histórico de peso, medidas corporais, perfil social e amizades tanto deste aparelho quanto da sua nuvem Firebase. Sua conta de login continuará ativa para recomeçar do zero.")
                },
                confirmButton = {
                    TextButton(onClick = viewModel::onAdvanceResetConfirmation) {
                        Text(
                            text = "Continuar",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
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
                    Text("Tem certeza absoluta? Todos os seus registros locais e na nuvem serão excluídos permanentemente e o app voltará para a tela inicial de cadastro.")
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isResetting,
                        onClick = viewModel::onConfirmResetAllData
                    ) {
                        Text(
                            text = if (state.isResetting) "Apagando..." else "Sim, apagar tudo",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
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

    // Confirmação dupla para "Excluir minha conta permanentemente"
    when (state.deleteAccountStep) {
        ResetConfirmationStep.NONE -> Unit

        ResetConfirmationStep.FIRST_WARNING -> {
            AlertDialog(
                onDismissRequest = viewModel::onCancelDeleteAccount,
                title = { Text("Excluir conta permanentemente?") },
                text = {
                    Text("Sua conta Firebase (e-mail/Google no Mashle), seu @usuario, suas amizades e todos os seus dados de saúde locais e na nuvem serão apagados permanentemente.")
                },
                confirmButton = {
                    TextButton(onClick = viewModel::onAdvanceDeleteAccountConfirmation) {
                        Text(
                            text = "Continuar",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::onCancelDeleteAccount) {
                        Text("Cancelar")
                    }
                }
            )
        }

        ResetConfirmationStep.FINAL_CONFIRMATION -> {
            AlertDialog(
                onDismissRequest = viewModel::onCancelDeleteAccount,
                title = { Text("Última confirmação") },
                text = {
                    Text("Esta ação não pode ser desfeita. Deseja excluir permanentemente sua conta e todos os dados vinculados a ela?")
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isDeletingAccount,
                        onClick = viewModel::onConfirmDeleteAccount
                    ) {
                        Text(
                            text = if (state.isDeletingAccount) "Excluindo conta..." else "Excluir conta",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !state.isDeletingAccount,
                        onClick = viewModel::onCancelDeleteAccount
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
