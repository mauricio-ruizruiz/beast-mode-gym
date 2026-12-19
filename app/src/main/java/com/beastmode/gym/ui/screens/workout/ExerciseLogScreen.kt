package com.beastmode.gym.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseHistorySessionTable
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastNumericFieldBox
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.BeastRirSelectorSheet
import com.beastmode.gym.ui.components.FullScreenExerciseSwapDialog
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.components.formatNumericDisplay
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
import com.beastmode.gym.ui.util.HapticHelper
import com.beastmode.gym.ui.util.KeepScreenOnEffect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
 * Level 2 of Active Workout (v4):
 * - All top icon buttons are 40.dp CircleShape aligned on the same horizontal row
 * - No green anywhere (BeastOrange & TextPrimary over neutral #1C1C1F / #2C2C32)
 * - No "Meta RIR 1" in top chip; dedicated per-set RIR column opening BeastRirSelectorSheet (0..5)
 * - KG/LBS toggle always active on PESO column header
 * - Haptic double-pulse + visual horizontal shake & orange glow before returning on final set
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
    val haptics = LocalHapticFeedback.current
    val exercise = state.exercises.firstOrNull { it.planKey == planKey }

    var activeTarget by remember { mutableStateOf<ActiveKeypadTarget?>(null) }
    var activeRirSetNumber by remember { mutableStateOf<Int?>(null) }
    var swapDialogOpen by remember { mutableStateOf(false) }
    var showHistoryTab by remember { mutableStateOf(false) }

    val shakeOffsetPx = remember { Animatable(0f) }
    val pulseGlowAlpha = remember { Animatable(0f) }

    val keepAwake = state.userSettings?.keepScreenOn == true &&
        (state.userSettings?.sleepBehavior != "DIM_AFTER_REST" || state.restTimer.isRunning)
    KeepScreenOnEffect(enabled = keepAwake)

    val isAnyModalOpen = activeTarget != null || activeRirSetNumber != null || swapDialogOpen
    LaunchedEffect(isAnyModalOpen) {
        viewModel.setStandbyPaused(isAnyModalOpen)
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.setStandbyPaused(false)
        }
    }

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
                        soundEnabled = state.userSettings?.soundEffects ?: true,
                        hapticIntensity = state.userSettings?.hapticIntensity,
                        soundTone = state.userSettings?.soundTone
                    )
                }
                WorkoutEvent.SetCompletedTick -> {
                    if (state.userSettings?.hapticFeedback != false) {
                        HapticHelper.vibrateTick(context, state.userSettings?.hapticIntensity)
                    }
                }
                WorkoutEvent.ExerciseCompletedCelebrateAndReturn -> {
                    if (state.userSettings?.hapticFeedback != false) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        HapticHelper.vibrateExerciseCompleted(context, state.userSettings?.hapticIntensity)
                    }
                    coroutineScope {
                        launch {
                            pulseGlowAlpha.snapTo(0.65f)
                            pulseGlowAlpha.animateTo(0f, animationSpec = tween(durationMillis = 380))
                        }
                        launch {
                            shakeOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = keyframes {
                                    durationMillis = 360
                                    0f at 0
                                    (-22f) at 60
                                    22f at 120
                                    (-15f) at 180
                                    15f at 240
                                    (-7f) at 300
                                    0f at 360
                                }
                            )
                        }
                    }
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

    // Exclusive Tactile RIR Selector (0..5) — NO numeric or system keyboard
    activeRirSetNumber?.let { setNum ->
        val setObj = exercise.sets.firstOrNull { it.setNumber == setNum }
        BeastRirSelectorSheet(
            setNumber = setNum,
            currentRir = setObj?.rir ?: 1,
            hapticEnabled = state.userSettings?.hapticFeedback ?: true,
            onSelectRir = { chosenRir ->
                viewModel.updateSetRir(exercise.planKey, setNum, chosenRir)
                activeRirSetNumber = null
            },
            onDismiss = { activeRirSetNumber = null }
        )
    }

    // Custom Numeric Keypad Sheet for Weight / Reps / Time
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
            onDismiss = { activeTarget = null }
        )
    }

    WorkoutStandbyContainer(
        isStandbyActive = state.isStandbyActive,
        stripDrawable = exercise.drawable,
        contextTitle = exercise.exerciseName,
        elapsedSeconds = state.elapsedSeconds,
        restTimer = state.restTimer,
        onUserTouch = { viewModel.registerUserInteraction() },
        onUnlockStandby = { viewModel.registerUserInteraction() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
                .offset { IntOffset(shakeOffsetPx.value.roundToInt(), 0) }
                .then(
                    if (pulseGlowAlpha.value > 0.01f) {
                        Modifier.border(2.dp, BeastOrange.copy(alpha = pulseGlowAlpha.value))
                    } else {
                        Modifier
                    }
                )
        ) {
            if (showHistoryTab) {
                ExerciseTabularHistoryView(
                    exerciseName = exercise.exerciseName,
                    tables = state.exerciseHistoryByExId[exercise.exerciseId].orEmpty(),
                    onCloseHistory = { showHistoryTab = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                ExerciseVisualHeroFlexTop(
                    exercise = exercise,
                    onBack = onNavigateBack,
                    onSelectModifier = { mod -> viewModel.selectModifier(exercise.planKey, mod) },
                    onOpenHistory = { showHistoryTab = true },
                    onOpenSwap = { swapDialogOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                // Bottom-anchored Set Table (SERIE | PESO | REPS | RIR | OK)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseSetHeaderRow(
                        trackingType = exercise.trackingType,
                        unit = exercise.activeUnit,
                        onToggleUnit = { viewModel.toggleExerciseUnit(exercise.planKey) }
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 264.dp)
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
                                isRirHighlighted = activeRirSetNumber == set.setNumber,
                                onClickWeight = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.WEIGHT) },
                                onClickReps = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.REPS) },
                                onClickTime = { activeTarget = ActiveKeypadTarget(set.setNumber, SetFieldTarget.TIME) },
                                onClickRir = { activeRirSetNumber = set.setNumber },
                                onToggleComplete = { viewModel.toggleSetCompleted(exercise.planKey, set.setNumber) },
                                onDeleteSet = { viewModel.removeSet(exercise.planKey, set.setNumber) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.addSet(exercise.planKey) },
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = TextPrimary,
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

            // Fixed 64.dp bottom slot for Rest Timer so tapping OK NEVER resizes or shifts the hero image or set table
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(ObsidianBlack),
                contentAlignment = Alignment.BottomCenter
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.restTimer.isRunning,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 }
                ) {
                    FixedSlotRestTimerBar(
                        restTimer = state.restTimer,
                        onAdjust = { viewModel.adjustRestTimer(it) },
                        onSkip = { viewModel.skipRestTimer() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseVisualHeroFlexTop(
    exercise: WorkoutExercisePlan,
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
        // Lighter 0.65f scrim so exercise illustrations pop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.14f),
                        0.48f to Color.Transparent,
                        0.76f to ObsidianBlack.copy(alpha = 0.65f),
                        1.0f to ObsidianBlack
                    )
                )
        )

        // All 40.dp CircleShape icon buttons aligned on the exact same horizontal row
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BeastCircleIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Mapa de sesión",
                onClick = onBack
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BeastCircleIconButton(
                    icon = Icons.Default.History,
                    contentDescription = "Historial de ejercicio",
                    tint = TextPrimary,
                    onClick = onOpenHistory
                )

                if (exercise.swapOptions.isNotEmpty()) {
                    BeastCircleIconButton(
                        icon = Icons.Default.SwapHoriz,
                        contentDescription = "Sustituir ejercicio",
                        tint = TextPrimary,
                        onClick = onOpenSwap
                    )
                }
            }
        }

        // Bottom integrated title, muscles, sets×repRange pill (NO fixed "Meta RIR 1"), and modifier chip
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
                color = TextSecondary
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
                    shape = RoundedCornerShape(50),
                    color = SurfaceCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = "${exercise.sets.size} × ${exercise.repRange}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SurfaceCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.clickable(enabled = exercise.compatibleModifiers.size > 1) {
                            modifierExpanded = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = TextSecondary,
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
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "SERIE",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(38.dp)
        )
        when (trackingType) {
            "TIME_SECONDS" -> {
                Text(
                    text = "TIEMPO (SEG)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(2f)
                )
            }
            "DISTANCE_OR_TIME_LOAD" -> {
                TappableWeightHeader(
                    baseLabel = "CARGA",
                    unit = unit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1.1f)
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
                TappableWeightHeader(
                    baseLabel = "LASTRE",
                    unit = unit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1.1f)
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
                TappableWeightHeader(
                    baseLabel = "PESO",
                    unit = unit,
                    onToggleUnit = onToggleUnit,
                    modifier = Modifier.weight(1.1f)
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
            text = "RIR",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(48.dp)
        )
        Text(
            text = "OK",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(40.dp)
        )
    }
}

@Composable
private fun TappableWeightHeader(
    baseLabel: String,
    unit: String,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onToggleUnit() }
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = "$baseLabel ($unit) ⇄",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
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
    isRirHighlighted: Boolean,
    onClickWeight: () -> Unit,
    onClickReps: () -> Unit,
    onClickTime: () -> Unit,
    onClickRir: () -> Unit,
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
                    .clip(RoundedCornerShape(10.dp))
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
        // Zero green: neutral elevated surface + orange/white completion styling
        val rowBg by animateColorAsState(
            targetValue = if (set.isCompleted) SurfaceElevated else SurfaceCard,
            label = "exerciseSetRowBg"
        )
        val rowBorder = if (set.isCompleted) SubtleBorder else SubtleBorder

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = rowBg,
            border = BorderStroke(1.dp, rowBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "#${set.setNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (set.isCompleted) TextPrimary else TextSecondary,
                    fontWeight = FontWeight.Bold,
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
                            modifier = Modifier.weight(2f)
                        )
                    }
                    "DISTANCE_OR_TIME_LOAD" -> {
                        BeastNumericFieldBox(
                            valueText = formatNumericDisplay(set.weight),
                            suffix = set.unit.lowercase(),
                            isHighlighted = activeField == SetFieldTarget.WEIGHT,
                            onClick = onClickWeight,
                            modifier = Modifier.weight(1.1f)
                        )
                        BeastNumericFieldBox(
                            valueText = "${set.timeSeconds}",
                            suffix = "s",
                            isHighlighted = activeField == SetFieldTarget.TIME,
                            onClick = onClickTime,
                            modifier = Modifier.weight(0.9f)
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
                            modifier = Modifier.weight(1.1f)
                        )
                        BeastNumericFieldBox(
                            valueText = "${set.reps}",
                            suffix = "",
                            isHighlighted = activeField == SetFieldTarget.REPS,
                            onClick = onClickReps,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }

                // Per-set RIR touch trigger (opens BeastRirSelectorSheet)
                BeastNumericFieldBox(
                    valueText = "${set.rir}",
                    isHighlighted = isRirHighlighted,
                    onClick = onClickRir,
                    modifier = Modifier.width(48.dp)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (set.isCompleted) BeastOrange else ObsidianBlack,
                    border = BorderStroke(1.dp, if (set.isCompleted) BeastOrange else SubtleBorder),
                    modifier = Modifier
                        .size(40.dp)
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
}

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
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeastCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver al registro",
                    containerColor = ObsidianBlack,
                    onClick = onCloseHistory
                )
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tables, key = { it.sessionId }) { sessionTable ->
                    val dateStr = Instant.ofEpochMilli(sessionTable.finishedAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(dateFmt)
                        .replace(".", "")

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                text = "RIR",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.width(44.dp)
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
                                    text = "${r.rir}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(44.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = SubtleBorder, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FixedSlotRestTimerBar(
    restTimer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(SurfaceCard)
    ) {
        val progress = if (restTimer.totalSeconds > 0) {
            (restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            color = BeastOrange,
            trackColor = SubtleBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onAdjust(-15) },
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("-15s", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = { onAdjust(15) },
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("+15s", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                androidx.compose.material3.Button(
                    onClick = onSkip,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = BeastOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Saltar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
