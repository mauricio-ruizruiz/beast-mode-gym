package com.beastmode.gym.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.beastmode.gym.domain.model.CompletedSessionWithSets
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.SwapExerciseOption
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ErrorRed
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage

/**
 * Full-screen "Cambiar rutina" selector with large visual cards and TopCenter cropped covers.
 */
@Composable
fun FullScreenRoutinePickerDialog(
    title: String,
    routines: List<RoutineCardModel>,
    currentRoutineId: String?,
    onSelectRoutine: (RoutineCardModel) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Cerrar",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Selecciona una rutina registrada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(routines, key = { it.id }) { routine ->
                    val isSelected = routine.id == currentRoutineId
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) BeastOrange else SubtleBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .clickable { onSelectRoutine(routine) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BeastDrawableImage(
                                drawableName = routine.coverDrawable,
                                contentDescription = routine.name,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                                fallbackLabel = routine.coverTitle
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to ObsidianBlack.copy(alpha = 0.08f),
                                            0.48f to ObsidianBlack.copy(alpha = 0.62f),
                                            1.0f to ObsidianBlack.copy(alpha = 0.94f)
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianBlack.copy(alpha = 0.82f),
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                        val badgeLabel = when {
                                            routine.isBase && !routine.weekCycle.isNullOrBlank() ->
                                                "SEMANA ${routine.weekCycle} · DÍA ${routine.rotationOrder}"
                                            routine.isBase -> "BASE PPLUL · DÍA ${routine.rotationOrder}"
                                            else -> "RUTINA EXTRA"
                                        }
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BeastAmber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BeastOrange
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = ObsidianBlack,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "ACTUAL",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ObsidianBlack,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = routine.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${routine.exerciseCount} ejercicios · ${routine.totalSets} series",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BeastOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen "Sustituir ejercicio" selector with large visual cards and TopCenter cropped covers.
 */
@Composable
fun FullScreenExerciseSwapDialog(
    currentExerciseName: String,
    options: List<SwapExerciseOption>,
    onSelectOption: (SwapExerciseOption) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Cerrar",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SUSTITUIR EJERCICIO",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Reemplazar: $currentExerciseName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(options, key = { it.id }) { option ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(204.dp)
                            .clickable { onSelectOption(option) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BeastDrawableImage(
                                drawableName = option.drawable,
                                contentDescription = option.name,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                                fallbackLabel = option.name
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to ObsidianBlack.copy(alpha = 0.08f),
                                            0.50f to ObsidianBlack.copy(alpha = 0.62f),
                                            1.0f to ObsidianBlack.copy(alpha = 0.94f)
                                        )
                                    )
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianBlack.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = option.primaryMuscles.joinToString(" · ").uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BeastAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${option.defaultModifier} · Descanso ${option.defaultRestSeconds}s",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class EditSessionField {
    WEIGHT,
    REPS,
    TIME
}

private data class EditSessionKeypadTarget(
    val index: Int,
    val field: EditSessionField
)

/**
 * Full-screen editor for a completed workout session, allowing set adjustments via BeastNumericKeypad
 * and deleting the workout session.
 */
@Composable
fun FullScreenCompletedSessionEditorDialog(
    sessionData: CompletedSessionWithSets,
    onSaveSets: (List<LoggedSetDetail>) -> Unit,
    onDeleteSession: () -> Unit,
    onDismiss: () -> Unit
) {
    val editableSets = remember(sessionData) {
        mutableStateListOf<LoggedSetDetail>().apply { addAll(sessionData.sets) }
    }
    var keypadTarget by remember { mutableStateOf<EditSessionKeypadTarget?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("¿Eliminar entrenamiento?") },
            text = { Text("Esta sesión y todas sus series se borrarán permanentemente del historial.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteSession()
                }) {
                    Text("Eliminar", color = ErrorRed, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = TextPrimary)
                }
            }
        )
    }

    keypadTarget?.let { target ->
        val item = editableSets.getOrNull(target.index)
        if (item != null) {
            val req = when (target.field) {
                EditSessionField.WEIGHT -> KeypadRequest(
                    title = "${item.exerciseName} · Serie #${item.setNumber}",
                    unitSuffix = item.unit,
                    initialValue = formatNumericDisplay(item.weight),
                    mode = if (item.unit == "LBS") NumericKeypadMode.WEIGHT_LBS else NumericKeypadMode.WEIGHT_KG
                )
                EditSessionField.REPS -> KeypadRequest(
                    title = "${item.exerciseName} · Reps #${item.setNumber}",
                    unitSuffix = "REPS",
                    initialValue = item.reps.toString(),
                    mode = NumericKeypadMode.REPS
                )
                EditSessionField.TIME -> KeypadRequest(
                    title = "${item.exerciseName} · Seg #${item.setNumber}",
                    unitSuffix = "SEG",
                    initialValue = item.timeSeconds.toString(),
                    mode = NumericKeypadMode.TIME_SECONDS
                )
            }

            BeastNumericKeypadSheet(
                request = req,
                onConfirm = { raw ->
                    editableSets[target.index] = when (target.field) {
                        EditSessionField.WEIGHT -> item.copy(weight = raw.toDoubleOrNull() ?: 0.0)
                        EditSessionField.REPS -> item.copy(reps = raw.toDoubleOrNull()?.toInt() ?: 0)
                        EditSessionField.TIME -> item.copy(timeSeconds = raw.toDoubleOrNull()?.toInt() ?: 0)
                    }
                    keypadTarget = null
                },
                onDismiss = { keypadTarget = null }
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        BeastCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            containerColor = ObsidianBlack,
                            onClick = onDismiss
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Editar entrenamiento",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sessionData.summary.routineName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = { onSaveSets(editableSets.toList()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Guardar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            val groupedIndices = editableSets.indices.groupBy { editableSets[it].exerciseName }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                groupedIndices.forEach { (exerciseName, indices) ->
                    item(key = exerciseName) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = exerciseName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )

                                indices.forEach { idx ->
                                    val s = editableSets[idx]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "#${s.setNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (s.isCompleted) TextPrimary else TextSecondary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(36.dp)
                                        )

                                        if (s.trackingType == "TIME_SECONDS") {
                                            BeastNumericFieldBox(
                                                valueText = "${s.timeSeconds}",
                                                suffix = "seg",
                                                onClick = { keypadTarget = EditSessionKeypadTarget(idx, EditSessionField.TIME) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            BeastNumericFieldBox(
                                                valueText = formatNumericDisplay(s.weight),
                                                suffix = s.unit.lowercase(),
                                                onClick = { keypadTarget = EditSessionKeypadTarget(idx, EditSessionField.WEIGHT) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (s.trackingType == "DISTANCE_OR_TIME_LOAD") {
                                                BeastNumericFieldBox(
                                                    valueText = "${s.timeSeconds}",
                                                    suffix = "seg",
                                                    onClick = { keypadTarget = EditSessionKeypadTarget(idx, EditSessionField.TIME) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            } else {
                                                BeastNumericFieldBox(
                                                    valueText = "${s.reps}",
                                                    suffix = "reps",
                                                    onClick = { keypadTarget = EditSessionKeypadTarget(idx, EditSessionField.REPS) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        border = BorderStroke(1.dp, ErrorRed),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = ErrorRed
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ELIMINAR ENTRENAMIENTO",
                            style = MaterialTheme.typography.labelLarge,
                            color = ErrorRed,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
