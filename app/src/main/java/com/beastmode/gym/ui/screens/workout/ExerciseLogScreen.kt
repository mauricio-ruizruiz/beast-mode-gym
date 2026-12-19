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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseHistorySessionTable
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.ui.components.BeastNumericFieldBox
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.FullScreenExerciseSwapDialog
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ErrorRed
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class SetFieldTarget {
    WEIGHT,
    REPS,
    TIME
}

private data class ActiveKeypadTarget(
    val setNumber: Int,
    val field: SetFieldTarget
)

/**
 * Level 2 of Active Workout (v3):
 * - statusBarsPadding() so hero image stays below system bar
 * - Flex-end layout anchoring set table at the bottom while giving visual priority to ex_* image above
 * - KG/LBS toggle integrated into the PESO column header
 * - Plate Calculator ONLY inside BeastNumericKeypad (and only when exercise.usesPlates == true)
 * - Exercise History view (data tables only, zero images)
 * - Informational RIR tag
 * - Swipe-left (SwipeToDismissBox) to delete sets
 * - Auto-return to SessionHomeScreen on completing last set of exercise
 */
@Composable
fun ExerciseLogScreen(
    planKey: String,
    viewModel: WorkoutViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToFinish: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val exercise = state.exercises.firstOrNull { it.planKey == planKey }

    var activeTarget by remember { mutableStateOf<ActiveKeypadTarget?>(null) }
    var swapDialogOpen by remember { mutableStateOf(false) }
    var showHistoryTab by remember { mutableStateOf(false) }

    val keepAwake = state.userSettings?.keepScreenOn == true &&
        (state.userSettings?.sleepBehavior != "DIM_AFTER_REST" || state.restTimer.isRunning)
    KeepScreenOnEffect(enabled = keepAwake)

    LaunchedEffect(exercise?.exerciseId) {
        exercise?.exerciseId?.let { viewModel.ensureExerciseHistoryLoaded(it) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                WorkoutEvent.RestTimerFinished -> {
                    HapticHelper.notifyRestFinished(
                        context = context,
                        hapticEnabled = state.userSettings?.hapticFeedback ?: true,
                        soundEnabled = state.userSettings?.soundEffects ?: true
                    )
                }
                WorkoutEvent.SetCompletedTick -> {
                    if (state.userSettings?.hapticFeedback != false) {
                        HapticHelper.vibrateTick(context)
                    }
                }
                WorkoutEvent.ExerciseFinishedReturnToSession -> {
                    onNavigateBack()
                }
                is WorkoutEvent.WorkoutFinished -> onNavigateToFinish(event.sessionId)
            }
        }
    }

    if (exercise == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            TextButton(onClick = onNavigateBack) {
                Text("Volver a la sesión", color = BeastOrange)
            }
        }
        return
    }

    // Full-screen Exercise Swap
    if (swapDialogOpen) {
        FullScreenExerciseSwapDialog(
            currentExerciseName = exercise.exerciseName,
            options = exercise.swapOptions,
            onSelectOption = { chosen ->
                swapDialogOpen = false
                viewModel.swapExercise(exercise.planKey, chosen.id)
            },
            onDismiss = { swapDialogOpen = false }
        )
    }

    // Custom Numeric Keypad Sheet (with Plate Calculator trigger ONLY when editing weight on plate exercises)
    activeTarget?.let { target ->
        val setObj = exercise.sets.firstOrNull { it.setNumber == target.setNumber }
        val hasNextSet = target.setNumber < exercise.sets.size

        val request = when (target.field) {
            SetFieldTarget.WEIGHT -> KeypadRequest(
                title = "Serie #${target.setNumber} · Peso",
                unitSuffix = exercise.activeUnit,
                initialValue = formatNumericDisplay(setObj?.weight ?: 0.0),
                mode = if (exercise.activeUnit == "LBS") NumericKeypadMode.WEIGHT_LBS else NumericKeypadMode.WEIGHT_KG,
                showNextSetAction = true,
                nextActionLabel = if (exercise.trackingType == "DISTANCE_OR_TIME_LOAD") "Segundos" else "Reps",
                showPlateCalculator = exercise.usesPlates
            )
            SetFieldTarget.REPS -> KeypadRequest(
                title = "Serie #${target.setNumber} · Repeticiones",
                unitSuffix = "REPS",
                initialValue = (setObj?.reps ?: 10).toString(),
                mode = NumericKeypadMode.REPS,
                showNextSetAction = hasNextSet,
                nextActionLabel = "Siguiente serie"
            )
            SetFieldTarget.TIME -> KeypadRequest(
                title = "Serie #${target.setNumber} · Tiempo",
                unitSuffix = "SEG",
                initialValue = (setObj?.timeSeconds ?: 45).toString(),
                mode = NumericKeypadMode.TIME_SECONDS,
                showNextSetAction = hasNextSet,
                nextActionLabel = "Siguiente serie"
            )
        }

        fun commitTargetValue(rawValue: String) {
            when (target.field) {
                SetFieldTarget.WEIGHT -> {
                    viewModel.updateSetWeight(
                        exercise.planKey,
                        target.setNumber,
                        rawValue.toDoubleOrNull() ?: 0.0
                    )
                }
                SetFieldTarget.REPS -> {
                    viewModel.updateSetReps(
                        exercise.planKey,
                        target.setNumber,
                        rawValue.toDoubleOrNull()?.toInt() ?: 0
                    )
                }
                SetFieldTarget.TIME -> {
                    viewModel.updateSetTime(
                        exercise.planKey,
                        target.setNumber,
                        rawValue.toDoubleOrNull()?.toInt() ?: 0
                    )
                }
            }
        }

        BeastNumericKeypadSheet(
            request = request,
            hapticEnabled = state.userSettings?.hapticFeedback ?: true,
            onConfirm = { valueStr ->
                commitTargetValue(valueStr)
                activeTarget = null
            },
            onNextSet = { valueStr ->
                commitTargetValue(valueStr)
                activeTarget = when (target.field) {
                    SetFieldTarget.WEIGHT -> {
                        val nextField = if (exercise.trackingType == "DISTANCE_OR_TIME_LOAD") {
                            SetFieldTarget.TIME
                        } else {
                            SetFieldTarget.REPS
                        }
                        ActiveKeypadTarget(target.setNumber, nextField)
                    }
                    SetFieldTarget.REPS, SetFieldTarget.TIME -> {
                        if (hasNextSet) {
                            val firstField = if (exercise.trackingType == "TIME_SECONDS") {
                                SetFieldTarget.TIME
                            } else {
                                SetFieldTarget.WEIGHT
                            }
                            ActiveKeypadTarget(target.setNumber + 1, firstField)
                        } else {
                            null
                        }
                    }
                }
            },
            onDismiss = { activeTarget = null }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        bottomBar = {
            ActiveRestTimerBottomBar(
                restTimer = state.restTimer,
                onAdjust = { viewModel.adjustRestTimer(it) },
                onSkip = { viewModel.skipRestTimer() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            if (showHistoryTab) {
                ExerciseTabularHistoryView(
                    exerciseName = exercise.exerciseName,
                    tables = state.exerciseHistoryByExId[exercise.exerciseId].orEmpty(),
                    onCloseHistory = { showHistoryTab = false },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Top Visual Hero fills remaining vertical weight so set table anchors at bottom (Flex end)
                ExerciseVisualHeroFlexTop(
                    exercise = exercise,
                    showRir = state.userSettings?.showRir != false,
                    onBack = onNavigateBack,
                    onSelectModifier = { mod -> viewModel.selectModifier(exercise.planKey, mod) },
                    onOpenHistory = { showHistoryTab = true },
                    onOpenSwap = { swapDialogOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                // Bottom-anchored Set Registration Panel (Flex end)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseSetHeaderRow(
                        trackingType = exercise.trackingType,
                        unit = exercise.activeUnit,
                        canSwitchUnit = state.userSettings?.quickExerciseUnitSwitch == true &&
                            exercise.trackingType != "TIME_SECONDS",
                        onToggleUnit = { viewModel.toggleExerciseUnit(exercise.planKey) }
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 276.dp)
                    ) {
                        items(
                            items = exercise.sets,
                            key = { "${exercise.planKey}_${it.setNumber}_${exercise.sets.size}" }
                        ) { set ->
                            SwipeableExerciseSetRow(
                                set = set,
                                canDelete = exercise.sets.size > 1,
                                trackingType = exercise.trackingType,
                                activeField = activeTarget?.takeIf { it.setNumber == set.setNumber }?.field,
                                onClickWeight = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.WEIGHT) },
                                onClickReps = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.REPS) },
                                onClickTime = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.TIME) },
                                onToggleComplete = { viewModel.toggleSetCompleted(exercise.planKey, set.setNumber) },
                                onDeleteSet = { viewModel.removeSet(exercise.planKey, set.setNumber) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.addSet(exercise.planKey) },
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = BeastAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AÑADIR SERIE",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseVisualHeroFlexTop(
    exercise: WorkoutExercisePlan,
    showRir: Boolean,
    onBack: () -> Unit,
    onSelectModifier: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modifierExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        BeastDrawableImage(
            drawableName = exercise.drawable,
            contentDescription = exercise.exerciseName,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.2f),
                        0.48f to Color.Transparent,
                        0.76f to Color(0xCC121214),
                        1.0f to ObsidianBlack
                    )
                )
        )

        // Top action icons over image (Back on left; History + Swap on right — NO plate calculator icon here)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.76f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Mapa de sesión",
                    tint = TextPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianBlack.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.clickable { onOpenHistory() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Historial de ejercicio",
                            tint = BeastAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Historial",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }

                if (exercise.swapOptions.isNotEmpty()) {
                    IconButton(
                        onClick = onOpenSwap,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.78f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Sustituir ejercicio",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Bottom integrated title, muscles, informational RIR tag, and modifier selector
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = exercise.primaryMuscles.joinToString(" · ").uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = BeastAmber
            )
            Text(
                text = exercise.exerciseName,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    val rirLabel = if (showRir) " · Meta RIR ${exercise.targetRir}" else ""
                    Text(
                        text = "${exercise.sets.size} × ${exercise.repRange}$rirLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable(enabled = exercise.compatibleModifiers.size > 1) {
                            modifierExpanded = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = BeastAmber,
                                modifier = Modifier.size(14.dp)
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
            }
        }
    }
}

@Composable
private fun ExerciseSetHeaderRow(
    trackingType: String,
    unit: String,
    canSwitchUnit: Boolean,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "SERIE",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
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
                TappableWeightHeader(
                    baseLabel = "CARGA",
                    unit = unit,
                    canSwitchUnit = canSwitchUnit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "TIEMPO (SEG)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
            "BODYWEIGHT_OPTIONAL_LOAD" -> {
                TappableWeightHeader(
                    baseLabel = "LASTRE",
                    unit = unit,
                    canSwitchUnit = canSwitchUnit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
            else -> {
                TappableWeightHeader(
                    baseLabel = "PESO",
                    unit = unit,
                    canSwitchUnit = canSwitchUnit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            text = "LISTO",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
private fun TappableWeightHeader(
    baseLabel: String,
    unit: String,
    canSwitchUnit: Boolean,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = canSwitchUnit) { onToggleUnit() }
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = if (canSwitchUnit) "$baseLabel ($unit) ⇄" else "$baseLabel ($unit)",
            style = MaterialTheme.typography.labelSmall,
            color = if (canSwitchUnit) BeastOrange else TextSecondary,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableExerciseSetRow(
    set: WorkoutSetInput,
    canDelete: Boolean,
    trackingType: String,
    activeField: SetFieldTarget?,
    onClickWeight: () -> Unit,
    onClickReps: () -> Unit,
    onClickTime: () -> Unit,
    onToggleComplete: () -> Unit,
    onDeleteSet: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = canDelete,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart && canDelete) {
                onDeleteSet()
            }
        },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ErrorRed.copy(alpha = 0.85f))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Eliminar serie",
                    tint = TextPrimary
                )
            }
        }
    ) {
        val rowBg by animateColorAsState(
            targetValue = if (set.isCompleted) SuccessGreen.copy(alpha = 0.14f) else SurfaceCard,
            label = "exerciseSetRowBg"
        )
        val rowBorder = if (set.isCompleted) SuccessGreen.copy(alpha = 0.55f) else SubtleBorder

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = rowBg,
            border = BorderStroke(1.dp, rowBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "#${set.setNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (set.isCompleted) SuccessGreen else BeastAmber,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(38.dp)
                )

                when (trackingType) {
                    "TIME_SECONDS" -> {
                        BeastNumericFieldBox(
                            valueText = "${set.timeSeconds}",
                            suffix = "seg",
                            isHighlighted = activeField == SetFieldTarget.TIME,
                            onClick = onClickTime,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    "DISTANCE_OR_TIME_LOAD" -> {
                        BeastNumericFieldBox(
                            valueText = formatNumericDisplay(set.weight),
                            suffix = set.unit.lowercase(),
                            isHighlighted = activeField == SetFieldTarget.WEIGHT,
                            onClick = onClickWeight,
                            modifier = Modifier.weight(1f)
                        )
                        BeastNumericFieldBox(
                            valueText = "${set.timeSeconds}",
                            suffix = "seg",
                            isHighlighted = activeField == SetFieldTarget.TIME,
                            onClick = onClickTime,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        val weightText = if (trackingType == "BODYWEIGHT_OPTIONAL_LOAD" && set.weight == 0.0) {
                            "BW"
                        } else {
                            formatNumericDisplay(set.weight)
                        }
                        BeastNumericFieldBox(
                            valueText = weightText,
                            suffix = if (weightText == "BW") "" else set.unit.lowercase(),
                            isHighlighted = activeField == SetFieldTarget.WEIGHT,
                            onClick = onClickWeight,
                            modifier = Modifier.weight(1f)
                        )
                        BeastNumericFieldBox(
                            valueText = "${set.reps}",
                            suffix = "reps",
                            isHighlighted = activeField == SetFieldTarget.REPS,
                            onClick = onClickReps,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (set.isCompleted) SuccessGreen else ObsidianBlack,
                    border = BorderStroke(1.dp, if (set.isCompleted) SuccessGreen else SubtleBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onToggleComplete() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completar serie",
                            tint = if (set.isCompleted) ObsidianBlack else TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Data-Table Exercise History view (NO images).
 */
@Composable
private fun ExerciseTabularHistoryView(
    exerciseName: String,
    tables: List<ExerciseHistorySessionTable>,
    onCloseHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember {
        DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm", Locale.forLanguageTag("es"))
    }

    Column(modifier = modifier.background(ObsidianBlack)) {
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
                IconButton(onClick = onCloseHistory) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver al registro",
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = "HISTORIAL DEL EJERCICIO",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeastAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (tables.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aún no hay series previas registradas para este ejercicio.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tables, key = { it.sessionId }) { sessionTable ->
                    val dateStr = Instant.ofEpochMilli(sessionTable.finishedAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(dateFmt)
                        .replace(".", "")

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SubtleBorder),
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
                                Text(
                                    text = dateStr.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BeastOrange,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = sessionTable.routineName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            HorizontalDivider(color = SubtleBorder)

                            // Table Headers
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "SERIE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.width(52.dp)
                                )
                                Text(
                                    text = "CARGA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "REPS / SEG",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "MODIFICADOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            sessionTable.rows.forEach { r ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${r.setNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BeastAmber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    val loadText = when {
                                        r.trackingType == "TIME_SECONDS" -> "—"
                                        r.trackingType == "BODYWEIGHT_OPTIONAL_LOAD" && r.weight == 0.0 -> "BW"
                                        else -> "${formatNumericDisplay(r.weight)} ${r.unit}"
                                    }
                                    Text(
                                        text = loadText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val repText = if (r.trackingType == "TIME_SECONDS" || r.trackingType == "DISTANCE_OR_TIME_LOAD") {
                                        "${r.timeSeconds}s"
                                    } else {
                                        "${r.reps} reps"
                                    }
                                    Text(
                                        text = repText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = r.modifier,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
