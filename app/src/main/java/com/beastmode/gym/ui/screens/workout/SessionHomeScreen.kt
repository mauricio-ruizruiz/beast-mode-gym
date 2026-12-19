package com.beastmode.gym.ui.screens.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseCompletionState
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SilverAccent
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import com.beastmode.gym.ui.util.BeastSoundManager
import com.beastmode.gym.ui.util.HapticHelper
import com.beastmode.gym.ui.util.KeepScreenOnEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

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
    var hasPlayedEntrance by rememberSaveable { mutableStateOf(false) }

    val topBarSlideY = remember { Animatable(if (hasPlayedEntrance) 0f else -42f) }
    val topBarAlpha = remember { Animatable(if (hasPlayedEntrance) 1f else 0f) }

    LaunchedEffect(Unit) {
        BeastSoundManager.warmUp(context)
        viewModel.registerUserInteraction()
        if (!hasPlayedEntrance) {
            launch { topBarSlideY.animateTo(0f, tween(240)) }
            topBarAlpha.animateTo(1f, tween(240))
            delay(280)
            hasPlayedEntrance = true
        }
    }

    LaunchedEffect(showDiscardDialog) {
        viewModel.setStandbyPaused(showDiscardDialog)
    }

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
                WorkoutEvent.ExerciseCompletedCelebrateAndReturn -> Unit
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

    WorkoutStandbyContainer(
        isStandbyActive = state.isStandbyActive,
        stripDrawable = state.routineCoverDrawable,
        contextTitle = state.routineName.substringBefore(" (").ifBlank { "Sesión en curso" },
        elapsedSeconds = state.elapsedSeconds,
        restTimer = state.restTimer,
        onUserTouch = { viewModel.registerUserInteraction() },
        onUnlockStandby = { viewModel.registerUserInteraction() }
    ) {
        Scaffold(
            containerColor = ObsidianBlack,
            topBar = {
                Box(
                    modifier = Modifier.graphicsLayer {
                        translationY = topBarSlideY.value * density
                        alpha = topBarAlpha.value
                    }
                ) {
                    SessionCompactTopBar(
                        routineName = state.routineName,
                        elapsedSeconds = state.elapsedSeconds,
                        completedSets = state.completedSetsCount,
                        totalSets = state.totalSetsCount,
                        isSaving = state.isSaving,
                        onBackClick = { showDiscardDialog = true },
                        onFinishClick = { viewModel.finishWorkout() }
                    )
                }
            },
            bottomBar = {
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
                        val itemOffset = remember(ex.planKey) { Animatable(if (hasPlayedEntrance) 0f else 28f) }
                        val itemAlpha = remember(ex.planKey) { Animatable(if (hasPlayedEntrance) 1f else 0f) }

                        LaunchedEffect(ex.planKey) {
                            if (!hasPlayedEntrance) {
                                delay((index * 45L).coerceAtMost(270L))
                                launch { itemOffset.animateTo(0f, tween(230)) }
                                itemAlpha.animateTo(1f, tween(230))
                            } else {
                                itemOffset.snapTo(0f)
                                itemAlpha.snapTo(1f)
                            }
                        }

                        SessionExerciseMapCard(
                            orderNumber = index + 1,
                            exercise = ex,
                            onClick = { onOpenExercise(ex.planKey) },
                            modifier = Modifier.graphicsLayer {
                                translationY = itemOffset.value * density
                                alpha = itemAlpha.value
                            }
                        )
                    }

                    item {
                        OutlinedButton(
                            onClick = { viewModel.finishWorkout() },
                            enabled = !state.isSaving,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SurfaceCard,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (state.isSaving) "GUARDANDO SESIÓN..." else "FINALIZAR ENTRENAMIENTO",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                    .height(64.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BeastCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Salir",
                    containerColor = ObsidianBlack,
                    onClick = onBackClick
                )

                Spacer(modifier = Modifier.width(10.dp))

                val shortTitle = remember(routineName) {
                    routineName.substringBefore(" (").trim().ifBlank { "Sesión activa" }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = shortTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatSecondsClock(elapsedSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "· $completedSets/$totalSets series",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                OutlinedButton(
                    onClick = onFinishClick,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, SubtleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBlack,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Finalizar",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = exercise.completionState
    val borderColor = when (state) {
        ExerciseCompletionState.COMPLETED -> SilverAccent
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
            // Lighter 0.65f scrim so exercise illustrations pop clearly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.08f),
                            0.45f to ObsidianBlack.copy(alpha = 0.60f),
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
                    shape = RoundedCornerShape(50),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = "#$orderNumber · ${exercise.primaryMuscles.firstOrNull().orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                    Text(
                        text = "${exercise.sets.size} × ${exercise.repRange} · ${exercise.activeModifier}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Abrir ejercicio",
                    tint = if (state == ExerciseCompletionState.IN_PROGRESS) BeastOrange else TextSecondary,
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
    // Zero green: Silver/White for COMPLETED, BeastOrange for IN_PROGRESS, neutral dark for PENDING
    val (bg, textColor, label) = when (state) {
        ExerciseCompletionState.COMPLETED -> Triple(TextPrimary, ObsidianBlack, "COMPLETADO · $completed/$total")
        ExerciseCompletionState.IN_PROGRESS -> Triple(BeastOrange, ObsidianBlack, "EN CURSO · $completed/$total")
        ExerciseCompletionState.PENDING -> Triple(ObsidianBlack.copy(alpha = 0.8f), TextSecondary, "PENDIENTE · 0/$total")
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (state == ExerciseCompletionState.PENDING) BorderStroke(1.dp, SubtleBorder) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("-15s", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = { onAdjust(15) },
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(10.dp),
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
                    shape = RoundedCornerShape(10.dp),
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
