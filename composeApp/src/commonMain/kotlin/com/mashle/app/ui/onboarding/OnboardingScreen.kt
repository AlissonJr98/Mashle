package com.mashle.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFadeInItem
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleLogoMark
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela de primeiro acesso (Onboarding) do Mashle 2.0.
 * Coleta nome, data de nascimento, sexo, unidades, altura e meta de peso.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onOnboardingCompleted: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            onOnboardingCompleted()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MashleFadeInItem(index = 0) {
                MashleHeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MashleLogoMark(size = 56.dp, cornerRadius = 16.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Bem-vindo ao Mashle",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Configure seu perfil para calcular seu IMC e sua meta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC5D2D6)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MashleNeonMint
                        )
                        Text(
                            text = "Seus dados de saúde são criptografados no aparelho e salvos de forma privada na sua conta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E3E7)
                        )
                    }
                }
            }

            // 1. Dados pessoais
            MashleFadeInItem(index = 1) {
                MashleCard {
                    Text(
                        text = "Sobre você",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = { Text("Seu nome") },
                        placeholder = { Text("Ex.: Alisson") },
                        isError = state.nameError != null,
                        supportingText = state.nameError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.birthDate,
                        onValueChange = viewModel::onBirthDateChange,
                        label = { Text("Data de nascimento") },
                        placeholder = { Text("DD/MM/AAAA") },
                        isError = state.birthDateError != null,
                        supportingText = state.birthDateError?.let { { Text(it) } }
                            ?: { Text("Formato: dia/mês/ano (ex.: 15/05/1998)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Sexo",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Sex.entries.forEach { sexOption ->
                            val selected = state.sex == sexOption
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onSexChange(sexOption) },
                                label = {
                                    Text(
                                        text = sexOption.labelPtBr,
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

            // 2. Unidades preferidas
            MashleFadeInItem(index = 2) {
                MashleCard {
                    Text(
                        text = "Unidades de medida",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Peso", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeightUnit.entries.forEach { unit ->
                                val selected = state.weightUnit == unit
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
                                val selected = state.lengthUnit == unit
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
                }
            }

            // 3. Altura e meta
            MashleFadeInItem(index = 3) {
                MashleCard {
                    Text(
                        text = "Altura e meta",
                        style = MaterialTheme.typography.titleMedium
                    )

                    val heightExample = if (state.lengthUnit == LengthUnit.CM) "Ex.: 175" else "Ex.: 68,9"
                    OutlinedTextField(
                        value = state.height,
                        onValueChange = viewModel::onHeightChange,
                        label = { Text("Altura (${state.lengthUnit.symbol})") },
                        placeholder = { Text(heightExample) },
                        isError = state.heightError != null,
                        supportingText = state.heightError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val targetExample = if (state.weightUnit == WeightUnit.KG) "Ex.: 72,5" else "Ex.: 160,0"
                    OutlinedTextField(
                        value = state.targetWeight,
                        onValueChange = viewModel::onTargetWeightChange,
                        label = { Text("Meta de peso (${state.weightUnit.symbol})") },
                        placeholder = { Text(targetExample) },
                        isError = state.targetWeightError != null,
                        supportingText = state.targetWeightError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            MashleFeedbackBanner(message = state.generalError, isError = true)

            MashleFadeInItem(index = 4) {
                MashlePrimaryButton(
                    text = "Começar minha jornada",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    isLoading = state.isSaving,
                    onClick = viewModel::submit,
                    height = 54.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
