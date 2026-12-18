package com.beastmode.gym.ui.screens.workout

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SuccessGreen
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import com.beastmode.gym.ui.util.HapticHelper
import com.beastmode.gym.ui.util.KeepScreenOnEffect
import java.util.Locale

@Composable
fun WorkoutPlayerScreen(
    viewModel: WorkoutViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToFinish: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    KeepScreenOnEffect(enabled = state.userSettings?.keepScreenOn ?: true)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                WorkoutEvent.RestTimerFinished -> HapticHelper.vibrateRestFinished(context)
                WorkoutEvent.SetCompletedTick -> HapticHelper.vibrateTick(context)
                is WorkoutEvent.WorkoutFinished -> onNavigateToFinish(event.sessionId)
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("¿Salir del entrenamiento?") },
            text = { Text("Si sales ahora, esta sesión no se guardará.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onNavigateBack()
                }) {
                    Text("Salir", color = BeastOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Continuar", color = TextPrimary)
                }
            }
        )
    }

    state.plateCalculatorInitialKg?.let { initialKg ->
        PlateCalculatorSheet(
            initialWeightKg = initialKg,
            onDismiss = { viewModel.closePlateCalculator() }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            WorkoutTopBar(
                routineName = state.routineName,
                elapsedSeconds = state.elapsedSeconds,
                isSaving = state.isSaving,
                onBackClick = { showDiscardDialog = true },
                onPlateCalculatorClick = {
                    viewModel.openPlateCalculator(60.0, "KG")
                },
                onFinishClick = { viewModel.finishWorkout() }
            )
        },
        bottomBar = {
            RestTimerBottomBar(
                restTimer = state.restTimer,
                defaultRestSeconds = state.userSettings?.defaultRestSeconds ?: 90,
                onStartManual = { viewModel.startRestTimer(null) },
                onAdjust = { delta -> viewModel.adjustRestTimer(delta) },
                onSkip = { viewModel.skipRestTimer() }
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
                CircularProgressIndicator(color = BeastOrange)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(state.exercises, key = { it.planKey }) { exercise ->
                    WorkoutExerciseCard(
                        exercise = exercise,
                        settings = state.userSettings,
                        onSelectModifier = { mod -> viewModel.selectModifier(exercise.planKey, mod) },
                        onSwapExercise = { newId -> viewModel.swapExercise(exercise.planKey, newId) },
                        onToggleUnit = { viewModel.toggleExerciseUnit(exercise.planKey) },
                        onOpenPlates = { w -> viewModel.openPlateCalculator(w, exercise.activeUnit) },
                        onWeightChange = { setNum, w -> viewModel.updateSetWeight(exercise.planKey, setNum, w) },
                        onRepsChange = { setNum, r -> viewModel.updateSetReps(exercise.planKey, setNum, r) },
                        onTimeChange = { setNum, t -> viewModel.updateSetTime(exercise.planKey, setNum, t) },
                        onToggleComplete = { setNum -> viewModel.toggleSetCompleted(exercise.planKey, setNum) },
                        onAddSet = { viewModel.addSet(exercise.planKey) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkoutTopBar(
    routineName: String,
    elapsedSeconds: Int,
    isSaving: Boolean,
    onBackClick: () -> Unit,
    onPlateCalculatorClick: () -> Unit,
    onFinishClick: () -> Unit
) {
    Surface(
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routineName.ifBlank { "Entrenamiento" },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatSecondsClock(elapsedSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    color = BeastAmber
                )
            }

            IconButton(onClick = onPlateCalculatorClick) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = "Calculadora de Discos",
                    tint = BeastOrange
                )
            }

            Button(
                onClick = onFinishClick,
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BeastOrange,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = if (isSaving) "..." else "FINALIZAR",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun WorkoutExerciseCard(
    exercise: WorkoutExercisePlan,
    settings: UserSettings?,
    onSelectModifier: (String) -> Unit,
    onSwapExercise: (String) -> Unit,
    onToggleUnit: () -> Unit,
    onOpenPlates: (Double) -> Unit,
    onWeightChange: (Int, Double) -> Unit,
    onRepsChange: (Int, Int) -> Unit,
    onTimeChange: (Int, Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
    onAddSet: () -> Unit
) {
    var modifierExpanded by remember { mutableStateOf(false) }
    var swapDialogOpen by remember { mutableStateOf(false) }

    if (swapDialogOpen) {
        AlertDialog(
            onDismissRequest = { swapDialogOpen = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            title = { Text("Sustituir ejercicio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    exercise.swapOptions.forEach { option ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    swapDialogOpen = false
                                    onSwapExercise(option.id)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = option.primaryMuscles.joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BeastAmber
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapDialogOpen = false }) {
                    Text("Cerrar", color = BeastOrange)
                }
            }
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with 4:3 image + title & target
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BeastDrawableImage(
                    drawableName = exercise.drawable,
                    contentDescription = exercise.exerciseName,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp)),
                    fallbackLabel = exercise.primaryMuscles.firstOrNull()
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = exercise.primaryMuscles.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SurfaceElevated
                        ) {
                            Text(
                                text = "${exercise.sets.size} × ${exercise.repRange}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BeastAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        if (settings?.showRir != false) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BeastOrange.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "RIR ${exercise.targetRir}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BeastOrange,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Modifier + quick actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable(enabled = exercise.compatibleModifiers.size > 1) {
                            modifierExpanded = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Modificador",
                                tint = BeastAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = exercise.activeModifier,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = modifierExpanded,
                        onDismissRequest = { modifierExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        exercise.compatibleModifiers.forEach { mod ->
                            DropdownMenuItem(
                                text = { Text(mod, color = TextPrimary) },
                                onClick = {
                                    modifierExpanded = false
                                    onSelectModifier(mod)
                                }
                            )
                        }
                    }
                }

                if (settings?.quickExerciseUnitSwitch == true && exercise.trackingType != "TIME_SECONDS") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable { onToggleUnit() }
                    ) {
                        Text(
                            text = exercise.activeUnit,
                            style = MaterialTheme.typography.labelMedium,
                            color = BeastOrange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (exercise.usesBarbell) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable {
                            val firstWeight = exercise.sets.firstOrNull()?.weight ?: 40.0
                            onOpenPlates(firstWeight)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = "Discos barra",
                            tint = BeastOrange,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }

                if (exercise.swapOptions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable { swapDialogOpen = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Cambiar ejercicio",
                            tint = TextPrimary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Column headers
            SetTableHeader(
                trackingType = exercise.trackingType,
                unit = exercise.activeUnit
            )

            val weightStep = if (exercise.activeUnit == "LBS") {
                settings?.lbsIncrement ?: 5.0
            } else {
                settings?.kgIncrement ?: 2.5
            }

            exercise.sets.forEach { set ->
                SetLogRow(
                    set = set,
                    trackingType = exercise.trackingType,
                    weightStep = weightStep,
                    onWeightChange = { onWeightChange(set.setNumber, it) },
                    onRepsChange = { onRepsChange(set.setNumber, it) },
                    onTimeChange = { onTimeChange(set.setNumber, it) },
                    onToggleComplete = { onToggleComplete(set.setNumber) }
                )
            }

            OutlinedButton(
                onClick = onAddSet,
                border = BorderStroke(1.dp, SubtleBorder),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = BeastAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Añadir Serie",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun SetTableHeader(trackingType: String, unit: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "SERIE",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(42.dp)
        )
        when (trackingType) {
            "TIME_SECONDS" -> {
                Text(
                    text = "TIEMPO (SEG)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
            "DISTANCE_OR_TIME_LOAD" -> {
                Text(
                    text = "CARGA ($unit)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.2f)
                )
                Text(
                    text = "SEG",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.9f)
                )
            }
            "BODYWEIGHT_OPTIONAL_LOAD" -> {
                Text(
                    text = "LASTRE ($unit)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.2f)
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.9f)
                )
            }
            else -> {
                Text(
                    text = "PESO ($unit)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.2f)
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
        Text(
            text = "OK",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
private fun SetLogRow(
    set: WorkoutSetInput,
    trackingType: String,
    weightStep: Double,
    onWeightChange: (Double) -> Unit,
    onRepsChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onToggleComplete: () -> Unit
) {
    val rowBg by animateColorAsState(
        targetValue = if (set.isCompleted) SuccessGreen.copy(alpha = 0.12f) else SurfaceElevated,
        label = "setRowBg"
    )
    val rowBorder = if (set.isCompleted) SuccessGreen.copy(alpha = 0.45f) else SubtleBorder

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "#${set.setNumber}",
                style = MaterialTheme.typography.titleSmall,
                color = if (set.isCompleted) SuccessGreen else BeastAmber,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(36.dp)
            )

            when (trackingType) {
                "TIME_SECONDS" -> {
                    NumericStepperCell(
                        valueText = set.timeSeconds.toString(),
                        onDecrement = { onTimeChange((set.timeSeconds - 5).coerceAtLeast(0)) },
                        onIncrement = { onTimeChange(set.timeSeconds + 5) },
                        onDirectInput = { text ->
                            onTimeChange(text.toIntOrNull() ?: 0)
                        },
                        isDecimal = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                "DISTANCE_OR_TIME_LOAD" -> {
                    NumericStepperCell(
                        valueText = formatKgValue(set.weight),
                        onDecrement = { onWeightChange((set.weight - weightStep).coerceAtLeast(0.0)) },
                        onIncrement = { onWeightChange(set.weight + weightStep) },
                        onDirectInput = { text ->
                            onWeightChange(text.toDoubleOrNull() ?: 0.0)
                        },
                        isDecimal = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    NumericStepperCell(
                        valueText = set.timeSeconds.toString(),
                        onDecrement = { onTimeChange((set.timeSeconds - 5).coerceAtLeast(0)) },
                        onIncrement = { onTimeChange(set.timeSeconds + 5) },
                        onDirectInput = { text ->
                            onTimeChange(text.toIntOrNull() ?: 0)
                        },
                        isDecimal = false,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                else -> {
                    NumericStepperCell(
                        valueText = formatKgValue(set.weight),
                        onDecrement = { onWeightChange((set.weight - weightStep).coerceAtLeast(0.0)) },
                        onIncrement = { onWeightChange(set.weight + weightStep) },
                        onDirectInput = { text ->
                            onWeightChange(text.toDoubleOrNull() ?: 0.0)
                        },
                        isDecimal = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    NumericStepperCell(
                        valueText = set.reps.toString(),
                        onDecrement = { onRepsChange((set.reps - 1).coerceAtLeast(0)) },
                        onIncrement = { onRepsChange(set.reps + 1) },
                        onDirectInput = { text ->
                            onRepsChange(text.toIntOrNull() ?: 0)
                        },
                        isDecimal = false,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (set.isCompleted) SuccessGreen else ObsidianBlack,
                border = BorderStroke(1.dp, if (set.isCompleted) SuccessGreen else SubtleBorder),
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onToggleComplete() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Completar serie",
                        tint = if (set.isCompleted) ObsidianBlack else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NumericStepperCell(
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onDirectInput: (String) -> Unit,
    isDecimal: Boolean,
    modifier: Modifier = Modifier
) {
    var localText by remember(valueText) { mutableStateOf(valueText) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxSize()
                    .clickable { onDecrement() },
                contentAlignment = Alignment.Center
            ) {
                Text("-", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            BasicTextField(
                value = localText,
                onValueChange = { input ->
                    val valid = if (isDecimal) {
                        input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))
                    } else {
                        input.isEmpty() || input.all { it.isDigit() }
                    }
                    if (valid) {
                        localText = input
                        onDirectInput(input)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
                ),
                textStyle = TextStyle(
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(BeastOrange),
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxSize()
                    .clickable { onIncrement() },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = BeastAmber, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun RestTimerBottomBar(
    restTimer: RestTimerState,
    defaultRestSeconds: Int,
    onStartManual: () -> Unit,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit
) {
    Surface(
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (restTimer.isRunning) BeastOrange else SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
        ) {
            if (restTimer.isRunning && restTimer.totalSeconds > 0) {
                val progress = restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = BeastOrange,
                    trackColor = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (restTimer.isRunning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = BeastOrange
                        )
                        Column {
                            Text(
                                text = "DESCANSO",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = formatSecondsClock(restTimer.remainingSeconds),
                                style = MaterialTheme.typography.titleLarge,
                                color = BeastOrange,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onAdjust(-15) },
                            border = BorderStroke(1.dp, SubtleBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("-15s", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onAdjust(15) },
                            border = BorderStroke(1.dp, SubtleBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("+15s", color = BeastAmber)
                        }
                        Button(
                            onClick = onSkip,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BeastOrange,
                                contentColor = ObsidianBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Saltar", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                        Text(
                            text = "Descanso listo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = onStartManual,
                        border = BorderStroke(1.dp, BeastOrange),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = "Iniciar Descanso (${defaultRestSeconds}s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = BeastOrange
                        )
                    }
                }
            }
        }
    }
}

fun formatSecondsClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
