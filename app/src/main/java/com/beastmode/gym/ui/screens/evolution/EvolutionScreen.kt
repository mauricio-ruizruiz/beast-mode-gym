package com.beastmode.gym.ui.screens.evolution

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseProgressionModel
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.VolumePoint
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.screens.finish.formatDurationCompact
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SuccessGreen
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EvolutionScreen(
    viewModel: EvolutionViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics = state.analytics
    val isLbs = analytics.preferredUnit.equals("LBS", ignoreCase = true)
    val unitFactor = if (isLbs) 2.20462262 else 1.0

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Header + 2-Tab Segmented Indicator (Gráficas | Historial)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "EVOLUCIÓN",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Black
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Gráficas", "Historial (${analytics.history.size})").forEachIndexed { idx, label ->
                        val selected = pagerState.currentPage == idx
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) BeastOrange else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ObsidianBlack else TextSecondary,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2 Swipeable Sub-screens: Page 0 = Gráficas, Page 1 = Historial
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            if (page == 0) {
                ChartsSubScreen(
                    state = state,
                    unitFactor = unitFactor,
                    onToggleWeeklyVolume = { viewModel.setVolumeGrouping(it) },
                    onSelectMuscle = { viewModel.selectMuscleFilter(it) },
                    onSelectExercise = { viewModel.selectExercise(it) }
                )
            } else {
                HistorySubScreen(
                    history = analytics.history,
                    expandedIds = state.expandedSessionIds,
                    setsBySessionId = state.sessionSetsBySessionId,
                    unitFactor = unitFactor,
                    onToggleSession = { viewModel.toggleSessionExpanded(it) }
                )
            }
        }
    }
}

@Composable
private fun ChartsSubScreen(
    state: EvolutionUiState,
    unitFactor: Double,
    onToggleWeeklyVolume: (Boolean) -> Unit,
    onSelectMuscle: (String?) -> Unit,
    onSelectExercise: (String) -> Unit
) {
    val analytics = state.analytics

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMiniCard(
                    label = "SESIONES 30D",
                    value = "${analytics.totalSessions30d}",
                    accent = BeastOrange,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "RACHA",
                    value = "${analytics.activeStreakWeeks} sem",
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "NUEVOS PR",
                    value = "${analytics.totalPrs30d}",
                    accent = BeastAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Chart 1: Any-Exercise Progression Selector & Line Chart
        if (analytics.exerciseProgressions.isNotEmpty()) {
            item {
                AnyExerciseProgressionCard(
                    allExercises = analytics.exerciseProgressions,
                    selectedMuscle = state.selectedMuscleFilter,
                    selectedExerciseId = state.selectedExerciseId,
                    unit = analytics.preferredUnit,
                    unitFactor = unitFactor,
                    onSelectMuscle = onSelectMuscle,
                    onSelectExercise = onSelectExercise
                )
            }
        }

        // Chart 2: Volume per Session / Week
        item {
            VolumeProgressChartCard(
                points = if (state.showWeeklyVolume) analytics.weeklyVolumePoints else analytics.sessionVolumePoints,
                showWeekly = state.showWeeklyVolume,
                unit = analytics.preferredUnit,
                unitFactor = unitFactor,
                onToggleWeekly = onToggleWeeklyVolume
            )
        }

        // Chart 3: Weekly Frequency
        item {
            WeeklyFrequencyCard(counts = analytics.weeklyFrequencyCounts)
        }
    }
}

@Composable
private fun AnyExerciseProgressionCard(
    allExercises: List<ExerciseProgressionModel>,
    selectedMuscle: String?,
    selectedExerciseId: String?,
    unit: String,
    unitFactor: Double,
    onSelectMuscle: (String?) -> Unit,
    onSelectExercise: (String) -> Unit
) {
    val muscleFilters = listOf(
        null to "Todos",
        "Pecho" to "Pecho",
        "Espalda" to "Espalda",
        "Pierna" to "Pierna",
        "Hombros" to "Hombros",
        "Brazos" to "Brazos",
        "Core" to "Core"
    )

    val filteredExercises = remember(allExercises, selectedMuscle) {
        if (selectedMuscle == null) {
            allExercises
        } else {
            allExercises.filter { ex ->
                when (selectedMuscle) {
                    "Pierna" -> ex.primaryMuscles.any { it in setOf("Cuádriceps", "Isquiosurales", "Glúteos", "Gemelos") }
                    "Hombros" -> ex.primaryMuscles.any { it.contains("Hombro", true) || it.contains("Deltoide", true) }
                    "Brazos" -> ex.primaryMuscles.any { it in setOf("Bíceps", "Tríceps") }
                    else -> ex.primaryMuscles.any { it.equals(selectedMuscle, ignoreCase = true) }
                }
            }
        }.ifEmpty { allExercises }
    }

    val activeExercise = filteredExercises.firstOrNull { it.exerciseId == selectedExerciseId }
        ?: filteredExercises.first()

    var dropdownExpanded by remember { mutableStateOf(false) }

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
            Text(
                text = "PROGRESIÓN POR EJERCICIO",
                style = MaterialTheme.typography.labelLarge,
                color = BeastAmber
            )

            // Muscle filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(muscleFilters) { (key, label) ->
                    val selected = selectedMuscle == key
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMuscle(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeastOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = SurfaceElevated,
                            labelColor = TextPrimary
                        )
                    )
                }
            }

            // Clean Dropdown Selector to pick ANY matching exercise
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dropdownExpanded = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeExercise.exerciseName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeExercise.primaryMuscles.joinToString(" · ")} · ${activeExercise.points.size} sesiones",
                                style = MaterialTheme.typography.labelSmall,
                                color = BeastAmber
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Elegir ejercicio",
                            tint = BeastOrange
                        )
                    }
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    containerColor = SurfaceElevated,
                    modifier = Modifier.height(340.dp)
                ) {
                    filteredExercises.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = option.exerciseName,
                                        color = if (option.exerciseId == activeExercise.exerciseId) BeastOrange else TextPrimary,
                                        fontWeight = if (option.exerciseId == activeExercise.exerciseId) FontWeight.Black else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    Text(
                                        text = "${option.points.size} ses.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (option.points.isNotEmpty()) BeastAmber else TextSecondary
                                    )
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectExercise(option.exerciseId)
                            }
                        )
                    }
                }
            }

            val pts = activeExercise.points
            val isTimeMetric = activeExercise.trackingType == "TIME_SECONDS"
            val metricSuffix = if (isTimeMetric) "seg" else unit
            val factor = if (isTimeMetric) 1.0 else unitFactor

            if (pts.isEmpty()) {
                Text(
                    text = "Sin sesiones registradas aún para ${activeExercise.exerciseName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val minVal = (pts.minOf { it.weightKg * factor } - 2.5).coerceAtLeast(0.0)
                val maxVal = (pts.maxOf { it.weightKg * factor } + 2.5).coerceAtLeast(minVal + 5.0)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PR: ${formatNumericDisplay(activeExercise.currentMaxKg * factor)} $metricSuffix",
                        style = MaterialTheme.typography.labelMedium,
                        color = BeastAmber,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Último: ${formatNumericDisplay(pts.last().weightKg * factor)} $metricSuffix",
                        style = MaterialTheme.typography.labelMedium,
                        color = BeastOrange,
                        fontWeight = FontWeight.Black
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(vertical = 6.dp)
                ) {
                    for (grid in 0..2) {
                        val y = size.height * (grid / 2f)
                        drawLine(
                            color = SubtleBorder,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val stepX = if (pts.size > 1) size.width / (pts.size - 1) else size.width / 2f
                    val coords = pts.mapIndexed { idx, p ->
                        val v = p.weightKg * factor
                        val norm = ((v - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f)
                        val x = if (pts.size > 1) idx * stepX else size.width / 2f
                        val y = size.height * (1f - norm)
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(coords.first().x, size.height)
                            coords.forEach { lineTo(it.x, it.y) }
                            lineTo(coords.last().x, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(BeastOrange.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = BeastOrange,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        drawCircle(color = ObsidianBlack, radius = 6.dp.toPx(), center = pt)
                        drawCircle(color = BeastAmber, radius = 4.dp.toPx(), center = pt)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${pts.first().label} (${formatNumericDisplay(pts.first().weightKg * factor)} $metricSuffix)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${pts.last().label} (${formatNumericDisplay(pts.last().weightKg * factor)} $metricSuffix)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BeastAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySubScreen(
    history: List<FinishedWorkoutDetail>,
    expandedIds: Set<Long>,
    setsBySessionId: Map<Long, List<LoggedSetDetail>>,
    unitFactor: Double,
    onToggleSession: (Long) -> Unit
) {
    if (history.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Aún no hay sesiones registradas.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(history, key = { it.sessionId }) { session ->
            val isExpanded = session.sessionId in expandedIds
            val sets = setsBySessionId[session.sessionId].orEmpty()
            ExpandableHistorySessionCard(
                session = session,
                isExpanded = isExpanded,
                sets = sets,
                unitFactor = unitFactor,
                onToggle = { onToggleSession(session.sessionId) }
            )
        }
    }
}

@Composable
private fun ExpandableHistorySessionCard(
    session: FinishedWorkoutDetail,
    isExpanded: Boolean,
    sets: List<LoggedSetDetail>,
    unitFactor: Double,
    onToggle: () -> Unit
) {
    val dateFmt = remember {
        DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es"))
    }
    val dateLabel = Instant.ofEpochMilli(session.finishedAtMillis)
        .atZone(ZoneId.systemDefault())
        .format(dateFmt)
        .replace(".", "")
    val volFormatted = String.format(
        Locale.US,
        "%,.0f %s",
        session.totalVolumeKg * unitFactor,
        session.preferredUnit
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (isExpanded) BeastOrange else SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dateLabel.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = BeastAmber
                        )
                        if (session.prCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = BeastOrange,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "${session.prCount} PR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BeastOrange,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Text(
                        text = session.routineName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "$volFormatted · ${formatDurationCompact(session.durationSeconds)} · ${session.completedSetsCount} series",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Contraer" else "Ver detalle",
                    tint = BeastOrange
                )
            }

            if (isExpanded) {
                HorizontalDivider(color = SubtleBorder)
                val grouped = sets.groupBy { it.exerciseName }
                if (grouped.isEmpty()) {
                    Text(
                        text = "Cargando tabla de series...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        grouped.forEach { (exerciseName, exSets) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianBlack,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BeastAmber,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "SERIE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.width(48.dp)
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

                                    exSets.forEach { s ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "#${s.setNumber}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (s.isCompleted) SuccessGreen else TextSecondary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.width(48.dp)
                                            )
                                            val loadStr = when {
                                                s.trackingType == "TIME_SECONDS" -> "—"
                                                s.trackingType == "BODYWEIGHT_OPTIONAL_LOAD" && s.weight == 0.0 -> "BW"
                                                else -> "${formatNumericDisplay(s.weight)} ${s.unit}"
                                            }
                                            Text(
                                                text = loadStr,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val repStr = if (s.trackingType == "TIME_SECONDS" || s.trackingType == "DISTANCE_OR_TIME_LOAD") {
                                                "${s.timeSeconds}s"
                                            } else {
                                                "${s.reps} reps"
                                            }
                                            Text(
                                                text = repStr,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = s.modifier,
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
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun VolumeProgressChartCard(
    points: List<VolumePoint>,
    showWeekly: Boolean,
    unit: String,
    unitFactor: Double,
    onToggleWeekly: (Boolean) -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VOLUMEN LEVANTADO ($unit)",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    val totalShown = points.sumOf { it.volumeKg * unitFactor }
                    Text(
                        text = String.format(Locale.US, "Total periodo: %,.0f %s", totalShown, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showWeekly,
                        onClick = { onToggleWeekly(false) },
                        label = { Text("Sesión") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeastOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = SurfaceElevated,
                            labelColor = TextPrimary
                        )
                    )
                    FilterChip(
                        selected = showWeekly,
                        onClick = { onToggleWeekly(true) },
                        label = { Text("Semana") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeastOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = SurfaceElevated,
                            labelColor = TextPrimary
                        )
                    )
                }
            }

            if (points.isEmpty() || points.all { it.volumeKg <= 0.0 }) {
                Text(
                    text = "Sin datos de volumen suficientes todavía.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else {
                val maxVol = (points.maxOfOrNull { it.volumeKg } ?: 1.0).coerceAtLeast(1.0)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .padding(top = 6.dp)
                ) {
                    val count = points.size
                    val spacing = 8.dp.toPx()
                    val barWidth = ((size.width - spacing * (count - 1)) / count).coerceAtLeast(6.dp.toPx())

                    for (grid in 1..3) {
                        val y = size.height * (1f - grid / 3f)
                        drawLine(
                            color = SubtleBorder,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    points.forEachIndexed { idx, pt ->
                        val ratio = (pt.volumeKg / maxVol).toFloat().coerceIn(0.04f, 1f)
                        val barH = size.height * ratio
                        val x = idx * (barWidth + spacing)
                        val y = size.height - barH

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(BeastAmber, BeastOrange),
                                startY = y,
                                endY = size.height
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (points.size > 2) {
                        Text(
                            text = points[points.size / 2].label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = points.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeastAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyFrequencyCard(counts: List<Pair<String, Int>>) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FRECUENCIA SEMANAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeastAmber
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = BeastOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Meta 5 días / sem",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                counts.forEach { (weekLabel, count) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (count >= 4) BeastOrange.copy(alpha = 0.2f) else SurfaceElevated,
                            border = BorderStroke(1.dp, if (count >= 4) BeastOrange else SubtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (count >= 4) BeastOrange else TextPrimary,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                        Text(
                            text = weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
