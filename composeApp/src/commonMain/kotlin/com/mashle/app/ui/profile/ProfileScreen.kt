package com.mashle.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.mashle.app.domain.model.AchievementStatus
import com.mashle.app.domain.model.SocialPrivacySettings
import org.koin.compose.viewmodel.koinViewModel

val MashleAvatarColors = listOf(
    Color(0xFF146C5B),
    Color(0xFF2B6CB0),
    Color(0xFF6B46C1),
    Color(0xFFC05621),
    Color(0xFFB83280),
    Color(0xFF2F855A)
)

/**
 * Aba Perfil Social + Conquistas + Controles de privacidade com amigos.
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
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Meu Perfil",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        state.feedbackMessage?.let { msg ->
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

        state.errorMessage?.let { err ->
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

        // 1. Cartão de identidade social
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = state.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (social != null) "@${social.username}" else "Defina seu @usuario para adicionar amigos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (!social?.bio.isNullOrBlank()) {
                            Text(
                                text = social.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Estatísticas rápidas: sequência + conquistas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "${state.achievements.currentStreakDays} dias",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Sequência",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "${state.achievements.unlockedCount}/${state.achievements.items.size}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Conquistas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (social == null) {
                    Button(
                        onClick = viewModel::onOpenEditProfile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Configurar meu @usuario")
                    }
                } else {
                    OutlinedButton(
                        onClick = viewModel::onOpenEditProfile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Editar perfil social")
                    }
                }
            }
        }

        // 2. Controles de privacidade (você escolhe exatamente o que mostrar aos amigos!)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "O que amigos podem ver",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Se um item estiver desligado, ele nem é salvo no seu perfil público.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PrivacySwitchRow(
                    title = "Minhas conquistas",
                    subtitle = "Compartilha medalhas e marcos desbloqueados",
                    checked = privacy.shareAchievements,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareAchievements = checked) }
                    }
                )

                PrivacySwitchRow(
                    title = "Progresso até a meta (%)",
                    subtitle = "Mostra apenas a porcentagem (ex.: 50% da meta)",
                    checked = privacy.shareProgressPercent,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareProgressPercent = checked) }
                    }
                )

                PrivacySwitchRow(
                    title = "Variação total de peso",
                    subtitle = "Mostra quanto você mudou (ex.: -2,5 kg) sem revelar o peso exato",
                    checked = privacy.shareWeightDelta,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareWeightDelta = checked) }
                    }
                )

                PrivacySwitchRow(
                    title = "Meu peso atual exato",
                    subtitle = "Desligado por padrão para proteger sua privacidade",
                    checked = privacy.shareCurrentWeight,
                    onCheckedChange = { checked ->
                        viewModel.onPrivacyChanged { copy(shareCurrentWeight = checked) }
                    }
                )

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

        // 3. Galeria de Conquistas (Badges)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Conquistas (${state.achievements.unlockedCount}/${state.achievements.items.size})",
                style = MaterialTheme.typography.titleLarge
            )

            state.achievements.items.forEach { badge ->
                AchievementRowCard(badge = badge)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.displayNameInput,
                        onValueChange = viewModel::onDisplayNameChange,
                        label = { Text("Nome de exibição") },
                        isError = state.displayNameError != null,
                        supportingText = state.displayNameError?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.bioInput,
                        onValueChange = viewModel::onBioChange,
                        label = { Text("Frase / Bio (opcional)") },
                        placeholder = { Text("Ex.: Foco na constância!") },
                        supportingText = { Text("${state.bioInput.length}/120") },
                        maxLines = 3,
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
                                                    color = MaterialTheme.colorScheme.onSurface,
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
                    Text(if (state.isSaving) "Salvando..." else "Salvar")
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
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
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
private fun AchievementRowCard(badge: AchievementStatus) {
    val containerColor = if (badge.unlocked) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (badge.unlocked) 1f else 0.65f),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = badge.id.badgeEmoji,
                fontSize = 28.sp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = badge.id.titlePtBr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = badge.id.descriptionPtBr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (badge.unlocked) "Conquistada" else "Bloqueada",
                style = MaterialTheme.typography.labelMedium,
                color = if (badge.unlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
