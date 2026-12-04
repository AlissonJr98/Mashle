package com.mashle.app.ui.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.ConsistencyRankEntry
import com.mashle.app.domain.model.FriendActionResult
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.FriendshipStatus
import com.mashle.app.domain.model.FriendshipUtils
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.AchievementEngine
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ValidationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendsUiState(
    val myUid: String = "",
    val mySocialProfile: SocialProfile? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResult: SocialProfile? = null,
    val searchFeedback: String? = null,
    val incomingRequests: List<FriendRelation> = emptyList(),
    val outgoingRequests: List<FriendRelation> = emptyList(),
    val acceptedFriends: List<FriendRelation> = emptyList(),
    val consistencyRanking: List<ConsistencyRankEntry> = emptyList(),
    val cheersByFriendUid: Map<String, List<AchievementCheer>> = emptyMap(),
    val pendingRemoveFriend: FriendRelation? = null,
    val actionMessage: String? = null,
    val actionError: String? = null
)

private data class FriendsLocalState(
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResult: SocialProfile? = null,
    val searchFeedback: String? = null,
    val pendingRemoveFriend: FriendRelation? = null,
    val actionMessage: String? = null,
    val actionError: String? = null
)

private data class MyConsistencyStats(
    val displayName: String,
    val streakDays: Int,
    val unlockedCount: Int,
    val weightUnit: WeightUnit
)

/**
 * ViewModel da aba Amigos, Desafio de Constância e Feed de Conquistas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModel(
    private val authRepository: AuthRepository,
    private val socialProfileRepository: SocialProfileRepository,
    private val friendsRepository: FriendsRepository,
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository,
    measurementRepository: MeasurementRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val localState = MutableStateFlow(FriendsLocalState())
    private val relationsFlow = friendsRepository.observeFriendRelations()

    private val myStatsFlow: Flow<MyConsistencyStats> = combine(
        userProfileRepository.observeProfile(),
        weightRepository.observeAll(),
        measurementRepository.observeAll(),
        preferencesRepository.observePreferences()
    ) { profile, weights, measurements, prefs ->
        val summary = AchievementEngine.evaluate(profile, weights, measurements)
        MyConsistencyStats(
            displayName = profile?.name?.takeIf { it.isNotBlank() }
                ?: authRepository.getCurrentUser()?.displayName
                ?: "Você",
            streakDays = summary.currentStreakDays,
            unlockedCount = summary.unlockedCount,
            weightUnit = prefs.weightUnit
        )
    }

    private val cheersMapFlow: Flow<Map<String, List<AchievementCheer>>> =
        relationsFlow.flatMapLatest { relations ->
            val acceptedUids = relations
                .filter { it.status == FriendshipStatus.ACCEPTED }
                .map { it.friendUid }
            if (acceptedUids.isEmpty()) {
                flowOf(emptyMap())
            } else {
                val perFriendFlows = acceptedUids.map { uid ->
                    friendsRepository.observeCheersForFriend(uid).map { cheers -> uid to cheers }
                }
                combine(perFriendFlows) { pairs -> pairs.toMap() }
            }
        }

    val uiState: StateFlow<FriendsUiState> = combine(
        socialProfileRepository.observeMySocialProfile(),
        myStatsFlow,
        relationsFlow,
        cheersMapFlow,
        localState
    ) { mySocial, myStats, relations, cheersMap, local ->
        val myUid = authRepository.getCurrentUser()?.uid.orEmpty()
        val accepted = relations.filter { it.status == FriendshipStatus.ACCEPTED }
        val ranking = FriendshipUtils.buildConsistencyRanking(
            myUid = myUid,
            myDisplayName = mySocial?.displayName ?: myStats.displayName,
            myUsername = mySocial?.username,
            myAvatarColorIndex = mySocial?.avatarColorIndex ?: 0,
            myStreakDays = myStats.streakDays,
            myUnlockedCount = myStats.unlockedCount,
            acceptedFriends = accepted
        )

        FriendsUiState(
            myUid = myUid,
            mySocialProfile = mySocial,
            weightUnit = myStats.weightUnit,
            searchQuery = local.searchQuery,
            isSearching = local.isSearching,
            searchResult = local.searchResult,
            searchFeedback = local.searchFeedback,
            incomingRequests = relations.filter { it.status == FriendshipStatus.PENDING && it.isIncomingRequest },
            outgoingRequests = relations.filter { it.status == FriendshipStatus.PENDING && !it.isIncomingRequest },
            acceptedFriends = accepted,
            consistencyRanking = ranking,
            cheersByFriendUid = cheersMap,
            pendingRemoveFriend = local.pendingRemoveFriend,
            actionMessage = local.actionMessage,
            actionError = local.actionError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FriendsUiState()
    )

    fun onSearchQueryChange(value: String) {
        if (value.length <= 21) {
            localState.update {
                it.copy(
                    searchQuery = value,
                    searchFeedback = null,
                    actionError = null,
                    actionMessage = null
                )
            }
        }
    }

    fun onSearchSubmit() {
        val raw = localState.value.searchQuery
        val validated = InputValidator.validateUsername(raw)
        if (validated is ValidationResult.Invalid) {
            localState.update {
                it.copy(searchResult = null, searchFeedback = validated.errorMessage)
            }
            return
        }

        val username = (validated as ValidationResult.Valid).value
        viewModelScope.launch {
            localState.update {
                it.copy(isSearching = true, searchResult = null, searchFeedback = null, actionError = null)
            }
            val found = friendsRepository.findUserByUsername(username)
            localState.update {
                it.copy(
                    isSearching = false,
                    searchResult = found,
                    searchFeedback = if (found == null) {
                        "Nenhum usuário disponível encontrado com @$username."
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun onSendFriendRequest(targetUid: String) {
        viewModelScope.launch {
            val result = friendsRepository.sendFriendRequest(targetUid)
            applyResult(result, clearSearchOnSuccess = true)
        }
    }

    fun onAcceptRequest(pairId: String) {
        viewModelScope.launch {
            applyResult(friendsRepository.acceptFriendRequest(pairId))
        }
    }

    fun onDeclineOrCancelRequest(pairId: String) {
        viewModelScope.launch {
            applyResult(friendsRepository.removeOrDeclineFriendship(pairId))
        }
    }

    fun onRequestRemoveFriend(relation: FriendRelation) {
        localState.update { it.copy(pendingRemoveFriend = relation) }
    }

    fun onCancelRemoveFriend() {
        localState.update { it.copy(pendingRemoveFriend = null) }
    }

    fun onConfirmRemoveFriend() {
        val target = localState.value.pendingRemoveFriend ?: return
        localState.update { it.copy(pendingRemoveFriend = null) }
        viewModelScope.launch {
            applyResult(friendsRepository.removeOrDeclineFriendship(target.pairId))
        }
    }

    fun onToggleCheer(targetUid: String, achievementId: String, emoji: String) {
        viewModelScope.launch {
            applyResult(friendsRepository.toggleCheer(targetUid, achievementId, emoji))
        }
    }

    private fun applyResult(result: FriendActionResult, clearSearchOnSuccess: Boolean = false) {
        when (result) {
            is FriendActionResult.Success -> localState.update {
                it.copy(
                    actionMessage = result.message,
                    actionError = null,
                    searchResult = if (clearSearchOnSuccess) null else it.searchResult,
                    searchQuery = if (clearSearchOnSuccess) "" else it.searchQuery
                )
            }

            is FriendActionResult.Error -> localState.update {
                it.copy(actionError = result.message, actionMessage = null)
            }
        }
    }
}
