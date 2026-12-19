package com.beastmode.gym.ui.screens.routines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.RoutineExerciseSummary
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ErrorRed
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage

private enum class RoutineNumField {
    SETS,
    REPS,
    RIR,
    REST
}

private data class EditorKeypadTarget(
    val exerciseIndex: Int,
    val field: RoutineNumField
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    routineId: String,
    viewModel: RoutinesViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.editorState.collectAsStateWithLifecycle()
    var showAddExerciseSheet by remember { mutableStateOf(false) }
    var keypadTarget by remember { mutableStateOf<EditorKeypadTarget?>(null) }

    LaunchedEffect(routineId) {
        viewModel.openEditor(routineId)
    }

    LaunchedEffect(state.savedCompleted) {
        if (state.savedCompleted) {
            onNavigateBack()
        }
    }

    // Custom Numeric Keypad for all numeric routine parameters (Sets, Reps, RIR, Rest)
    keypadTarget?.let { target ->
        val ex = state.exercises.getOrNull(target.exerciseIndex)
        if (ex != null) {
            val request = when (target.field) {
                RoutineNumField.SETS -> KeypadRequest(
                    title = "${ex.name} · Series",
                    unitSuffix = "SERIES",
                    initialValue = ex.sets.toString(),
                    mode = NumericKeypadMode.REPS
                )
                RoutineNumField.REPS -> KeypadRequest(
                    title = "${ex.name} · Reps objetivo",
                    unitSuffix = "REPS",
                    initialValue = ex.repRange.filter(Char::isDigit).take(2).ifBlank { "10" },
                    mode = NumericKeypadMode.REPS
                )
                RoutineNumField.RIR -> KeypadRequest(
                    title = "${ex.name} · RIR",
                    unitSuffix = "RIR",
                    initialValue = ex.targetRir.toString(),
                    mode = NumericKeypadMode.RIR
                )
                RoutineNumField.REST -> KeypadRequest(
                    title = "${ex.name} · Descanso",
                    unitSuffix = "SEG",
                    initialValue = ex.restSeconds.toString(),
                    mode = NumericKeypadMode.TIME_SECONDS
                )
            }

            BeastNumericKeypadSheet(
                request = request,
                onConfirm = { valStr ->
                    val intVal = valStr.toDoubleOrNull()?.toInt() ?: 1
                    when (target.field) {
                        RoutineNumField.SETS -> viewModel.updateExerciseSets(target.exerciseIndex, intVal)
                        RoutineNumField.REPS -> viewModel.updateExerciseReps(target.exerciseIndex, intVal)
                        RoutineNumField.RIR -> viewModel.updateExerciseRir(target.exerciseIndex, intVal)
                        RoutineNumField.REST -> viewModel.updateExerciseRest(target.exerciseIndex, intVal)
                    }
                    keypadTarget = null
                },
                onDismiss = { keypadTarget = null }
            )
        }
    }

    if (showAddExerciseSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var categoryFilter by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showAddExerciseSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceCard,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AÑADIR EJERCICIO",
                    style = MaterialTheme.typography.titleMedium,
                    color = BeastAmber,
                    fontWeight = FontWeight.Black
                )

                val filters = listOf(
                    null to "Todos",
                    "PUSH" to "Empuje",
                    "PULL" to "Tracción",
                    "LEGS" to "Pierna",
                    "CALISTHENICS_CORE" to "Core / Calistenia"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { (key, label) ->
                        val selected = categoryFilter == key
                        FilterChip(
                            selected = selected,
                            onClick = { categoryFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BeastOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = SurfaceElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }

                val filtered = state.exerciseCatalog.filter {
                    categoryFilter == null || it.category == categoryFilter
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.height(440.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.addExerciseFromCatalog(item)
                                    showAddExerciseSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BeastDrawableImage(
                                    drawableName = item.drawable,
                                    contentDescription = item.name,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = item.primaryMuscles.joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BeastAmber
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Añadir",
                                    tint = BeastOrange
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = if (state.routineId == null) "NUEVA RUTINA" else "EDITAR RUTINA",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Button(
                        onClick = { viewModel.saveRoutine() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GUARDAR", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "PORTADA VISUAL (16:9)",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeastAmber
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.availableCovers, key = { it.id }) { cover ->
                        val selected = cover.id == state.selectedCoverId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BeastOrange else SubtleBorder),
                            modifier = Modifier
                                .width(156.dp)
                                .aspectRatio(16f / 9f)
                                .clickable { viewModel.selectCover(cover.id) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                BeastDrawableImage(
                                    drawableName = cover.drawable,
                                    contentDescription = cover.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                                            )
                                        )
                                )
                                Text(
                                    text = cover.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) BeastOrange else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { viewModel.updateName(it) },
                    label = { Text("Nombre de la rutina") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeastOrange,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = BeastAmber,
                        unfocusedLabelColor = TextSecondary,
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EJERCICIOS (${state.exercises.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    Text(
                        text = "Toca valores para teclado Beast",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            itemsIndexed(state.exercises) { index, ex ->
                RoutineEditorExerciseCard(
                    index = index,
                    total = state.exercises.size,
                    exercise = ex,
                    onMoveUp = { viewModel.moveExercise(index, -1) },
                    onMoveDown = { viewModel.moveExercise(index, 1) },
                    onRemove = { viewModel.removeExerciseAt(index) },
                    onEditField = { field -> keypadTarget = EditorKeypadTarget(index, field) }
                )
            }

            item {
                OutlinedButton(
                    onClick = { showAddExerciseSheet = true },
                    border = BorderStroke(1.dp, BeastOrange),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = BeastOrange
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AÑADIR EJERCICIO A LA RUTINA",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastOrange,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineEditorExerciseCard(
    index: Int,
    total: Int,
    exercise: RoutineExerciseSummary,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onEditField: (RoutineNumField) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeastDrawableImage(
                    drawableName = exercise.drawable,
                    contentDescription = exercise.name,
                    modifier = Modifier
                        .width(76.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(8.dp))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${index + 1} · ${exercise.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = exercise.modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Subir",
                            tint = if (index > 0) TextPrimary else SubtleBorder
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < total - 1,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Bajar",
                            tint = if (index < total - 1) TextPrimary else SubtleBorder
                        )
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Quitar",
                        tint = ErrorRed
                    )
                }
            }

            // Tappable numeric parameter pills (uses BeastNumericKeypadSheet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumericParamChip(
                    label = "SERIES",
                    value = "${exercise.sets}",
                    onClick = { onEditField(RoutineNumField.SETS) },
                    modifier = Modifier.weight(1f)
                )
                NumericParamChip(
                    label = "REPS",
                    value = exercise.repRange,
                    onClick = { onEditField(RoutineNumField.REPS) },
                    modifier = Modifier.weight(1f)
                )
                NumericParamChip(
                    label = "RIR",
                    value = "${exercise.targetRir}",
                    onClick = { onEditField(RoutineNumField.RIR) },
                    modifier = Modifier.weight(1f)
                )
                NumericParamChip(
                    label = "DESCANSO",
                    value = "${exercise.restSeconds}s",
                    onClick = { onEditField(RoutineNumField.REST) },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
private fun NumericParamChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = BeastAmber,
                fontWeight = FontWeight.Black
            )
        }
    }
}
