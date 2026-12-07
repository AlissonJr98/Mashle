package com.mashle.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.export.ExportResult
import com.mashle.app.domain.export.ShareCardData
import com.mashle.app.domain.export.ShareCardExporter
import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.AchievementSummary
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.SocialProfileSaveResult
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.AchievementEngine
import com.mashle.app.domain.util.ChallengesCalculator
import com.mashle.app.domain.util.ConsistencyChallenge
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ValidationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val displayName: String = "",
    val email: String = "",
    val socialProfile: SocialProfile? = null,
    val achievements: AchievementSummary = AchievementSummary(
        items = emptyList(),
        currentStreakDays = 0,
        longestStreakDays = 0,
        goalProgressPercent = null,
        totalWeightDeltaKg = null,
        latestWeightKg = null
    ),
    val weightUnit: WeightUnit = WeightUnit.KG,
    val challenges: List<ConsistencyChallenge> = emptyList(),
    val receivedCheers: List<AchievementCheer> = emptyList(),
    val showEditDialog: Boolean = false,
    val usernameInput: String = "",
    val displayNameInput: String = "",
    val bioInput: String = "",
    val avatarColorInput: Int = 0,
    val usernameError: String? = null,
    val displayNameError: String? = null,
    val isSaving: Boolean = false,
    val isSharingCard: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

private data class ProfileEditorState(
    val showEditDialog: Boolean = false,
    val usernameInput: String = "",
    val displayNameInput: String = "",
    val bioInput: String = "",
    val avatarColorInput: Int = 0,
    val usernameError: String? = null,
    val displayNameError: String? = null,
    val isSaving: Boolean = false,
    val isSharingCard: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel da aba Perfil:
 * - Gerencia @usuario, nome de exibição, bio e avatar.
 * - Controla o que o usuário escolhe compartilhar ou esconder dos amigos.
 * - Calcula e exibe todas as conquistas (badges) e sequência de dias.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val weightRepository: WeightRepository,
    private val measurementRepository: MeasurementRepository,
    private val preferencesRepository: PreferencesRepository,
    private val socialProfileRepository: SocialProfileRepository,
    friendsRepository: FriendsRepository,
    private val shareCardExporter: ShareCardExporter
) : ViewModel() {

    private val editorState = MutableStateFlow(ProfileEditorState())

    private val receivedCheersFlow = authRepository.observeCurrentUser().flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else friendsRepository.observeCheersForFriend(user.uid)
    }

    private val metricsFlow = combine(
        userProfileRepository.observeProfile(),
        weightRepository.observeAll(),
        measurementRepository.observeAll(),
        preferencesRepository.observePreferences()
    ) { profile, weights, measurements, prefs ->
        val summary = AchievementEngine.evaluate(
            profile = profile,
            weights = weights,
            measurements = measurements
        )
        val challenges = ChallengesCalculator.evaluateChallenges(
            weights = weights,
            measurements = measurements,
            workoutDatesIso = prefs.workoutDatesIso,
            hydrationGoalDatesIso = prefs.hydrationGoalDatesIso
        )
        ProfileMetricsPayload(profile, summary, prefs.weightUnit, challenges)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        metricsFlow,
        socialProfileRepository.observeMySocialProfile(),
        receivedCheersFlow,
        editorState
    ) { metrics, socialProfile, receivedCheers, editor ->
        val authUser = authRepository.getCurrentUser()
        val resolvedName = socialProfile?.displayName
            ?: metrics.profile?.name
            ?: authUser?.displayName
            ?: "Usuário Mashle"

        ProfileUiState(
            displayName = resolvedName,
            email = authUser?.email.orEmpty(),
            socialProfile = socialProfile,
            achievements = metrics.summary,
            weightUnit = metrics.weightUnit,
            challenges = metrics.challenges,
            receivedCheers = receivedCheers,
            showEditDialog = editor.showEditDialog,
            usernameInput = editor.usernameInput,
            displayNameInput = editor.displayNameInput,
            bioInput = editor.bioInput,
            avatarColorInput = editor.avatarColorInput,
            usernameError = editor.usernameError,
            displayNameError = editor.displayNameError,
            isSaving = editor.isSaving,
            isSharingCard = editor.isSharingCard,
            feedbackMessage = editor.feedbackMessage,
            errorMessage = editor.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun onOpenEditProfile() {
        val current = uiState.value
        val existing = current.socialProfile
        val suggestedUsername = existing?.username ?: suggestUsername(current.displayName)
        editorState.update {
            it.copy(
                showEditDialog = true,
                usernameInput = suggestedUsername,
                displayNameInput = existing?.displayName ?: current.displayName,
                bioInput = existing?.bio.orEmpty(),
                avatarColorInput = existing?.avatarColorIndex ?: 0,
                usernameError = null,
                displayNameError = null,
                errorMessage = null,
                feedbackMessage = null
            )
        }
    }

    fun onDismissEditProfile() {
        if (!editorState.value.isSaving) {
            editorState.update { it.copy(showEditDialog = false, usernameError = null, displayNameError = null) }
        }
    }

    fun onUsernameChange(value: String) {
        if (value.length <= 21) {
            editorState.update { it.copy(usernameInput = value, usernameError = null, errorMessage = null) }
        }
    }

    fun onDisplayNameChange(value: String) {
        if (value.length <= 60) {
            editorState.update { it.copy(displayNameInput = value, displayNameError = null, errorMessage = null) }
        }
    }

    fun onBioChange(value: String) {
        if (value.length <= 120) {
            editorState.update { it.copy(bioInput = value, errorMessage = null) }
        }
    }

    fun onAvatarColorSelected(index: Int) {
        editorState.update { it.copy(avatarColorInput = index.coerceIn(0, 5)) }
    }

    fun onSaveProfile() {
        val state = uiState.value
        if (state.isSaving) return

        val usernameResult = InputValidator.validateUsername(state.usernameInput)
        val nameResult = InputValidator.validateName(state.displayNameInput)

        val usernameError = (usernameResult as? ValidationResult.Invalid)?.errorMessage
        val nameError = (nameResult as? ValidationResult.Invalid)?.errorMessage
        if (usernameError != null || nameError != null) {
            editorState.update {
                it.copy(usernameError = usernameError, displayNameError = nameError)
            }
            return
        }

        val privacy = state.socialProfile?.privacy ?: SocialPrivacySettings()
        viewModelScope.launch {
            editorState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            when (
                val result = socialProfileRepository.saveProfileDetails(
                    username = (usernameResult as ValidationResult.Valid).value,
                    displayName = (nameResult as ValidationResult.Valid).value,
                    bio = state.bioInput,
                    avatarColorIndex = state.avatarColorInput,
                    privacy = privacy,
                    achievementSummary = state.achievements
                )
            ) {
                is SocialProfileSaveResult.Success -> editorState.update {
                    it.copy(
                        isSaving = false,
                        showEditDialog = false,
                        feedbackMessage = "Perfil @${result.profile.username} salvo e sincronizado!"
                    )
                }

                is SocialProfileSaveResult.Error -> editorState.update {
                    it.copy(isSaving = false, usernameError = result.message)
                }
            }
        }
    }

    fun onPrivacyChanged(transform: SocialPrivacySettings.() -> SocialPrivacySettings) {
        val state = uiState.value
        val existing = state.socialProfile
        if (existing == null) {
            editorState.update {
                it.copy(
                    errorMessage = "Crie seu @usuario tocando em \"Configurar perfil\" para ativar o compartilhamento com amigos."
                )
            }
            return
        }

        val updatedPrivacy = existing.privacy.transform()
        viewModelScope.launch {
            editorState.update { it.copy(errorMessage = null, feedbackMessage = null) }
            when (
                val result = socialProfileRepository.updatePrivacy(
                    privacy = updatedPrivacy,
                    achievementSummary = state.achievements
                )
            ) {
                is SocialProfileSaveResult.Success -> editorState.update {
                    it.copy(feedbackMessage = "Preferências de privacidade atualizadas.")
                }

                is SocialProfileSaveResult.Error -> editorState.update {
                    it.copy(errorMessage = result.message)
                }
            }
        }
    }

    fun onShareAchievementCard(specificBadge: AchievementId? = null) {
        val state = uiState.value
        if (state.isSharingCard) return

        val highlightBadge = specificBadge
            ?: state.achievements.items.lastOrNull { it.unlocked }?.id

        val privacy = state.socialProfile?.privacy ?: SocialPrivacySettings()
        val data = ShareCardData(
            displayName = state.displayName,
            username = state.socialProfile?.username,
            badgeEmoji = highlightBadge?.badgeEmoji ?: "🔥",
            badgeTitle = highlightBadge?.titlePtBr ?: "Jornada no Mashle",
            badgeDescription = highlightBadge?.descriptionPtBr
                ?: "Mantendo foco e constância todos os dias!",
            streakDays = state.achievements.currentStreakDays,
            unlockedCount = state.achievements.unlockedCount,
            totalAchievements = state.achievements.items.size.coerceAtLeast(1),
            goalProgressPercent = if (privacy.shareProgressPercent) {
                state.achievements.goalProgressPercent
            } else {
                null
            }
        )

        viewModelScope.launch {
            editorState.update { it.copy(isSharingCard = true, feedbackMessage = null, errorMessage = null) }
            when (val result = shareCardExporter.shareAchievementCard(data)) {
                is ExportResult.Success -> editorState.update {
                    it.copy(isSharingCard = false, feedbackMessage = result.message)
                }
                is ExportResult.Error -> editorState.update {
                    it.copy(isSharingCard = false, errorMessage = result.message)
                }
            }
        }
    }

    private fun suggestUsername(name: String): String {
        val base = name.lowercase()
            .replace(" ", "_")
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
            .take(16)
        return if (base.length >= 3) base else "mashle_user"
    }
}

private data class ProfileMetricsPayload(
    val profile: com.mashle.app.domain.model.UserProfile?,
    val summary: AchievementSummary,
    val weightUnit: WeightUnit,
    val challenges: List<ConsistencyChallenge>
)
