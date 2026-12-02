package com.mashle.app.ui.history

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela de Histórico de registros de peso e medidas corporais,
 * com filtro por tipo, edição e exclusão com confirmação.
 */
@Composable
fun HistoryScreen(
    onEditWeight: (Long) -> Unit,
    onEditMeasurement: (Long) -> Unit,
    onAddWeight: () -> Unit,
    onAddMeasurement: () -> Unit,
    viewModel: HistoryViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Histórico",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filtros: Todos / Peso / Medidas
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.selectedFilter == filter,
                    onClick = { viewModel.onFilterSelected(filter) },
                    label = { Text(filter.labelPtBr) }
                )
            }
        }

        state.errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (state.items.isEmpty()) {
            EmptyHistoryState(
                filter = state.selectedFilter,
                onAddWeight = onAddWeight,
                onAddMeasurement = onAddMeasurement
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = state.items,
                    key = { it.uniqueKey }
                ) { item ->
                    when (item) {
                        is HistoryItem.Weight -> WeightHistoryCard(
                            entry = item.entry,
                            weightUnit = state.weightUnit,
                            onEditClick = { onEditWeight(item.entry.id) },
                            onDeleteClick = { viewModel.onRequestDelete(item) }
                        )

                        is HistoryItem.Measurement -> MeasurementHistoryCard(
                            entry = item.entry,
                            lengthUnit = state.lengthUnit,
                            onEditClick = { onEditMeasurement(item.entry.id) },
                            onDeleteClick = { viewModel.onRequestDelete(item) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo de confirmação antes de excluir qualquer registro
    state.pendingDeleteItem?.let { item ->
        val description = when (item) {
            is HistoryItem.Weight -> {
                val formatted = UnitConverter.formatWeight(item.entry.weightKg, state.weightUnit)
                "o registro de peso ($formatted) de ${DateTimeUtils.formatDateTimeBr(item.recordedAtEpochMillis)}"
            }

            is HistoryItem.Measurement -> {
                "o registro de medidas de ${DateTimeUtils.formatDateTimeBr(item.recordedAtEpochMillis)}"
            }
        }

        AlertDialog(
            onDismissRequest = viewModel::onCancelDelete,
            title = { Text("Excluir registro?") },
            text = {
                Text("Tem certeza que deseja excluir $description? Esta ação não pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDelete) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelDelete) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun WeightHistoryCard(
    entry: WeightEntry,
    weightUnit: WeightUnit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonitorWeight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = UnitConverter.formatWeight(entry.weightKg, weightUnit),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar peso"
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Excluir peso",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            entry.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeasurementHistoryCard(
    entry: MeasurementEntry,
    lengthUnit: LengthUnit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Straighten,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column {
                        Text(
                            text = "Medidas corporais",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar medidas"
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Excluir medidas",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            val chips = buildList {
                entry.waistCm?.let { add("Cintura: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.hipCm?.let { add("Quadril: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.chestCm?.let { add("Peito: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.armCm?.let { add("Braço: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.thighCm?.let { add("Coxa: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.neckCm?.let { add("Pescoço: ${UnitConverter.formatLength(it, lengthUnit)}") }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                chips.forEach { label ->
                    AssistChip(
                        onClick = onEditClick,
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    filter: HistoryFilter,
    onAddWeight: () -> Unit,
    onAddMeasurement: () -> Unit
) {
    val message = when (filter) {
        HistoryFilter.ALL -> "Você ainda não tem registros salvos. Que tal lançar seu primeiro peso ou medida?"
        HistoryFilter.WEIGHTS -> "Nenhum registro de peso encontrado ainda."
        HistoryFilter.MEASUREMENTS -> "Nenhum registro de medidas corporais encontrado ainda."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onAddWeight) {
                Text("Registrar peso")
            }
            OutlinedButton(onClick = onAddMeasurement) {
                Text("Registrar medidas")
            }
        }
    }
}
