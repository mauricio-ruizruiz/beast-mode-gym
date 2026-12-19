package com.beastmode.gym.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.ui.components.FullScreenCompletedSessionEditorDialog
import com.beastmode.gym.ui.components.FullScreenRoutinePickerDialog
import com.beastmode.gym.ui.screens.finish.VisualFinishHeroCard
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
import kotlinx.coroutines.launch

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

    // Full-screen Routine Picker ("Cambiar rutina")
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

    // Full-screen Completed Session Editor + Delete Workout
    editingSession?.let { sessionData ->
        FullScreenCompletedSessionEditorDialog(
            sessionData = sessionData,
            onSaveSets = { viewModel.saveEditedSessionSets(it) },
            onDeleteSession = { viewModel.deleteEditedSession() },
            onDismiss = { viewModel.closeSessionEditor() }
        )
    }

    // Gym switcher dialog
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
            .padding(top = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArenaTopHeader(
            settings = state.userSettings,
            onOpenGymSwitch = { showGymPicker = true },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // 7-Card Weekly HorizontalPager (5 PPLUL + 2 Rest days)
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val slot = state.weeklySlots[pageIndex]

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
                        onSelectRestType = { type -> viewModel.selectRestType(slot.dayIndex, type) },
                        onOverrideWithRoutine = { routinePickerSlotIndex = slot.dayIndex },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                slot.displayedRoutine != null -> {
                    ArenaPendingSessionCard(
                        slot = slot,
                        routine = slot.displayedRoutine,
                        onStart = { onStartWorkout(slot.displayedRoutine.id) },
                        onChangeRoutine = { routinePickerSlotIndex = slot.dayIndex },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Centered Dots/Chips Indicator snug right below the card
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
private fun ArenaTopHeader(
    settings: UserSettings?,
    onOpenGymSwitch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = BeastOrange,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "BEAST MODE",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                settings?.let {
                    Text(
                        text = "${it.name} · ${it.activeGymName}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Top-right Gym Switcher Icon Button
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier.clickable { onOpenGymSwitch() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Cambiar gimnasio",
                    tint = BeastOrange,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Gym",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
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
            val width by animateDpAsState(
                targetValue = if (selected) 36.dp else 24.dp,
                label = "dotWidth"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected -> BeastOrange
                    slot.completionDetail != null -> SuccessGreen.copy(alpha = 0.25f)
                    slot.isRestDay -> SurfaceElevated
                    else -> SurfaceCard
                },
                label = "dotBg"
            )
            val borderColor = when {
                selected -> BeastOrange
                slot.completionDetail != null -> SuccessGreen
                slot.isToday -> BeastAmber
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
                            slot.completionDetail != null -> SuccessGreen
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
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.5.dp, if (slot.isToday) BeastOrange else SubtleBorder),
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.18f),
                            0.35f to Color.Transparent,
                            0.55f to Color(0xCC121214),
                            1.0f to ObsidianBlack
                        )
                    )
            )

            // Top Row: Day/Date badges on left + Compact "Cambiar rutina" icon button on top-right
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
                        shape = RoundedCornerShape(8.dp),
                        color = if (slot.isToday) BeastOrange else ObsidianBlack.copy(alpha = 0.82f),
                        border = if (!slot.isToday) BorderStroke(1.dp, SubtleBorder) else null
                    ) {
                        Text(
                            text = if (slot.isToday) "HOY · ${routine.blockType}" else routine.blockType,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (slot.isToday) ObsidianBlack else BeastAmber,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = slot.calendarDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                // Compact top-right "Cambiar rutina" button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBlack.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.clickable { onChangeRoutine() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Cambiar rutina",
                            tint = BeastAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Rutina",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom integrated title, compact text exercise list (NO thumbnails!), and INICIAR button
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
                        color = BeastAmber
                    )
                }

                // Compact text list of exercises + sets×reps over gradient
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
                                    color = TextPrimary.copy(alpha = 0.92f),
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
                                color = BeastAmber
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
    onSelectRestType: (RestDayType) -> Unit,
    onOverrideWithRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rest = slot.restType

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.5.dp, if (slot.isToday) BeastAmber else SubtleBorder),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BeastDrawableImage(
                drawableName = rest.coverDrawable,
                contentDescription = rest.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                fallbackLabel = rest.title
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.2f),
                            0.40f to Color.Transparent,
                            0.65f to Color(0xCC121214),
                            1.0f to ObsidianBlack
                        )
                    )
            )

            // Top row: Rest badge + discrete calendar date + optional routine override icon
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
                        shape = RoundedCornerShape(8.dp),
                        color = if (slot.isToday) BeastAmber else ObsidianBlack.copy(alpha = 0.82f),
                        border = if (!slot.isToday) BorderStroke(1.dp, SubtleBorder) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = null,
                                tint = if (slot.isToday) ObsidianBlack else BeastAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (slot.isToday) "HOY · DESCANSO" else "DESCANSO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (slot.isToday) ObsidianBlack else BeastAmber,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = slot.calendarDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOverrideWithRoutine,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.82f))
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Asignar rutina a este día",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bottom rest type selector
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = rest.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = rest.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "MODALIDAD DE RECUPERACIÓN",
                        style = MaterialTheme.typography.labelSmall,
                        color = BeastAmber
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RestDayType.entries.forEach { option ->
                            val selected = option == rest
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectRestType(option) },
                                label = {
                                    Text(
                                        text = option.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeastOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = SurfaceCard.copy(alpha = 0.9f),
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SubtleBorder,
                                    selectedBorderColor = BeastOrange
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                        shape = RoundedCornerShape(12.dp),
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
