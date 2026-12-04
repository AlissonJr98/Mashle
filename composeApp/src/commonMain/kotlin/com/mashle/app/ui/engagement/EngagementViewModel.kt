package com.mashle.app.ui.engagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.AchievementEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel global de engajamento do Mashle:
 * - Detecta conquistas recém-desbloqueadas para disparar confete + vibração sutil.
 * - Observa convites de amizade pendentes para exibir badge (bolinha) na aba Amigos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EngagementViewModel(
    authRepository: AuthRepository,
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository,
    measurementRepository: MeasurementRepository,
    private val preferencesRepository: PreferencesRepository,
    friendsRepository: FriendsRepository
) : ViewModel() {

    private val celebrationQueue = ArrayDeque<AchievementId>()
    private val _celebratingAchievement = MutableStateFlow<AchievementId?>(null)
    val celebratingAchievement: StateFlow<AchievementId?> = _celebratingAchievement.asStateFlow()

    val pendingIncomingRequestsCount: StateFlow<Int> = authRepository.observeCurrentUser()
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(0)
            } else {
                friendsRepository.observeFriendRelations().map { list ->
                    list.count { it.isIncomingRequest }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    init {
        viewModelScope.launch {
            combine(
                authRepository.observeCurrentUser(),
                userProfileRepository.observeProfile(),
                weightRepository.observeAll(),
                measurementRepository.observeAll(),
                preferencesRepository.observePreferences()
            ) { user, profile, weights, measurements, prefs ->
                if (user == null || !prefs.onboardingCompleted) {
                    null
                } else {
                    val summary = AchievementEngine.evaluate(profile, weights, measurements)
                    val unlockedIds = summary.items.filter { it.unlocked }.map { it.id.name }.toSet()
                    Pair(unlockedIds, prefs)
                }
            }.collect { data ->
                if (data == null) return@collect
                val (unlockedIds, prefs) = data

                // Na primeira inicialização, apenas registra conquistas já existentes sem disparar confete antigo
                if (!prefs.seenAchievementsInitialized) {
                    preferencesRepository.markAchievementsSeen(unlockedIds)
                    return@collect
                }

                val newlyUnlockedNames = unlockedIds - prefs.seenAchievementIds
                if (newlyUnlockedNames.isNotEmpty()) {
                    preferencesRepository.markAchievementsSeen(newlyUnlockedNames)
                    val newlyUnlocked = AchievementId.entries.filter { it.name in newlyUnlockedNames }
                    newlyUnlocked.forEach { badge ->
                        if (badge != _celebratingAchievement.value && badge !in celebrationQueue) {
                            celebrationQueue.addLast(badge)
                        }
                    }
                    if (_celebratingAchievement.value == null && celebrationQueue.isNotEmpty()) {
                        _celebratingAchievement.value = celebrationQueue.removeFirst()
                    }
                }
            }
        }
    }

    fun onDismissCelebration() {
        _celebratingAchievement.value = if (celebrationQueue.isNotEmpty()) {
            celebrationQueue.removeFirst()
        } else {
            null
        }
    }
}
