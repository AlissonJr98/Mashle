package com.mashle.app.ui.friends

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.ConsistencyRankEntry
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.FriendshipUtils
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFadeInItem
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.profile.MashleAvatarColors
import com.mashle.app.ui.theme.MashleAmber
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/**
 * Aba Amigos & Feed de Conquistas moderna:
 * - Busca por @usuario com feedback instantâneo
 * - Convites recebidos e enviados
 * - Feed de amigos com métricas autorizadas e reações animadas 👏 🔥 💪
 */
@Composable
fun FriendsScreen(
    onGoToProfileClick: () -> Unit,
    viewModel: FriendsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
                MashleIconBadge(icon = Icons.Filled.Group, size = 44.dp)
                Column {
                    Text(
                        text = "Amigos",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Celebre conquistas com sua rede",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.mySocialProfile == null) {
            MashleFadeInItem(index = 1) {
                MashleHeroCard {
                    Text(
                        text = "PERFIL SOCIAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MashleNeonMint
                    )
                    Text(
                        text = "Crie seu @usuario primeiro!",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Defina seu @usuario na aba Perfil para que seus amigos possam te encontrar e acompanhar suas conquistas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC5D2D6)
                    )
                    MashlePrimaryButton(
                        text = "Ir para meu Perfil",
                        onClick = onGoToProfileClick,
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        MashleFeedbackBanner(message = state.actionMessage, isError = false)
        MashleFeedbackBanner(message = state.actionError, isError = true)

        // 1. Buscar amigo por @usuario
        MashleFadeInItem(index = 1) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.PersonAdd, size = 38.dp)
                    Text(
                        text = "Adicionar amigo",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        label = { Text("@usuario") },
                        prefix = { Text("@") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.onSearchSubmit() }),
                        modifier = Modifier.weight(1f)
                    )
                    MashlePrimaryButton(
                        text = "Buscar",
                        icon = Icons.Filled.Search,
                        isLoading = state.isSearching,
                        onClick = viewModel::onSearchSubmit,
                        height = 54.dp
                    )
                }

                state.searchFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                state.searchResult?.let { found ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            FriendAvatar(
                                displayName = found.displayName,
                                colorIndex = found.avatarColorIndex,
                                sizeDp = 44
                            )
                            Column {
                                Text(
                                    text = found.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "@${found.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        MashlePrimaryButton(
                            text = "Convidar",
                            icon = Icons.Filled.PersonAdd,
                            onClick = { viewModel.onSendFriendRequest(found.uid) },
                            height = 42.dp
                        )
                    }
                }
            }
        }

        // 2. Convites recebidos
        if (state.incomingRequests.isNotEmpty()) {
            MashleFadeInItem(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pedidos recebidos (${state.incomingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    state.incomingRequests.forEach { req ->
                        IncomingRequestCard(
                            relation = req,
                            onAccept = { viewModel.onAcceptRequest(req.pairId) },
                            onDecline = { viewModel.onDeclineOrCancelRequest(req.pairId) }
                        )
                    }
                }
            }
        }

        // 3. Convites enviados aguardando resposta
        if (state.outgoingRequests.isNotEmpty()) {
            MashleFadeInItem(index = 3) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Convites enviados (${state.outgoingRequests.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    state.outgoingRequests.forEach { req ->
                        MashleCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.friendProfile?.displayName ?: "Usuário Mashle",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = req.friendProfile?.let { "@${it.username} • Aguardando aceite" }
                                            ?: "Aguardando aceite",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { viewModel.onDeclineOrCancelRequest(req.pairId) }) {
                                    Text("Cancelar")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Desafio de Constância (Ranking focado apenas em sequência e conquistas — zero peso exposto!)
        if (state.consistencyRanking.size >= 2) {
            MashleFadeInItem(index = 4) {
                ConsistencyRankingCard(entries = state.consistencyRanking)
            }
        }

        // 5. Feed de Amigos e Conquistas
        MashleFadeInItem(index = 5) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Feed de conquistas",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${state.acceptedFriends.size} amigo(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (state.acceptedFriends.isEmpty()) {
                    MashleCard {
                        Text(
                            text = "Você ainda não tem amigos conectados. Busque pelo @usuario acima para enviar seu primeiro convite e celebrar conquistas juntos!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    state.acceptedFriends.forEach { friendRel ->
                        FriendFeedCard(
                            myUid = state.myUid,
                            relation = friendRel,
                            weightUnit = state.weightUnit,
                            cheers = state.cheersByFriendUid[friendRel.friendUid].orEmpty(),
                            onToggleCheer = { achievementId, emoji ->
                                viewModel.onToggleCheer(friendRel.friendUid, achievementId, emoji)
                            },
                            onRemoveClick = { viewModel.onRequestRemoveFriend(friendRel) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }

    // Diálogo de confirmação para remover amigo
    state.pendingRemoveFriend?.let { target ->
        val name = target.friendProfile?.displayName ?: "este amigo"
        AlertDialog(
            onDismissRequest = viewModel::onCancelRemoveFriend,
            title = { Text("Remover amigo?") },
            text = {
                Text("Deseja remover $name da sua lista de amigos? Vocês deixarão de ver as conquistas um do outro.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmRemoveFriend) {
                    Text(
                        text = "Remover",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelRemoveFriend) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ConsistencyRankingCard(entries: List<ConsistencyRankEntry>) {
    MashleHeroCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(
                icon = Icons.Filled.EmojiEvents,
                tint = MashleAmber,
                backgroundColor = MashleAmber.copy(alpha = 0.16f)
            )
            Column {
                Text(
                    text = "Desafio de Constância",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "Ranking de sequência e medalhas entre amigos",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB5C4C9)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.take(6).forEach { entry ->
                val medal = when (entry.rank) {
                    1 -> "🥇"
                    2 -> "🥈"
                    3 -> "🥉"
                    else -> "#${entry.rank}"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (entry.isCurrentUser) {
                        MashleNeonMint.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.06f)
                    },
                    border = BorderStroke(
                        width = if (entry.isCurrentUser) 1.2.dp else 1.dp,
                        color = if (entry.isCurrentUser) {
                            MashleNeonMint.copy(alpha = 0.55f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = medal,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            FriendAvatar(
                                displayName = entry.displayName,
                                colorIndex = entry.avatarColorIndex,
                                sizeDp = 36
                            )
                            Column {
                                Text(
                                    text = if (entry.isCurrentUser) "${entry.displayName} (Você)" else entry.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                entry.username?.let { u ->
                                    Text(
                                        text = "@$u",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MashleNeonMint
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🔥 ${entry.streakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MashleAmber
                            )
                            Text(
                                text = "🏆 ${entry.unlockedAchievementsCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD5E3E7)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingRequestCard(
    relation: FriendRelation,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val profile = relation.friendProfile
    MashleCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                FriendAvatar(
                    displayName = profile?.displayName ?: "M",
                    colorIndex = profile?.avatarColorIndex ?: 0,
                    sizeDp = 44
                )
                Column {
                    Text(
                        text = profile?.displayName ?: "Convite de amizade",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    profile?.username?.let { username ->
                        Text(
                            text = "@$username",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDecline) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Recusar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                MashlePrimaryButton(
                    text = "Aceitar",
                    icon = Icons.Filled.Check,
                    onClick = onAccept,
                    height = 40.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FriendFeedCard(
    myUid: String,
    relation: FriendRelation,
    weightUnit: WeightUnit,
    cheers: List<AchievementCheer>,
    onToggleCheer: (achievementId: String, emoji: String) -> Unit,
    onRemoveClick: () -> Unit
) {
    val profile: SocialProfile? = relation.friendProfile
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
                FriendAvatar(
                    displayName = profile?.displayName ?: "A",
                    colorIndex = profile?.avatarColorIndex ?: 0,
                    sizeDp = 48
                )
                Column {
                    Text(
                        text = profile?.displayName ?: "Amigo Mashle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile != null) {
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            IconButton(onClick = onRemoveClick) {
                Icon(
                    imageVector = Icons.Filled.PersonRemove,
                    contentDescription = "Remover amigo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (profile == null) {
            Text(
                text = "Este amigo ainda não configurou seu perfil social.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@MashleCard
        }

        if (profile.bio.isNotBlank()) {
            Text(
                text = profile.bio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Métricas respeitando 100% as escolhas de privacidade do amigo
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (profile.currentStreakDays > 0) {
                MetricPill(
                    text = "${profile.currentStreakDays} dias seguidos",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MashleAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            profile.goalProgressPercent?.let { pct ->
                MetricPill(text = "🎯 $pct% da meta")
            }

            profile.weightDeltaKg?.let { deltaKg ->
                val sign = if (deltaKg > 0.01) "+" else if (deltaKg < -0.01) "-" else ""
                val formatted = UnitConverter.formatWeight(abs(deltaKg), weightUnit)
                MetricPill(text = "Variação: $sign$formatted")
            }

            profile.currentWeightKg?.let { kg ->
                MetricPill(text = "Peso: ${UnitConverter.formatWeight(kg, weightUnit)}")
            }
        }

        // Conquistas compartilhadas + reações animadas (👏 🔥 💪)
        val badges = profile.unlockedAchievementIds
            .mapNotNull { id -> AchievementId.entries.firstOrNull { it.name == id } }

        if (badges.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = "Conquistas compartilhadas (${badges.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                badges.forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "${badge.badgeEmoji} ${badge.titlePtBr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val highlightBadge = badges.last()
            val cheersForBadge = cheers.filter { it.achievementId == highlightBadge.name }
            val myCheerEmoji = cheersForBadge.firstOrNull { it.senderUid == myUid }?.emoji

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Parabenizar:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FriendshipUtils.ALLOWED_CHEER_EMOJIS.forEach { emoji ->
                    val count = cheersForBadge.count { it.emoji == emoji }
                    val selected = myCheerEmoji == emoji
                    AnimatedCheerChip(
                        emoji = emoji,
                        count = count,
                        selected = selected,
                        onClick = { onToggleCheer(highlightBadge.name, emoji) }
                    )
                }
            }
        } else if (!profile.privacy.shareAchievements) {
            Text(
                text = "Conquistas mantidas privadas por este amigo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MetricPill(
    text: String,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AnimatedCheerChip(
    emoji: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cheer_scale_$emoji"
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        )
    ) {
        Text(
            text = if (count > 0) "$emoji $count" else emoji,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FriendAvatar(
    displayName: String,
    colorIndex: Int,
    sizeDp: Int
) {
    val bg = MashleAvatarColors[colorIndex.coerceIn(0, MashleAvatarColors.lastIndex)]
    val initials = displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "M" }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
