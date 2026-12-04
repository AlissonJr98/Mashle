package com.mashle.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.model.AuthUser
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.reminder.ReminderScheduleCalculator
import com.mashle.app.domain.reminder.ReminderScheduler
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.SyncStatus
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ReportFormatter
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.ValidationResult
import com.mashle.app.domain.widget.WidgetSnapshot
import com.mashle.app.domain.widget.WidgetUpdater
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
    val showEditGoalDialog: Boolean = false,
    val goalInput: String = "",
    val goalError: String? = null,
    val isSavingGoal: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val signedOut: Boolean = false,
    val resetStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isResetting: Boolean = false,
    val dataCleared: Boolean = false,
    val deleteAccountStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isDeletingAccount: Boolean = false,
    val accountDeleted: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

private data class SettingsDialogState(
    val showEditGoalDialog: Boolean = false,
    val goalInput: String = "",
    val goalError: String? = null,
    val isSavingGoal: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val signedOut: Boolean = false,
    val resetStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isResetting: Boolean = false,
    val dataCleared: Boolean = false,
    val deleteAccountStep: ResetConfirmationStep = ResetConfirmationStep.NONE,
    val isDeletingAccount: Boolean = false,
    val accountDeleted: Boolean = false,
    val isExporting: Boolean = false,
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
    private val widgetUpdater: WidgetUpdater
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
            showEditGoalDialog = dialog.showEditGoalDialog,
            goalInput = dialog.goalInput,
            goalError = dialog.goalError,
            isSavingGoal = dialog.isSavingGoal,
            showSignOutDialog = dialog.showSignOutDialog,
            signedOut = dialog.signedOut,
            resetStep = dialog.resetStep,
            isResetting = dialog.isResetting,
            dataCleared = dialog.dataCleared,
            deleteAccountStep = dialog.deleteAccountStep,
            isDeletingAccount = dialog.isDeletingAccount,
            accountDeleted = dialog.accountDeleted,
            isExporting = dialog.isExporting,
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

    fun onOpenEditGoalDialog() {
        val currentState = uiState.value
        val profile = currentState.userProfile ?: return
        val displayGoal = UnitConverter.toDisplayWeight(
            weightKg = profile.targetWeightKg,
            unit = currentState.preferences.weightUnit
        )
        dialogState.update {
            it.copy(
                showEditGoalDialog = true,
                goalInput = UnitConverter.formatDecimal(displayGoal, 1),
                goalError = null,
                statusMessage = null
            )
        }
    }

    fun onGoalInputChange(value: String) {
        if (value.length <= 10) {
            dialogState.update { it.copy(goalInput = value, goalError = null) }
        }
    }

    fun onDismissEditGoalDialog() {
        if (!dialogState.value.isSavingGoal) {
            dialogState.update { it.copy(showEditGoalDialog = false, goalError = null) }
        }
    }

    fun onSaveGoal() {
        val state = uiState.value
        val currentProfile = state.userProfile ?: return
        if (state.isSavingGoal) return

        val validation = InputValidator.validateWeight(
            raw = state.goalInput,
            unit = state.preferences.weightUnit,
            fieldLabel = "peso meta"
        )

        if (validation is ValidationResult.Invalid) {
            dialogState.update { it.copy(goalError = validation.errorMessage) }
            return
        }

        val newGoalKg = (validation as ValidationResult.Valid).value
        viewModelScope.launch {
            dialogState.update { it.copy(isSavingGoal = true, goalError = null) }
            try {
                val updatedProfile = currentProfile.copy(targetWeightKg = newGoalKg)
                userProfileRepository.saveProfile(updatedProfile)
                cloudSyncRepository.pushProfile(updatedProfile)
                dialogState.update {
                    it.copy(
                        isSavingGoal = false,
                        showEditGoalDialog = false,
                        statusMessage = "Meta atualizada com sucesso."
                    )
                }
            } catch (_: Exception) {
                dialogState.update {
                    it.copy(
                        isSavingGoal = false,
                        goalError = "Não foi possível atualizar sua meta agora."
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
