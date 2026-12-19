package com.beastmode.gym.ui.screens.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseCompletionState
import com.beastmode.gym.domain.model.WorkoutExercisePlan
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

/**
 * Level 1 of Active Workout (v3): Clean header without routine cover or plate icon,
 * giving full screen priority to the exercise map cards, and hiding the rest bar when idle.
 */
@Composable
fun SessionHomeScreen(
    viewModel: WorkoutViewModel,
    onOpenExercise: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToFinish: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    val keepAwake = state.userSettings?.keepScreenOn == true &&
        (state.userSettings?.sleepBehavior != "DIM_AFTER_REST" || state.restTimer.isRunning)
    KeepScreenOnEffect(enabled = keepAwake)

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
                WorkoutEvent.ExerciseFinishedReturnToSession -> Unit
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
            title = { Text("¿Descartar sesión activa?") },
            text = { Text("Si sales sin finalizar, el progreso de esta sesión no se guardará.") },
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
                    Text("Seguir entrenando", color = TextPrimary)
                }
            }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            SessionCompactTopBar(
                routineName = state.routineName,
                elapsedSeconds = state.elapsedSeconds,
                completedSets = state.completedSetsCount,
                totalSets = state.totalSetsCount,
                isSaving = state.isSaving,
                onBackClick = { showDiscardDialog = true },
                onFinishClick = { viewModel.finishWorkout() }
            )
        },
        bottomBar = {
            // Only visible while a rest timer is actively counting down
            ActiveRestTimerBottomBar(
                restTimer = state.restTimer,
                onAdjust = { viewModel.adjustRestTimer(it) },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(state.exercises, key = { _, ex -> ex.planKey }) { index, ex ->
                    SessionExerciseMapCard(
                        orderNumber = index + 1,
                        exercise = ex,
                        showRir = state.userSettings?.showRir != false,
                        onClick = { onOpenExercise(ex.planKey) }
                    )
                }

                item {
                    Button(
                        onClick = { viewModel.finishWorkout() },
                        enabled = !state.isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (state.isSaving) "GUARDANDO SESIÓN..." else "FINALIZAR ENTRENAMIENTO",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCompactTopBar(
    routineName: String,
    elapsedSeconds: Int,
    completedSets: Int,
    totalSets: Int,
    isSaving: Boolean,
    onBackClick: () -> Unit,
    onFinishClick: () -> Unit
) {
    Surface(
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Salir",
                        tint = TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = routineName.ifBlank { "Sesión activa" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatSecondsClock(elapsedSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = BeastOrange,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "·  $completedSets/$totalSets series",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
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
                        text = "FINALIZAR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            val progress = if (totalSets > 0) completedSets.toFloat() / totalSets.toFloat() else 0f
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = BeastOrange,
                trackColor = SubtleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }
    }
}

@Composable
private fun SessionExerciseMapCard(
    orderNumber: Int,
    exercise: WorkoutExercisePlan,
    showRir: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = exercise.completionState
    val borderColor = when (state) {
        ExerciseCompletionState.COMPLETED -> SuccessGreen.copy(alpha = 0.7f)
        ExerciseCompletionState.IN_PROGRESS -> BeastOrange
        ExerciseCompletionState.PENDING -> SubtleBorder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
        ) {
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
                            0.0f to ObsidianBlack.copy(alpha = 0.18f),
                            0.44f to Color(0xCC121214),
                            1.0f to ObsidianBlack.copy(alpha = 0.96f)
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
                    color = ObsidianBlack.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = "#$orderNumber · ${exercise.primaryMuscles.firstOrNull().orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                StatusPill(state = state, completed = exercise.completedSetsCount, total = exercise.sets.size)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val rirPart = if (showRir) " · RIR ${exercise.targetRir}" else ""
                    Text(
                        text = "${exercise.sets.size} × ${exercise.repRange}$rirPart · ${exercise.activeModifier}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeastAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Abrir ejercicio",
                    tint = BeastOrange,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    state: ExerciseCompletionState,
    completed: Int,
    total: Int
) {
    val (bg, textColor, label) = when (state) {
        ExerciseCompletionState.COMPLETED -> Triple(SuccessGreen, ObsidianBlack, "COMPLETADO · $completed/$total")
        ExerciseCompletionState.IN_PROGRESS -> Triple(BeastOrange, ObsidianBlack, "EN CURSO · $completed/$total")
        ExerciseCompletionState.PENDING -> Triple(ObsidianBlack.copy(alpha = 0.8f), TextSecondary, "PENDIENTE · 0/$total")
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (state == ExerciseCompletionState.PENDING) BorderStroke(1.dp, SubtleBorder) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state == ExerciseCompletionState.COMPLETED) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = ObsidianBlack,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.Black
            )
        }
    }
}

/**
 * Clean borderless bottom rest timer bar rendered ONLY while restTimer.isRunning is true.
 */
@Composable
fun ActiveRestTimerBottomBar(
    restTimer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit
) {
    if (!restTimer.isRunning) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCard)
            .navigationBarsPadding()
    ) {
        if (restTimer.totalSeconds > 0) {
            val progress = restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = BeastOrange,
                trackColor = SubtleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        } else {
            HorizontalDivider(color = SubtleBorder)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
        }
    }
}

fun formatSecondsClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
