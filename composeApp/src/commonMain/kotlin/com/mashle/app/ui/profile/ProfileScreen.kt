package com.mashle.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.AchievementStatus
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.util.ConsistencyChallenge
import com.mashle.app.ui.components.MashleAnimatedProgressBar
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFadeInItem
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.components.MashleSecondaryButton
import com.mashle.app.ui.theme.MashleAmber
import com.mashle.app.ui.theme.MashleMintGlow
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel

val MashleAvatarColors = listOf(
    Color(0xFF0E9F6E),
    Color(0xFF2563EB),
    Color(0xFF7C3AED),
    Color(0xFFEA580C),
    Color(0xFFDB2777),
    Color(0xFF0891B2)
)

/**
 * Aba Perfil Social + Conquistas + Controles granulares de privacidade.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val social = state.socialProfile
    val privacy = social?.privacy ?: SocialPrivacySettings()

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
                MashleIconBadge(icon = Icons.Filled.Person, size = 44.dp)
                Column {
                    Text(
                        text = "Meu Perfil",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Identidade social, privacidade e conquistas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        MashleFeedbackBanner(message = state.feedbackMessage, isError = false)
        MashleFeedbackBanner(message = state.errorMessage, isError = true)

        // 1. Cartão Hero de identidade social
        MashleFadeInItem(index = 1) {
            MashleHeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val avatarColor = MashleAvatarColors[(social?.avatarColorIndex ?: 0).coerceIn(0, MashleAvatarColors.lastIndex)]
                    val initials = state.displayName
                        .trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifEmpty { "M" }

                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(2.dp, MashleNeonMint.copy(alpha = 0.75f), CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = state.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        if (social != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MashleNeonMint.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MashleNeonMint.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "@${social.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MashleMintGlow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Defina seu @usuario para adicionar amigos",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB5C4C9)
                            )
                        }
                        if (!social?.bio.isNullOrBlank()) {
                            Text(
                                text = social.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E3E7)
                            )
                        }
                    }
                }

                // Estatísticas rápidas estilo glass
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MashleAmber
                            )
                            Column {
                                Text(
                                    text = "${state.achievements.currentStreakDays} dias",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Sequência",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB5C4C9)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MashleNeonMint
                            )
                            Column {
                                Text(
                                    text = "${state.achievements.unlockedCount}/${state.achievements.items.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Conquistas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB5C4C9)
                                )
                            }
                        }
                    }
                }

                if (social == null) {
                    MashlePrimaryButton(
                        text = "Configurar meu @usuario",
                        icon = Icons.Filled.Edit,
                        onClick = viewModel::onOpenEditProfile,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MashleSecondaryButton(
                            text = "Editar perfil",
                            icon = Icons.Filled.Edit,
                            onClick = viewModel::onOpenEditProfile,
                            height = 46.dp,
                            containerColor = Color.White.copy(alpha = 0.10f),
                            contentColor = Color.White,
                            borderColor = MashleNeonMint.copy(alpha = 0.45f),
                            modifier = Modifier.weight(1f)
                        )
                        MashlePrimaryButton(
                            text = "Compartilhar",
                            icon = Icons.Filled.Share,
                            isLoading = state.isSharingCard,
                            onClick = { viewModel.onShareAchievementCard(null) },
                            height = 46.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Reações recebidas dos amigos (👏 🔥 💪)
        if (state.receivedCheers.isNotEmpty()) {
            MashleFadeInItem(index = 2) {
                MashleCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MashleIconBadge(
                                icon = Icons.Filled.Favorite,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Aplausos dos amigos",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Quem celebrou suas conquistas recentemente",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${state.receivedCheers.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    state.receivedCheers.take(8).forEachIndexed { idx, cheer ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                        val badgeTitle = AchievementId.entries
                            .firstOrNull { it.name == cheer.achievementId }
                            ?.titlePtBr
                            ?: "sua conquista"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = cheer.emoji, fontSize = 22.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${cheer.senderName} reagiu a \"$badgeTitle\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Controles de privacidade
        MashleFadeInItem(index = 3) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.Visibility)
                    Column {
                        Text(
                            text = "O que amigos podem ver",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Itens desligados nem são salvos no seu perfil público.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrivacySwitchRow(
                    title = "Minhas conquistas",
                    subtitle = "Compartilha medalhas e marcos desbloqueados",
                    checked = privacy.shareAchievements,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareAchievements = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                PrivacySwitchRow(
                    title = "Progresso até a meta (%)",
                    subtitle = "Mostra apenas a porcentagem (ex.: 50% da meta)",
                    checked = privacy.shareProgressPercent,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareProgressPercent = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                PrivacySwitchRow(
                    title = "Variação total de peso",
                    subtitle = "Mostra quanto você mudou (ex.: -2,5 kg) sem revelar o peso exato",
                    checked = privacy.shareWeightDelta,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareWeightDelta = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                PrivacySwitchRow(
                    title = "Meu peso atual exato",
                    subtitle = "Desligado por padrão para proteger sua privacidade",
                    checked = privacy.shareCurrentWeight,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareCurrentWeight = checked) }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                PrivacySwitchRow(
                    title = "Permitir busca pelo @usuario",
                    subtitle = "Permite que amigos te encontrem para enviar convite",
                    checked = privacy.discoverableByUsername,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(discoverableByUsername = checked) }
                    }
                )
            }
        }

        // 4. Desafios de Constância (sem expor peso exato)
        if (state.challenges.isNotEmpty()) {
            MashleFadeInItem(index = 3) {
                ChallengesSectionCard(challenges = state.challenges)
            }
        }

        // 5. Galeria de Conquistas (Badges)
        MashleFadeInItem(index = 4) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conquistas",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${state.achievements.unlockedCount} de ${state.achievements.items.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                state.achievements.items.forEach { badge ->
                    AchievementRowCard(
                        badge = badge,
                        onShareClick = if (badge.unlocked) {
                            { viewModel.onShareAchievementCard(badge.id) }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }

    // Diálogo de editar/criar @usuario e bio
    if (state.showEditDialog) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissEditProfile,
            title = { Text(if (social == null) "Criar perfil social" else "Editar perfil social") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.usernameInput,
                        onValueChange = viewModel::onUsernameChange,
                        label = { Text("@usuario (único)") },
                        prefix = { Text("@") },
                        isError = state.usernameError != null,
                        supportingText = state.usernameError?.let { { Text(it) } }
                            ?: { Text("Letras minúsculas, números e _ (3 a 20 caracteres)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.displayNameInput,
                        onValueChange = viewModel::onDisplayNameChange,
                        label = { Text("Nome de exibição") },
                        isError = state.displayNameError != null,
                        supportingText = state.displayNameError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.bioInput,
                        onValueChange = viewModel::onBioChange,
                        label = { Text("Frase / Bio (opcional)") },
                        placeholder = { Text("Ex.: Foco na constância!") },
                        supportingText = { Text("${state.bioInput.length}/120") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Cor do avatar",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MashleAvatarColors.forEachIndexed { index, color ->
                                val selected = state.avatarColorInput == index
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    width = 3.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { viewModel.onAvatarColorSelected(index) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = viewModel::onSaveProfile
                ) {
                    Text(
                        text = if (state.isSaving) "Salvando..." else "Salvar",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = viewModel::onDismissEditProfile
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ChallengesSectionCard(
    challenges: List<ConsistencyChallenge>
) {
    val completedCount = challenges.count { it.isCompleted }
    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(icon = Icons.Filled.EmojiEvents)
                Column {
                    Text(
                        text = "Desafios de constância",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Metas focadas em hábito, sem expor peso",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$completedCount/${challenges.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            challenges.forEach { challenge ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (challenge.isCompleted) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = challenge.emoji, fontSize = 20.sp)
                                Column {
                                    Text(
                                        text = challenge.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = challenge.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = if (challenge.isCompleted) "Concluído ✓" else "${challenge.current}/${challenge.target}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (challenge.isCompleted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        MashleAnimatedProgressBar(
                            progress = challenge.progressFraction,
                            height = 8.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun AchievementRowCard(
    badge: AchievementStatus,
    onShareClick: (() -> Unit)? = null
) {
    val containerColor = if (badge.unlocked) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (badge.unlocked) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    MashleCard(
        modifier = Modifier.alpha(if (badge.unlocked) 1f else 0.62f),
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (badge.unlocked) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge.id.badgeEmoji,
                    fontSize = 24.sp
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = badge.id.titlePtBr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = badge.id.descriptionPtBr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badge.unlocked && onShareClick != null) {
                IconButton(onClick = onShareClick) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Compartilhar conquista",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = if (badge.unlocked) Icons.Filled.Verified else Icons.Filled.Lock,
                    contentDescription = if (badge.unlocked) "Conquistada" else "Bloqueada",
                    tint = if (badge.unlocked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
