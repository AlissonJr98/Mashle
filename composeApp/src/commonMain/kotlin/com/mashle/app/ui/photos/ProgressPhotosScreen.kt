package com.mashle.app.ui.photos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.media.PhotoPickerController
import com.mashle.app.domain.media.UnavailablePhotoPickerController
import com.mashle.app.domain.model.ProgressPhoto
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.theme.MashleMintInk
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/**
 * Tela de Fotos de Progresso 100% locais e privadas com comparador interativo Antes × Depois.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgressPhotosScreen(
    onBackClick: () -> Unit,
    photoPickerController: PhotoPickerController = UnavailablePhotoPickerController,
    viewModel: ProgressPhotosViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("Fotos de progresso") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selo de privacidade 100% local
            MashleHeroCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MashleIconBadge(
                        icon = Icons.Filled.Lock,
                        tint = MashleNeonMint,
                        backgroundColor = MashleNeonMint.copy(alpha = 0.16f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "100% privadas neste aparelho",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Ficam apenas na pasta interna privada do Mashle — nunca sobem para a nuvem nem aparecem na galeria pública.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC5D2D6)
                        )
                    }
                }
            }

            MashleFeedbackBanner(message = state.feedbackMessage, isError = false)
            MashleFeedbackBanner(message = state.errorMessage, isError = true)

            // Comparador interativo Antes × Depois (quando houver >= 2 fotos)
            if (state.photos.size >= 2) {
                val beforePhoto = state.beforePhoto
                val afterPhoto = state.afterPhoto
                val beforeBmp = beforePhoto?.let { state.bitmapsById[it.id] }
                val afterBmp = afterPhoto?.let { state.bitmapsById[it.id] }

                if (beforePhoto != null && afterPhoto != null && beforeBmp != null && afterBmp != null) {
                    BeforeAfterSliderCard(
                        beforePhoto = beforePhoto,
                        afterPhoto = afterPhoto,
                        beforeBitmap = beforeBmp,
                        afterBitmap = afterBmp
                    )
                }
            }

            // Card para adicionar nova foto com etiqueta de ângulo
            MashleCard {
                Text(
                    text = "Adicionar foto de progresso",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProgressPhotosViewModel.PHOTO_LABELS.forEach { label ->
                        val selected = state.selectedLabel == label
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onLabelSelected(label) },
                            label = {
                                Text(
                                    text = label,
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
                MashlePrimaryButton(
                    text = "Escolher foto (${state.selectedLabel})",
                    icon = Icons.Filled.AddAPhoto,
                    isLoading = state.isSaving,
                    onClick = {
                        photoPickerController.pickPhoto(
                            onImageBytes = viewModel::onPhotoPicked,
                            onError = viewModel::onPickerError
                        )
                    },
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Linha do tempo das fotos salvas
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Suas fotos (${state.photos.size})",
                    style = MaterialTheme.typography.titleLarge
                )

                if (state.photos.isEmpty()) {
                    MashleCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MashleIconBadge(icon = Icons.Filled.PhotoLibrary)
                            Text(
                                text = "Adicione pelo menos 2 fotos em datas diferentes para desbloquear o comparador interativo Antes × Depois!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    state.photos.forEach { photo ->
                        ProgressPhotoRowCard(
                            photo = photo,
                            bitmap = state.bitmapsById[photo.id],
                            isBeforeSelected = photo.id == state.beforePhotoId,
                            isAfterSelected = photo.id == state.afterPhotoId,
                            showCompareSelectors = state.photos.size >= 2,
                            weightUnit = state.weightUnit,
                            discreteMode = state.discreteModeEnabled,
                            onSelectBefore = { viewModel.onSelectBefore(photo.id) },
                            onSelectAfter = { viewModel.onSelectAfter(photo.id) },
                            onDeleteClick = { viewModel.onRequestDelete(photo) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Confirmação de exclusão de foto
    state.pendingDeletePhoto?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::onCancelDelete,
            title = { Text("Excluir foto?") },
            text = {
                Text("Deseja excluir permanentemente esta foto de ${DateTimeUtils.formatDateBr(target.takenAtEpochMillis)}? Esta ação não pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDelete) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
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
private fun BeforeAfterSliderCard(
    beforePhoto: ProgressPhoto,
    afterPhoto: ProgressPhoto,
    beforeBitmap: ImageBitmap,
    afterBitmap: ImageBitmap
) {
    var splitFraction by remember(beforePhoto.id, afterPhoto.id) { mutableFloatStateOf(0.5f) }

    MashleCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(icon = Icons.AutoMirrored.Filled.CompareArrows)
            Column {
                Text(
                    text = "Comparador Antes × Depois",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Arraste a divisória para comparar sua evolução",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF141A1D))
                .pointerInput(beforePhoto.id, afterPhoto.id) {
                    detectHorizontalDragGestures { change, _ ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        splitFraction = (change.position.x / width).coerceIn(0.05f, 0.95f)
                    }
                }
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val dividerX = (totalWidthPx * splitFraction).roundToInt()

            // Foto DEPOIS (camada base — lado direito)
            Image(
                bitmap = afterBitmap,
                contentDescription = "Foto Depois",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Foto ANTES (camada superior recortada até splitFraction — lado esquerdo)
            Image(
                bitmap = beforeBitmap,
                contentDescription = "Foto Antes",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(left = 0f, top = 0f, right = size.width * splitFraction, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )

            // Linha divisória menta neon
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerX - 2, 0) }
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(MashleNeonMint)
            )

            // Alça circular interativa central
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(dividerX - 20.dp.roundToPx(), 0) }
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MashleNeonMint)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = "Arrastar comparador",
                    tint = MashleMintInk,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Etiquetas ANTES (topo esquerdo) e DEPOIS (topo direito)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Text(
                    text = "ANTES • ${DateTimeUtils.formatShortDateBr(beforePhoto.takenAtEpochMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Text(
                    text = "DEPOIS • ${DateTimeUtils.formatShortDateBr(afterPhoto.takenAtEpochMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MashleNeonMint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Slider(
            value = splitFraction,
            onValueChange = { splitFraction = it.coerceIn(0.05f, 0.95f) },
            modifier = Modifier.semantics {
                contentDescription = "Comparador Antes e Depois em ${(splitFraction * 100f).roundToInt()} por cento"
            },
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ProgressPhotoRowCard(
    photo: ProgressPhoto,
    bitmap: ImageBitmap?,
    isBeforeSelected: Boolean,
    isAfterSelected: Boolean,
    showCompareSelectors: Boolean,
    weightUnit: WeightUnit,
    discreteMode: Boolean,
    onSelectBefore: () -> Unit,
    onSelectAfter: () -> Unit,
    onDeleteClick: () -> Unit
) {
    MashleCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = photo.label.ifEmpty { "Foto de progresso" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = photo.label.ifEmpty { "Foto de progresso" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DateTimeUtils.formatDateTimeBr(photo.takenAtEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                photo.weightKgSnapshot?.let { kg ->
                    val weightText = if (discreteMode) {
                        "••• ${weightUnit.symbol}"
                    } else {
                        UnitConverter.formatWeight(kg, weightUnit)
                    }
                    Text(
                        text = "Peso na data: $weightText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (showCompareSelectors) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallSelectPill(
                            text = "Antes",
                            selected = isBeforeSelected,
                            onClick = onSelectBefore
                        )
                        SmallSelectPill(
                            text = "Depois",
                            selected = isAfterSelected,
                            onClick = onSelectAfter
                        )
                    }
                }
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Excluir foto",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SmallSelectPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
