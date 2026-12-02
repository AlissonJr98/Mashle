package com.mashle.app.ui.measurement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Tela de registro (ou edição) de medidas corporais:
 * cintura, quadril, peito, braço, coxa e pescoço.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementEntryScreen(
    entryId: Long? = null,
    onBackClick: () -> Unit,
    viewModel: MeasurementEntryViewModel = koinViewModel(
        key = "measurement_entry_${entryId ?: "new"}",
        parameters = { parametersOf(entryId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            onBackClick()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = if (state.isEditing) "Editar medidas" else "Registrar medidas")
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val unitSymbol = state.lengthUnit.symbol

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Preencha apenas as medidas que você anotou hoje (em $unitSymbol). Aceita vírgula ou ponto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Data e hora
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Data e hora",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = viewModel::onUseNowClick) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                        Text("Usar agora")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = state.dateInput,
                        onValueChange = viewModel::onDateChange,
                        label = { Text("Data") },
                        placeholder = { Text("DD/MM/AAAA") },
                        isError = state.dateTimeError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.weight(1.3f)
                    )

                    OutlinedTextField(
                        value = state.timeInput,
                        onValueChange = viewModel::onTimeChange,
                        label = { Text("Hora") },
                        placeholder = { Text("HH:MM") },
                        isError = state.dateTimeError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                state.dateTimeError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Linha 1: Cintura e Quadril
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MeasurementField(
                    label = "Cintura",
                    value = state.waistInput,
                    unitSymbol = unitSymbol,
                    error = state.waistError,
                    onValueChange = viewModel::onWaistChange,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f)
                )
                MeasurementField(
                    label = "Quadril",
                    value = state.hipInput,
                    unitSymbol = unitSymbol,
                    error = state.hipError,
                    onValueChange = viewModel::onHipChange,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f)
                )
            }

            // Linha 2: Peito e Braço
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MeasurementField(
                    label = "Peito",
                    value = state.chestInput,
                    unitSymbol = unitSymbol,
                    error = state.chestError,
                    onValueChange = viewModel::onChestChange,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f)
                )
                MeasurementField(
                    label = "Braço",
                    value = state.armInput,
                    unitSymbol = unitSymbol,
                    error = state.armError,
                    onValueChange = viewModel::onArmChange,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f)
                )
            }

            // Linha 3: Coxa e Pescoço
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MeasurementField(
                    label = "Coxa",
                    value = state.thighInput,
                    unitSymbol = unitSymbol,
                    error = state.thighError,
                    onValueChange = viewModel::onThighChange,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f)
                )
                MeasurementField(
                    label = "Pescoço",
                    value = state.neckInput,
                    unitSymbol = unitSymbol,
                    error = state.neckError,
                    onValueChange = viewModel::onNeckChange,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f)
                )
            }

            state.generalError?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = if (state.isEditing) "Salvar alterações" else "Salvar medidas")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MeasurementField(
    label: String,
    value: String,
    unitSymbol: String,
    error: String?,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        suffix = { Text(unitSymbol) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction
        ),
        modifier = modifier
    )
}
