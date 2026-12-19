package com.beastmode.gym.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.components.FullScreenCompletedSessionEditorDialog
import com.beastmode.gym.ui.components.FullScreenRoutinePickerDialog
import com.beastmode.gym.ui.screens.finish.VisualFinishHeroCard
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SilverAccent
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import com.beastmode.gym.ui.util.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartWorkout: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editingSession by viewModel.editingSession.collectAsStateWithLifecycle()

    var routinePickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showGymPicker by remember { mutableStateOf(false) }

    if (state.isLoading || state.weeklySlots.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BeastOrange)
        }
        return
    }

    routinePickerSlotIndex?.let { slotIdx ->
        val slot = state.weeklySlots.getOrNull(slotIdx)
        FullScreenRoutinePickerDialog(
            title = "CAMBIAR RUTINA · ${slot?.calendarDateLabel.orEmpty().uppercase()}",
            routines = state.allRoutines,
            currentRoutineId = slot?.displayedRoutine?.id,
            onSelectRoutine = { chosen ->
                viewModel.overrideSlotRoutine(slotIdx, chosen.id)
                routinePickerSlotIndex = null
            },
            onDismiss = { routinePickerSlotIndex = null }
        )
    }

    editingSession?.let { sessionData ->
        FullScreenCompletedSessionEditorDialog(
            sessionData = sessionData,
            onSaveSets = { viewModel.saveEditedSessionSets(it) },
            onDeleteSession = { viewModel.deleteEditedSession() },
            onDismiss = { viewModel.closeSessionEditor() }
        )
    }

    if (showGymPicker) {
        GymSelectorDialog(
            gyms = state.gyms,
            activeGymId = state.userSettings?.activeGymId,
            onSelectGym = { gymId ->
                viewModel.selectActiveGym(gymId)
                showGymPicker = false
            },
            onDismiss = { showGymPicker = false }
        )
    }

    val pagerState = rememberPagerState(
        initialPage = state.todaySlotIndex.coerceIn(0, state.weeklySlots.lastIndex),
        pageCount = { state.weeklySlots.size }
    )
    val coroutineScope = rememberCoroutineScope()
    var didSyncInitialPage by rememberSaveable { mutableStateOf(false) }
    val launchCardScale = remember { Animatable(1f) }
    val launchCardAlpha = remember { Animatable(1f) }
    var isLaunchingWorkout by remember { mutableStateOf(false) }

    LaunchedEffect(state.todaySlotIndex, state.weeklySlots.size) {
        if (!didSyncInitialPage && state.weeklySlots.isNotEmpty()) {
            didSyncInitialPage = true
            pagerState.scrollToPage(state.todaySlotIndex.coerceIn(0, state.weeklySlots.lastIndex))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Unified 64.dp Top Bar: Rounded Bolt icon, subtle Sem A/B pill, and CircleShape icon-only Gym button
        val subtitle = state.userSettings?.let { "${it.name} · ${it.activeGymName}" }
        BeastTopBar(
            title = "BEAST MODE",
            subtitle = subtitle,
            leadingIcon = Icons.Rounded.Bolt,
            actions = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .clickable { viewModel.toggleWeekCycle() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 11.dp)
                    ) {
                        Text(
                            text = "Sem ${state.activeWeekCycle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                BeastCircleIconButton(
                    icon = Icons.Rounded.LocationOn,
                    contentDescription = "Cambiar gimnasio",
                    containerColor = SurfaceCard,
                    tint = TextPrimary,
                    onClick = { showGymPicker = true }
                )
            }
        )

        // 7-Card Weekly HorizontalPager with lateral peek (24.dp) and pronounced 0.88f -> 1.0f scale physics
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val slot = state.weeklySlots[pageIndex]
            val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                .absoluteValue
                .coerceIn(0f, 1f)
            val targetScale = lerp(0.88f, 1f, 1f - pageOffset)
            val animatedScale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "arenaCardScale"
            )
            val cardAlpha = lerp(0.68f, 1f, 1f - pageOffset)
            val isCurrentPage = pageIndex == pagerState.currentPage

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val extraScale = if (isCurrentPage) launchCardScale.value else 1f
                        val extraAlpha = if (isCurrentPage) launchCardAlpha.value else 1f
                        scaleX = animatedScale * extraScale
                        scaleY = animatedScale * extraScale
                        alpha = cardAlpha * extraAlpha
                    }
            ) {
                when {
                    slot.completionDetail != null -> {
                        VisualFinishHeroCard(
                            detail = slot.completionDetail,
                            topTag = if (slot.isToday) "HOY · COMPLETADO" else "COMPLETADO",
                            calendarDateLabel = slot.calendarDateLabel,
                            onEditSessionClick = {
                                viewModel.openSessionEditor(slot.completionDetail.sessionId)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    slot.isRestDay -> {
                        ArenaRestDayCard(
                            slot = slot,
                            hapticEnabled = state.userSettings?.hapticFeedback ?: true,
                            onConfirmRestType = { type ->
                                viewModel.confirmRestDayModality(slot.dayIndex, type)
                            },
                            onOverrideWithRoutine = { routinePickerSlotIndex = slot.dayIndex },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    slot.displayedRoutine != null -> {
                        ArenaPendingSessionCard(
                            slot = slot,
                            routine = slot.displayedRoutine,
                            onStart = {
                                if (!isLaunchingWorkout) {
                                    isLaunchingWorkout = true
                                    val targetId = slot.displayedRoutine.id
                                    coroutineScope.launch {
                                        launch {
                                            launchCardScale.animateTo(1.045f, tween(175))
                                        }
                                        launchCardAlpha.animateTo(0f, tween(175))
                                        onStartWorkout(targetId)
                                        launchCardScale.snapTo(1f)
                                        launchCardAlpha.snapTo(1f)
                                        isLaunchingWorkout = false
                                    }
                                }
                            },
                            onChangeRoutine = { routinePickerSlotIndex = slot.dayIndex },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Centered Dots/Chips Indicator without any green
        WeeklyCenteredPagerIndicator(
            slots = state.weeklySlots,
            currentPage = pagerState.currentPage,
            onSelectPage = { page ->
                coroutineScope.launch { pagerState.animateScrollToPage(page) }
            }
        )
    }
}

@Composable
private fun WeeklyCenteredPagerIndicator(
    slots: List<WeeklyArenaSlot>,
    currentPage: Int,
    onSelectPage: (Int) -> Unit
) {
    val dayShortLabels = listOf("L", "M", "X", "J", "V", "S", "D")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slots.forEachIndexed { idx, slot ->
            val selected = idx == currentPage
            val isCompleted = slot.completionDetail != null

            val width by animateDpAsState(
                targetValue = if (selected) 36.dp else 24.dp,
                label = "dotWidth"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected -> BeastOrange
                    isCompleted -> SurfaceElevated
                    else -> SurfaceCard
                },
                label = "dotBg"
            )
            val borderColor = when {
                selected -> BeastOrange
                isCompleted -> SilverAccent.copy(alpha = 0.5f)
                slot.isToday -> TextPrimary.copy(alpha = 0.5f)
                else -> SubtleBorder
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .width(width)
                    .height(22.dp)
                    .clickable { onSelectPage(idx) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = dayShortLabels.getOrElse(idx) { "${idx + 1}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            selected -> ObsidianBlack
                            isCompleted -> TextPrimary
                            slot.isRestDay -> TextSecondary
                            else -> TextPrimary
                        },
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaPendingSessionCard(
    slot: WeeklyArenaSlot,
    routine: RoutineCardModel,
    onStart: () -> Unit,
    onChangeRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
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

            // Lighter 0.65f scrim so artwork shines clearly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.12f),
                            0.40f to Color.Transparent,
                            0.62f to ObsidianBlack.copy(alpha = 0.65f),
                            1.0f to ObsidianBlack.copy(alpha = 0.96f)
                        )
                    )
            )

            // Top Row: Informational pill badges + Unified 40.dp CircleShape Swap button
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (slot.isToday) BeastOrange else ObsidianBlack.copy(alpha = 0.78f),
                        border = if (!slot.isToday) BorderStroke(1.dp, SubtleBorder) else null
                    ) {
                        Text(
                            text = if (slot.isToday) "HOY · ${routine.blockType}" else routine.blockType,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (slot.isToday) ObsidianBlack else TextPrimary,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianBlack.copy(alpha = 0.76f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = slot.calendarDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                // Unified 40.dp CircleShape Swap Routine icon button
                BeastCircleIconButton(
                    icon = Icons.Default.SwapHoriz,
                    contentDescription = "Cambiar rutina",
                    tint = TextPrimary,
                    onClick = onChangeRoutine
                )
            }

            // Bottom integrated title, compact text list, and RoundedCornerShape(10.dp) INICIAR button
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${routine.exerciseCount} ejercicios · ${routine.totalSets} series totales",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                if (routine.exercisesPreview.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        routine.exercisesPreview.take(6).forEach { ex ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${ex.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary.copy(alpha = 0.94f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "${ex.sets} × ${ex.repRange}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (routine.exercisesPreview.size > 6) {
                            Text(
                                text = "+${routine.exercisesPreview.size - 6} ejercicios más",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Button(
                    onClick = onStart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BeastOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "INICIAR",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaRestDayCard(
    slot: WeeklyArenaSlot,
    hapticEnabled: Boolean,
    onConfirmRestType: (RestDayType) -> Unit,
    onOverrideWithRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingType by remember(slot.dayIndex, slot.savedRestType) {
        mutableStateOf(slot.savedRestType)
    }
    val hasUnsavedChange = pendingType != slot.savedRestType

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            // ContentScale.Fit over ObsidianBlack background so rest covers are never cropped harshly
            BeastDrawableImage(
                drawableName = pendingType.coverDrawable,
                contentDescription = pendingType.title,
                contentScale = ContentScale.Fit,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp),
                fallbackLabel = pendingType.title
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.45f),
                            0.22f to Color.Transparent,
                            0.55f to ObsidianBlack.copy(alpha = 0.65f),
                            1.0f to ObsidianBlack
                        )
                    )
            )

            // Top row: pill badges + Unified 40.dp CircleShape Swap button
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (slot.isToday) BeastOrange else ObsidianBlack.copy(alpha = 0.8f),
                        border = if (!slot.isToday) BorderStroke(1.dp, SubtleBorder) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = null,
                                tint = if (slot.isToday) ObsidianBlack else TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (slot.isToday) "HOY · DESCANSO" else "DESCANSO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (slot.isToday) ObsidianBlack else TextPrimary,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = slot.calendarDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                BeastCircleIconButton(
                    icon = Icons.Default.SwapHoriz,
                    contentDescription = "Asignar rutina a este día",
                    tint = TextPrimary,
                    onClick = onOverrideWithRoutine
                )
            }

            // Bottom 2x2 Rest Modality Grid + Confirmar y guardar button
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = pendingType.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = pendingType.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Text(
                    text = "MODALIDAD DE RECUPERACIÓN",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                // Clean 2x2 grid with full legible labels ("Descanso", "Cardio", "Yoga", "Movilidad")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RestDayType.entries.chunked(2).forEach { rowTypes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTypes.forEach { option ->
                                val selected = option == pendingType
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) BeastOrange else SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) BeastOrange else SubtleBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clickable {
                                            if (hapticEnabled) HapticHelper.vibrateTick(context)
                                            pendingType = option
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) ObsidianBlack else TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = hasUnsavedChange,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Button(
                        onClick = {
                            if (hapticEnabled) HapticHelper.vibrateTick(context)
                            onConfirmRestType(pendingType)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Confirmar y guardar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GymSelectorDialog(
    gyms: List<GymModel>,
    activeGymId: String?,
    onSelectGym: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = TextPrimary,
        title = {
            Text(
                text = "CAMBIAR GIMNASIO ACTIVO",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                gyms.forEach { gym ->
                    val selected = gym.id == activeGymId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectGym(gym.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gym.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${gym.availableEquipment.size} implementos disponibles",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Activo",
                                    tint = BeastOrange
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = BeastOrange)
            }
        }
    )
}
