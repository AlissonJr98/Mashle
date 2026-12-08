package com.mashle.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.health.HealthConnectExportResult
import com.mashle.app.domain.health.HealthConnectSyncHelper
import com.mashle.app.domain.health.HealthConnectSyncResult
import com.mashle.app.domain.health.ImportedHealthWeight
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.model.AuthUser
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.reminder.ReminderScheduleCalculator
import com.mashle.app.domain.reminder.ReminderScheduler
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.ProgressPhotoRepository
import com.mashle.app.domain.repository.SyncStatus
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.CsvImporter
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ReportFormatter
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.ValidationResult
import com.mashle.app.domain.widget.WidgetSnapshot
import com.mashle.app.domain.widget.WidgetUpdater
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ResetConfirmationStep {
    NONE,
    FIRST_WARNING,
    FINAL_CONFIRMATION
}

data class SettingsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val authUser: AuthUser? = null,
    val userProfile: UserProfile? = null,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val showEditProfileDialog: Boolean = false,
    val nameInput: String = "",
    val birthDateInput: String = "",
    val sexInput: Sex = Sex.OTHER,
    val heightInput: String = "",
    val goalInput: String = "",
    val nameError: String? = null,
    val birthDateError: String? = null,
    val heightError: String? = null,
    val goalError: String? = null,
    val isSavingProfile: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val signedOut: Boolean = false,
    val resetStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isResetting: Boolean = false,
    val dataCleared: Boolean = false,
    val deleteAccountStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isDeletingAccount: Boolean = false,
    val accountDeleted: Boolean = false,
    val isExporting: Boolean = false,
    val isImportingCsv: Boolean = false,
    val isSyncingHealthConnect: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

private data class SettingsDialogState(
    val showEditProfileDialog: Boolean = false,
    val nameInput: String = "",
    val birthDateInput: String = "",
    val sexInput: Sex = Sex.OTHER,
    val heightInput: String = "",
    val goalInput: String = "",
    val nameError: String? = null,
    val birthDateError: String? = null,
    val heightError: String? = null,
    val goalError: String? = null,
    val isSavingProfile: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val signedOut: Boolean = false,
    val resetStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isResetting: Boolean = false,
    val dataCleared: Boolean = false,
    val deleteAccountStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isDeletingAccount: Boolean = false,
    val accountDeleted: Boolean = false,
    val isExporting: Boolean = false,
    val isImportingCsv: Boolean = false,
    val isSyncingHealthConnect: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel da tela de Configurações:
 * - Conta autenticada (E-mail / Google) e encerramento de sessão.
 * - Alteração de unidades (kg/lb e cm/in) com atualização imediata em todo o app.
 * - Alteração de tema (Sistema, Claro e Escuro).
 * - Edição da meta de peso com validação.
 * - Exportação local de relatório em CSV e PDF.
 * - Exclusão total dos dados e exclusão permanente da conta.
 */
class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val preferencesRepository: PreferencesRepository,
    private val userProfileRepository: UserProfileRepository,
    private val weightRepository: WeightRepository,
    private val measurementRepository: MeasurementRepository,
    private val reportExporter: ReportExporter,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater,
    private val progressPhotoRepository: ProgressPhotoRepository
) : ViewModel() {

    private val dialogState = MutableStateFlow(SettingsDialogState())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.observePreferences(),
        authRepository.observeCurrentUser(),
        userProfileRepository.observeProfile(),
        cloudSyncRepository.syncStatus,
        dialogState
    ) { prefs, authUser, profile, syncStatus, dialog ->
        SettingsUiState(
            preferences = prefs,
            authUser = authUser,
            userProfile = profile,
            syncStatus = syncStatus,
            showEditProfileDialog = dialog.showEditProfileDialog,
            nameInput = dialog.nameInput,
            birthDateInput = dialog.birthDateInput,
            sexInput = dialog.sexInput,
            heightInput = dialog.heightInput,
            goalInput = dialog.goalInput,
            nameError = dialog.nameError,
            birthDateError = dialog.birthDateError,
            heightError = dialog.heightError,
            goalError = dialog.goalError,
            isSavingProfile = dialog.isSavingProfile,
            showSignOutDialog = dialog.showSignOutDialog,
            signedOut = dialog.signedOut,
            resetStep = dialog.resetStep,
            isResetting = dialog.isResetting,
            dataCleared = dialog.dataCleared,
            deleteAccountStep = dialog.deleteAccountStep,
            isDeletingAccount = dialog.isDeletingAccount,
            accountDeleted = dialog.accountDeleted,
            isExporting = dialog.isExporting,
            isImportingCsv = dialog.isImportingCsv,
            isSyncingHealthConnect = dialog.isSyncingHealthConnect,
            statusMessage = dialog.statusMessage,
            errorMessage = dialog.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            preferences = preferencesRepository.getPreferences(),
            authUser = authRepository.getCurrentUser(),
            syncStatus = cloudSyncRepository.syncStatus.value
        )
    )

    fun onThemeModeChange(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun onWeightUnitChange(unit: WeightUnit) {
        preferencesRepository.setWeightUnit(unit)
    }

    fun onLengthUnitChange(unit: LengthUnit) {
        preferencesRepository.setLengthUnit(unit)
    }

    fun onBiometricLockConfirmed(enabled: Boolean) {
        preferencesRepository.setBiometricLockEnabled(enabled)
        if (enabled) {
            widgetUpdater.update(
                WidgetSnapshot(
                    weightLabel = "",
                    goalLabel = "",
                    progressPercent = 0,
                    isPrivateLocked = true
                )
            )
        }
        dialogState.update {
            it.copy(
                statusMessage = if (enabled) {
                    "Bloqueio por biometria/PIN ativado."
                } else {
                    "Bloqueio por biometria/PIN desativado."
                }
            )
        }
    }

    fun onBiometricError(message: String) {
        dialogState.update { it.copy(statusMessage = null, errorMessage = message) }
    }

    fun onReminderToggle(enabled: Boolean) {
        val prefs = preferencesRepository.getPreferences()
        preferencesRepository.setReminderConfig(
            enabled = enabled,
            hour = prefs.reminderHour,
            minute = prefs.reminderMinute,
            daysOfWeek = prefs.reminderDaysOfWeek
        )
        if (enabled) {
            reminderScheduler.schedule(prefs.reminderHour, prefs.reminderMinute, prefs.reminderDaysOfWeek)
            val summary = ReminderScheduleCalculator.formatSummary(
                prefs.reminderHour,
                prefs.reminderMinute,
                prefs.reminderDaysOfWeek
            )
            dialogState.update {
                it.copy(statusMessage = "Lembrete ativado: $summary.", errorMessage = null)
            }
        } else {
            reminderScheduler.cancel()
            dialogState.update {
                it.copy(statusMessage = "Lembrete local desativado.", errorMessage = null)
            }
        }
    }

    fun onReminderPermissionDenied() {
        dialogState.update {
            it.copy(
                statusMessage = null,
                errorMessage = "Permita notificações nas configurações do aparelho para ativar os lembretes."
            )
        }
    }

    fun onReminderTimeSelected(hour: Int, minute: Int) {
        val prefs = preferencesRepository.getPreferences()
        preferencesRepository.setReminderConfig(
            enabled = prefs.reminderEnabled,
            hour = hour,
            minute = minute,
            daysOfWeek = prefs.reminderDaysOfWeek
        )
        if (prefs.reminderEnabled) {
            reminderScheduler.schedule(hour, minute, prefs.reminderDaysOfWeek)
        }
    }

    fun onReminderStepMinutes(deltaMinutes: Int) {
        val prefs = preferencesRepository.getPreferences()
        val total = (prefs.reminderHour * 60 + prefs.reminderMinute + deltaMinutes + 24 * 60) % (24 * 60)
        onReminderTimeSelected(hour = total / 60, minute = total % 60)
    }

    fun onReminderDayToggle(dayOfWeek: Int) {
        val prefs = preferencesRepository.getPreferences()
        val current = prefs.reminderDaysOfWeek
        val updated = if (dayOfWeek in current) {
            if (current.size <= 1) return // Mantém pelo menos 1 dia selecionado
            current - dayOfWeek
        } else {
            current + dayOfWeek
        }
        preferencesRepository.setReminderConfig(
            enabled = prefs.reminderEnabled,
            hour = prefs.reminderHour,
            minute = prefs.reminderMinute,
            daysOfWeek = updated
        )
        if (prefs.reminderEnabled) {
            reminderScheduler.schedule(prefs.reminderHour, prefs.reminderMinute, updated)
        }
    }

    fun onReminderSkipIfLoggedToggle(enabled: Boolean) {
        preferencesRepository.setReminderSkipIfLoggedToday(enabled)
        dialogState.update {
            it.copy(
                statusMessage = if (enabled) {
                    "Lembrete inteligente ativado: pula automaticamente se você já registrou o peso no dia."
                } else {
                    "O lembrete tocará sempre nos horários marcados."
                },
                errorMessage = null
            )
        }
    }

    fun onTestReminderClick() {
        val sent = reminderScheduler.sendTestNotification()
        dialogState.update {
            if (sent) {
                it.copy(
                    statusMessage = "Notificação de teste enviada! Verifique sua barra de notificações.",
                    errorMessage = null
                )
            } else {
                it.copy(
                    statusMessage = null,
                    errorMessage = "Não foi possível enviar a notificação de teste. Verifique se as notificações estão permitidas."
                )
            }
        }
    }

    fun onRequestSignOut() {
        dialogState.update { it.copy(showSignOutDialog = true, statusMessage = null) }
    }

    fun onCancelSignOut() {
        dialogState.update { it.copy(showSignOutDialog = false) }
    }

    fun onConfirmSignOut() {
        dialogState.update { it.copy(showSignOutDialog = false) }
        viewModelScope.launch {
            // Sincroniza pendências antes de sair e limpa o banco local para isolar contas diferentes no mesmo aparelho
            cloudSyncRepository.syncAll()
            reminderScheduler.cancel()
            widgetUpdater.clear()
            progressPhotoRepository.deleteAll()
            weightRepository.deleteAll()
            measurementRepository.deleteAll()
            userProfileRepository.deleteProfile()
            preferencesRepository.setOnboardingCompleted(false)
            authRepository.signOut()
            dialogState.update { it.copy(signedOut = true) }
        }
    }

    fun onSyncNowClick() {
        viewModelScope.launch {
            cloudSyncRepository.syncAll()
        }
    }

    fun onExportCsvClick() {
        if (dialogState.value.isExporting) return
        viewModelScope.launch {
            dialogState.update { it.copy(isExporting = true, statusMessage = null, errorMessage = null) }
            val profile = userProfileRepository.getProfile()
            val weights = weightRepository.observeAll().first()
            val measurements = measurementRepository.observeAll().first()
            val prefs = preferencesRepository.getPreferences()

            if (weights.isEmpty() && measurements.isEmpty()) {
                dialogState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = "Registre pelo menos um peso ou medida antes de exportar o relatório."
                    )
                }
                return@launch
            }

            val csv = ReportFormatter.buildCsv(profile, weights, measurements, prefs)
            when (val result = reportExporter.exportCsv(csv, "mashle_relatorio.csv")) {
                is ExportResult.Success -> dialogState.update {
                    it.copy(isExporting = false, statusMessage = result.message)
                }
                is ExportResult.Error -> dialogState.update {
                    it.copy(isExporting = false, errorMessage = result.message)
                }
            }
        }
    }

    fun onExportPdfClick() {
        if (dialogState.value.isExporting) return
        viewModelScope.launch {
            dialogState.update { it.copy(isExporting = true, statusMessage = null, errorMessage = null) }
            val profile = userProfileRepository.getProfile()
            val weights = weightRepository.observeAll().first()
            val measurements = measurementRepository.observeAll().first()
            val prefs = preferencesRepository.getPreferences()

            if (weights.isEmpty() && measurements.isEmpty()) {
                dialogState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = "Registre pelo menos um peso ou medida antes de exportar o relatório."
                    )
                }
                return@launch
            }

            val pdfData = ReportFormatter.buildPdfReportData(profile, weights, measurements, prefs)
            when (val result = reportExporter.exportPdf(pdfData, "mashle_relatorio.pdf")) {
                is ExportResult.Success -> dialogState.update {
                    it.copy(isExporting = false, statusMessage = result.message)
                }
                is ExportResult.Error -> dialogState.update {
                    it.copy(isExporting = false, errorMessage = result.message)
                }
            }
        }
    }

    fun onImportCsvError(message: String) {
        dialogState.update { it.copy(statusMessage = null, errorMessage = message) }
    }

    fun onImportCsvContent(rawCsv: String) {
        if (dialogState.value.isImportingCsv) return
        viewModelScope.launch {
            dialogState.update { it.copy(isImportingCsv = true, statusMessage = null, errorMessage = null) }
            try {
                val prefs = preferencesRepository.getPreferences()
                val parsed = CsvImporter.parse(
                    rawCsv = rawCsv,
                    defaultWeightUnit = prefs.weightUnit,
                    defaultLengthUnit = prefs.lengthUnit
                )
                if (parsed.weights.isEmpty() && parsed.measurements.isEmpty()) {
                    dialogState.update {
                        it.copy(
                            isImportingCsv = false,
                            errorMessage = "Nenhum registro válido de peso ou medidas foi encontrado neste arquivo CSV."
                        )
                    }
                    return@launch
                }

                val existingWeights = weightRepository.observeAll().first()
                val existingMeasurements = measurementRepository.observeAll().first()

                var importedWeightsCount = 0
                parsed.weights.forEach { candidate ->
                    val isDuplicate = existingWeights.any { existing ->
                        abs(existing.recordedAtEpochMillis - candidate.recordedAtEpochMillis) <= 60_000L &&
                            abs(existing.weightKg - candidate.weightKg) <= 0.05
                    }
                    if (!isDuplicate) {
                        val id = weightRepository.insert(candidate)
                        cloudSyncRepository.pushWeight(candidate.copy(id = id))
                        importedWeightsCount++
                    }
                }

                var importedMeasurementsCount = 0
                parsed.measurements.forEach { candidate ->
                    val isDuplicate = existingMeasurements.any { existing ->
                        abs(existing.recordedAtEpochMillis - candidate.recordedAtEpochMillis) <= 60_000L
                    }
                    if (!isDuplicate) {
                        val id = measurementRepository.insert(candidate)
                        cloudSyncRepository.pushMeasurement(candidate.copy(id = id))
                        importedMeasurementsCount++
                    }
                }

                val summary = if (importedWeightsCount == 0 && importedMeasurementsCount == 0) {
                    "Todos os registros deste CSV já estavam no seu histórico."
                } else {
                    "Importação concluída: $importedWeightsCount peso(s) e $importedMeasurementsCount medida(s) adicionados!"
                }
                dialogState.update {
                    it.copy(isImportingCsv = false, statusMessage = summary, errorMessage = null)
                }
            } catch (_: Exception) {
                dialogState.update {
                    it.copy(
                        isImportingCsv = false,
                        errorMessage = "Não foi possível importar o arquivo CSV selecionado."
                    )
                }
            }
        }
    }

    fun onHealthConnectSyncStarted() {
        dialogState.update {
            it.copy(
                isSyncingHealthConnect = true,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun onHealthConnectSyncResult(result: HealthConnectSyncResult) {
        when (result) {
            is HealthConnectSyncResult.Unavailable -> {
                dialogState.update {
                    it.copy(
                        isSyncingHealthConnect = false,
                        errorMessage = result.reason
                    )
                }
            }

            is HealthConnectSyncResult.Error -> {
                dialogState.update {
                    it.copy(
                        isSyncingHealthConnect = false,
                        errorMessage = result.message
                    )
                }
            }

            is HealthConnectSyncResult.Success -> {
                viewModelScope.launch {
                    try {
                        val existingWeights = weightRepository.observeAll().first()
                        val newWeights = HealthConnectSyncHelper.filterNewWeightsForImport(
                            incoming = result.weights,
                            existingLocal = existingWeights
                        )
                        var importedCount = 0
                        newWeights.forEach { imported ->
                            val entry = WeightEntry(
                                id = 0L,
                                weightKg = imported.weightKg,
                                recordedAtEpochMillis = imported.recordedAtEpochMillis,
                                note = "Importado via Health Connect"
                            )
                            val id = weightRepository.insert(entry)
                            preferencesRepository.markWeightLoggedDateIso(
                                DateTimeUtils.formatDateIso(entry.recordedAtEpochMillis)
                            )
                            cloudSyncRepository.pushWeight(entry.copy(id = id))
                            importedCount++
                        }

                        val message = when {
                            result.weights.isEmpty() ->
                                "Nenhuma pesagem encontrada no Health Connect nos últimos 180 dias."
                            importedCount == 0 ->
                                "Todas as pesagens do Health Connect já estavam sincronizadas."
                            else ->
                                "$importedCount pesagem(ns) importada(s) do Health Connect com sucesso!"
                        }
                        dialogState.update {
                            it.copy(
                                isSyncingHealthConnect = false,
                                statusMessage = message,
                                errorMessage = null
                            )
                        }
                    } catch (_: Exception) {
                        dialogState.update {
                            it.copy(
                                isSyncingHealthConnect = false,
                                errorMessage = "Não foi possível salvar as pesagens importadas do Health Connect."
                            )
                        }
                    }
                }
            }
        }
    }

    fun onExportToHealthConnectClick(
        exportAction: (List<ImportedHealthWeight>, (HealthConnectExportResult) -> Unit) -> Unit
    ) {
        if (dialogState.value.isSyncingHealthConnect) return
        viewModelScope.launch {
            dialogState.update {
                it.copy(isSyncingHealthConnect = true, statusMessage = null, errorMessage = null)
            }
            val cutoff180d = DateTimeUtils.nowEpochMillis() - (180L * 24L * 60L * 60L * 1000L)
            val candidates = weightRepository.observeAll().first()
                .filter { it.recordedAtEpochMillis >= cutoff180d }
                .map {
                    ImportedHealthWeight(
                        weightKg = it.weightKg,
                        recordedAtEpochMillis = it.recordedAtEpochMillis
                    )
                }

            if (candidates.isEmpty()) {
                dialogState.update {
                    it.copy(
                        isSyncingHealthConnect = false,
                        errorMessage = "Registre pelo menos um peso recente antes de enviar para o Health Connect."
                    )
                }
                return@launch
            }

            exportAction(candidates) { exportResult ->
                when (exportResult) {
                    is HealthConnectExportResult.Unavailable -> {
                        dialogState.update {
                            it.copy(isSyncingHealthConnect = false, errorMessage = exportResult.reason)
                        }
                    }

                    is HealthConnectExportResult.Error -> {
                        dialogState.update {
                            it.copy(isSyncingHealthConnect = false, errorMessage = exportResult.message)
                        }
                    }

                    is HealthConnectExportResult.Success -> {
                        val msg = if (exportResult.exportedCount == 0) {
                            "Todas as suas pesagens recentes já estão sincronizadas no Health Connect."
                        } else {
                            "${exportResult.exportedCount} pesagem(ns) enviada(s) para o Health Connect!"
                        }
                        dialogState.update {
                            it.copy(
                                isSyncingHealthConnect = false,
                                statusMessage = msg,
                                errorMessage = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun onOpenEditProfileDialog() {
        val currentState = uiState.value
        val profile = currentState.userProfile ?: return
        val displayGoal = UnitConverter.toDisplayWeight(
            weightKg = profile.targetWeightKg,
            unit = currentState.preferences.weightUnit
        )
        val displayHeight = UnitConverter.toDisplayLength(
            lengthCm = profile.heightCm,
            unit = currentState.preferences.lengthUnit
        )
        dialogState.update {
            it.copy(
                showEditProfileDialog = true,
                nameInput = profile.name,
                birthDateInput = InputValidator.formatIsoDateToBr(profile.birthDateIso),
                sexInput = profile.sex,
                heightInput = UnitConverter.formatDecimal(displayHeight, 1),
                goalInput = UnitConverter.formatDecimal(displayGoal, 1),
                nameError = null,
                birthDateError = null,
                heightError = null,
                goalError = null,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun onProfileNameChange(value: String) {
        if (value.length <= 60) {
            dialogState.update { it.copy(nameInput = value, nameError = null) }
        }
    }

    fun onProfileBirthDateChange(value: String) {
        val formatted = DateTimeUtils.formatDateTyping(dialogState.value.birthDateInput, value)
        dialogState.update { it.copy(birthDateInput = formatted, birthDateError = null) }
    }

    fun onProfileSexChange(sex: Sex) {
        dialogState.update { it.copy(sexInput = sex) }
    }

    fun onProfileHeightChange(value: String) {
        if (value.length <= 10) {
            dialogState.update { it.copy(heightInput = value, heightError = null) }
        }
    }

    fun onGoalInputChange(value: String) {
        if (value.length <= 10) {
            dialogState.update { it.copy(goalInput = value, goalError = null) }
        }
    }

    fun onDismissEditProfileDialog() {
        if (!dialogState.value.isSavingProfile) {
            dialogState.update { it.copy(showEditProfileDialog = false) }
        }
    }

    fun onSaveProfileDetails() {
        val state = uiState.value
        if (state.isSavingProfile) return

        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val nameResult = InputValidator.validateName(state.nameInput)
        val birthResult = InputValidator.validateBirthDate(state.birthDateInput, today)
        val heightResult = InputValidator.validateHeight(state.heightInput, state.preferences.lengthUnit)
        val goalResult = InputValidator.validateWeight(
            raw = state.goalInput,
            unit = state.preferences.weightUnit,
            fieldLabel = "peso meta"
        )

        val nameErr = (nameResult as? ValidationResult.Invalid)?.errorMessage
        val birthErr = (birthResult as? ValidationResult.Invalid)?.errorMessage
        val heightErr = (heightResult as? ValidationResult.Invalid)?.errorMessage
        val goalErr = (goalResult as? ValidationResult.Invalid)?.errorMessage

        if (nameErr != null || birthErr != null || heightErr != null || goalErr != null) {
            dialogState.update {
                it.copy(
                    nameError = nameErr,
                    birthDateError = birthErr,
                    heightError = heightErr,
                    goalError = goalErr
                )
            }
            return
        }

        val updatedProfile = UserProfile(
            name = (nameResult as ValidationResult.Valid).value,
            birthDateIso = (birthResult as ValidationResult.Valid).value,
            sex = state.sexInput,
            heightCm = (heightResult as ValidationResult.Valid).value,
            targetWeightKg = (goalResult as ValidationResult.Valid).value
        )

        viewModelScope.launch {
            dialogState.update { it.copy(isSavingProfile = true) }
            try {
                userProfileRepository.saveProfile(updatedProfile)
                cloudSyncRepository.pushProfile(updatedProfile)
                dialogState.update {
                    it.copy(
                        isSavingProfile = false,
                        showEditProfileDialog = false,
                        statusMessage = "Perfil e meta atualizados com sucesso!"
                    )
                }
            } catch (_: Exception) {
                dialogState.update {
                    it.copy(
                        isSavingProfile = false,
                        goalError = "Não foi possível atualizar seu perfil agora."
                    )
                }
            }
        }
    }

    fun onStartResetAllData() {
        dialogState.update {
            it.copy(
                resetStep = ResetConfirmationStep.FIRST_WARNING,
                statusMessage = null
            )
        }
    }

    fun onAdvanceResetConfirmation() {
        dialogState.update {
            it.copy(resetStep = ResetConfirmationStep.FINAL_CONFIRMATION)
        }
    }

    fun onCancelReset() {
        if (!dialogState.value.isResetting) {
            dialogState.update { it.copy(resetStep = ResetConfirmationStep.NONE) }
        }
    }

    fun onConfirmResetAllData() {
        if (dialogState.value.isResetting) return
        viewModelScope.launch {
            dialogState.update { it.copy(isResetting = true) }
            try {
                cloudSyncRepository.clearCloudPrivateData()
                reminderScheduler.cancel()
                widgetUpdater.clear()
                progressPhotoRepository.deleteAll()
                weightRepository.deleteAll()
                measurementRepository.deleteAll()
                userProfileRepository.deleteProfile()
                preferencesRepository.clearAll()
                dialogState.update {
                    it.copy(
                        isResetting = false,
                        resetStep = ResetConfirmationStep.NONE,
                        dataCleared = true
                    )
                }
            } catch (_: Exception) {
                dialogState.update {
                    it.copy(
                        isResetting = false,
                        resetStep = ResetConfirmationStep.NONE,
                        errorMessage = "Não foi possível apagar os dados agora. Tente novamente."
                    )
                }
            }
        }
    }

    fun onStartDeleteAccount() {
        dialogState.update {
            it.copy(
                deleteAccountStep = ResetConfirmationStep.FIRST_WARNING,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun onAdvanceDeleteAccountConfirmation() {
        dialogState.update {
            it.copy(deleteAccountStep = ResetConfirmationStep.FINAL_CONFIRMATION)
        }
    }

    fun onCancelDeleteAccount() {
        if (!dialogState.value.isDeletingAccount) {
            dialogState.update { it.copy(deleteAccountStep = ResetConfirmationStep.NONE) }
        }
    }

    fun onConfirmDeleteAccount() {
        if (dialogState.value.isDeletingAccount) return
        viewModelScope.launch {
            dialogState.update { it.copy(isDeletingAccount = true, errorMessage = null, statusMessage = null) }
            val result = authRepository.deleteAccount {
                cloudSyncRepository.clearCloudPrivateData()
            }
            when (result) {
                AuthResult.AccountDeleted -> {
                    reminderScheduler.cancel()
                    widgetUpdater.clear()
                    progressPhotoRepository.deleteAll()
                    weightRepository.deleteAll()
                    measurementRepository.deleteAll()
                    userProfileRepository.deleteProfile()
                    preferencesRepository.clearAll()
                    dialogState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountStep = ResetConfirmationStep.NONE,
                            accountDeleted = true
                        )
                    }
                }

                is AuthResult.Error -> {
                    dialogState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountStep = ResetConfirmationStep.NONE,
                            errorMessage = result.message
                        )
                    }
                }

                else -> {
                    dialogState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountStep = ResetConfirmationStep.NONE,
                            errorMessage = "Não foi possível excluir sua conta agora. Tente novamente."
                        )
                    }
                }
            }
        }
    }
}
