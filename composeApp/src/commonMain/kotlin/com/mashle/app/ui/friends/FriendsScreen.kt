package com.mashle.app.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.FriendshipUtils
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.profile.MashleAvatarColors
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/**
 * Aba Amigos & Feed de Conquistas:
 * - Busca por @usuario
 * - Convites recebidos (Aceitar / Recusar) e enviados (Cancelar)
 * - Feed de amigos exibindo apenas o que cada amigo escolheu compartilhar + reações 👏 🔥 💪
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
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Amigos",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (state.mySocialProfile == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Crie seu @usuario primeiro!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Defina seu @usuario na aba Perfil para que seus amigos possam te encontrar e ver suas conquistas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(onClick = onGoToProfileClick) {
                        Text("Ir para meu Perfil")
                    }
                }
            }
        }

        state.actionMessage?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        state.actionError?.let { err ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 1. Buscar amigo por @usuario
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Adicionar amigo",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        label = { Text("@usuario do amigo") },
                        prefix = { Text("@") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.onSearchSubmit() }),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = viewModel::onSearchSubmit,
                        enabled = !state.isSearching
                    ) {
                        if (state.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = "Buscar")
                        }
                    }
                }

                state.searchFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                state.searchResult?.let { found ->
                    HorizontalDivider()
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
                                sizeDp = 42
                            )
                            Column {
                                Text(
                                    text = found.displayName,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "@${found.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(onClick = { viewModel.onSendFriendRequest(found.uid) }) {
                            Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Convidar")
                        }
                    }
                }
            }
        }

        // 2. Convites recebidos
        if (state.incomingRequests.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // 3. Convites enviados aguardando resposta
        if (state.outgoingRequests.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Convites enviados (${state.outgoingRequests.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                state.outgoingRequests.forEach { req ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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

        // 4. Feed de Amigos e Conquistas
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Feed de conquistas (${state.acceptedFriends.size})",
                style = MaterialTheme.typography.titleLarge
            )

            if (state.acceptedFriends.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Você ainda não tem amigos conectados. Busque pelo @usuario acima para enviar seu primeiro convite e acompanhar conquistas juntos!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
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

        Spacer(modifier = Modifier.height(8.dp))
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
                        color = MaterialTheme.colorScheme.error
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
private fun IncomingRequestCard(
    relation: FriendRelation,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val profile = relation.friendProfile
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                    sizeDp = 42
                )
                Column {
                    Text(
                        text = profile?.displayName ?: "Convite de amizade",
                        style = MaterialTheme.typography.titleSmall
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onDecline) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Recusar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Button(onClick = onAccept) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    Text("Aceitar")
                }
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        sizeDp = 46
                    )
                    Column {
                        Text(
                            text = profile?.displayName ?: "Amigo Mashle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (profile != null) {
                            Text(
                                text = "@${profile.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                return@Column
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (profile.currentStreakDays > 0) {
                    AssistChip(
                        onClick = {},
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("${profile.currentStreakDays} dias seguidos") }
                    )
                }

                profile.goalProgressPercent?.let { pct ->
                    AssistChip(
                        onClick = {},
                        label = { Text("🎯 $pct% da meta") }
                    )
                }

                profile.weightDeltaKg?.let { deltaKg ->
                    val sign = if (deltaKg > 0.01) "+" else if (deltaKg < -0.01) "-" else ""
                    val formatted = UnitConverter.formatWeight(abs(deltaKg), weightUnit)
                    AssistChip(
                        onClick = {},
                        label = { Text("Variação: $sign$formatted") }
                    )
                }

                profile.currentWeightKg?.let { kg ->
                    AssistChip(
                        onClick = {},
                        label = { Text("Peso: ${UnitConverter.formatWeight(kg, weightUnit)}") }
                    )
                }
            }

            // Conquistas compartilhadas + reações (👏 🔥 💪)
            val badges = profile.unlockedAchievementIds
                .mapNotNull { id -> AchievementId.entries.firstOrNull { it.name == id } }

            if (badges.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Conquistas compartilhadas (${badges.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    badges.forEach { badge ->
                        AssistChip(
                            onClick = {},
                            label = { Text("${badge.badgeEmoji} ${badge.titlePtBr}") }
                        )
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
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleCheer(highlightBadge.name, emoji) },
                            label = {
                                Text(if (count > 0) "$emoji $count" else emoji)
                            }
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
