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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.beastmode.gym.ui.components.BeastHeaderActionButton
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.screens.finish.formatDurationCompact
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
        // Unified 64.dp Top Bar
        BeastTopBar(
            title = "EVOLUCIÓN",
            subtitle = "Rendimiento y sobrecarga progresiva"
        )

        // Minimalist SecondaryTabRow with bottom orange indicator line
        SecondaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = ObsidianBlack,
            contentColor = BeastOrange,
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(pagerState.currentPage),
                    height = 2.5.dp,
                    color = BeastOrange
                )
            },
            divider = {
                HorizontalDivider(color = SubtleBorder)
            }
        ) {
            listOf("Gráficas", "Historial (${analytics.history.size})").forEachIndexed { index, title ->
                val selected = pagerState.currentPage == index
                Tab(
                    selected = selected,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) BeastOrange else TextSecondary,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
            }
        }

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
                BorderlessHistorySubScreen(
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimalist KPI Strip (zero green)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MinimalKpiStat(label = "SESIONES 30D", value = "${analytics.totalSessions30d}", accent = BeastOrange)
                MinimalKpiStat(label = "RACHA ACTIVA", value = "${analytics.activeStreakWeeks} sem", accent = TextPrimary)
                MinimalKpiStat(label = "NUEVOS PR", value = "${analytics.totalPrs30d}", accent = BeastAmber)
            }
        }

        // 1. Volumen Levantado (FIRST, fixed single-line Sesión | Semana toggle & vertical fade gradient bars)
        item {
            VolumeProgressChartCard(
                points = if (state.showWeeklyVolume) analytics.weeklyVolumePoints else analytics.sessionVolumePoints,
                showWeekly = state.showWeeklyVolume,
                unit = analytics.preferredUnit,
                unitFactor = unitFactor,
                onToggleWeekly = onToggleWeeklyVolume
            )
        }

        // 2. Progresión por Ejercicio (SECOND, clean 4:3 thumbnail + PR/Last + Cambiar modal button)
        if (analytics.exerciseProgressions.isNotEmpty()) {
            item {
                CleanExerciseProgressionCard(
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

        // 3. Distribución de RIR 0..5 (THIRD — NEW)
        item {
            RirDistributionChartCard(distribution = analytics.rirDistribution)
        }

        // 4. Frecuencia Semanal (FOURTH — minimalist blocks without heavy boxes)
        item {
            MinimalWeeklyFrequencySection(counts = analytics.weeklyFrequencyCounts)
        }
    }
}

@Composable
private fun MinimalKpiStat(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "VOLUMEN LEVANTADO ($unit)",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    val totalShown = points.sumOf { it.volumeKg * unitFactor }
                    Text(
                        text = String.format(Locale.US, "Total: %,.0f %s", totalShown, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean single-line Sesión | Semana toggle (never wraps vertically!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactSegmentButton(
                        label = "Sesión",
                        selected = !showWeekly,
                        onClick = { onToggleWeekly(false) }
                    )
                    CompactSegmentButton(
                        label = "Semana",
                        selected = showWeekly,
                        onClick = { onToggleWeekly(true) }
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
                        .height(148.dp)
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
                        val ratio = (pt.volumeKg / maxVol).toFloat().coerceIn(0.06f, 1f)
                        val barH = size.height * ratio
                        val x = idx * (barWidth + spacing)
                        val y = size.height - barH

                        // Vertical gradient: #FF6B00 at top -> transparent at bottom
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    BeastOrange,
                                    BeastOrange.copy(alpha = 0.32f),
                                    Color.Transparent
                                ),
                                startY = y,
                                endY = size.height
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        // Crisp top highlight cap
                        drawLine(
                            color = BeastOrange,
                            start = Offset(x + 2.dp.toPx(), y),
                            end = Offset(x + barWidth - 2.dp.toPx(), y),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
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
private fun CompactSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BeastOrange else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
        modifier = Modifier
            .height(34.dp)
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ObsidianBlack else TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CleanExerciseProgressionCard(
    allExercises: List<ExerciseProgressionModel>,
    selectedMuscle: String?,
    selectedExerciseId: String?,
    unit: String,
    unitFactor: Double,
    onSelectMuscle: (String?) -> Unit,
    onSelectExercise: (String) -> Unit
) {
    var showPickerSheet by remember { mutableStateOf(false) }

    val activeExercise = allExercises.firstOrNull { it.exerciseId == selectedExerciseId }
        ?: allExercises.first()

    if (showPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val muscleFilters = listOf(
            null to "Todos",
            "Pecho" to "Pecho",
            "Espalda" to "Espalda",
            "Pierna" to "Pierna",
            "Hombros" to "Hombros",
            "Brazos" to "Brazos",
            "Core" to "Core"
        )
        val filtered = remember(allExercises, selectedMuscle) {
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

        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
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
                    text = "SELECCIONAR EJERCICIO",
                    style = MaterialTheme.typography.titleMedium,
                    color = BeastAmber,
                    fontWeight = FontWeight.Black
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(muscleFilters) { (key, label) ->
                        val selected = selectedMuscle == key
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMuscle(key) },
                            shape = RoundedCornerShape(10.dp),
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

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.height(420.dp)
                ) {
                    items(filtered, key = { it.exerciseId }) { option ->
                        val isCurrent = option.exerciseId == activeExercise.exerciseId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, if (isCurrent) BeastOrange else SubtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectExercise(option.exerciseId)
                                    showPickerSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BeastDrawableImage(
                                    drawableName = option.drawable,
                                    contentDescription = option.exerciseName,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) BeastOrange else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${option.primaryMuscles.joinToString(" · ")} · ${option.points.size} sesiones",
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

    val pts = activeExercise.points
    val isTimeMetric = activeExercise.trackingType == "TIME_SECONDS"
    val metricSuffix = if (isTimeMetric) "seg" else unit
    val factor = if (isTimeMetric) 1.0 else unitFactor

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PROGRESIÓN POR EJERCICIO",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeastAmber
                )
                BeastHeaderActionButton(
                    label = "Cambiar",
                    icon = Icons.Default.SwapHoriz,
                    onClick = { showPickerSheet = true }
                )
            }

            // Clean Exercise Header with 4:3 thumbnail + PR & Last weight
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BeastDrawableImage(
                    drawableName = activeExercise.drawable,
                    contentDescription = activeExercise.exerciseName,
                    modifier = Modifier
                        .width(84.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = activeExercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pts.isNotEmpty()) {
                        Text(
                            text = "PR: ${formatNumericDisplay(activeExercise.currentMaxKg * factor)} $metricSuffix  ·  Último: ${formatNumericDisplay(pts.last().weightKg * factor)} $metricSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = BeastOrange,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "Sin sesiones registradas aún",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (pts.isNotEmpty()) {
                val minVal = (pts.minOf { it.weightKg * factor } - 2.5).coerceAtLeast(0.0)
                val maxVal = (pts.maxOf { it.weightKg * factor } + 2.5).coerceAtLeast(minVal + 5.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .padding(vertical = 4.dp)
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
                                colors = listOf(BeastOrange.copy(alpha = 0.34f), Color.Transparent)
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
                        text = pts.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = pts.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeastAmber
                    )
                }
            }
        }
    }
}

/**
 * 3. RIR Distribution Bar Chart (RIR 0 to 5).
 */
@Composable
private fun RirDistributionChartCard(distribution: List<Pair<Int, Int>>) {
    val totalSets = distribution.sumOf { it.second }
    val maxCount = (distribution.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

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
                    text = "DISTRIBUCIÓN DE RIR (0–5)",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeastAmber
                )
                Text(
                    text = "$totalSets series medidas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                distribution.forEach { (rir, count) ->
                    val ratio = if (totalSets == 0) 0.04f else (count.toFloat() / maxCount.toFloat()).coerceIn(0.05f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (count > 0) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height((92.dp * ratio))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            BeastOrange,
                                            BeastOrange.copy(alpha = 0.25f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (rir == 0) "0·F" else "R$rir",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rir <= 1) BeastOrange else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4. Minimalist Weekly Frequency (compact clean blocks, no heavy nested boxes).
 */
@Composable
private fun MinimalWeeklyFrequencySection(counts: List<Pair<String, Int>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
            Text(
                text = "Meta 5 sesiones / sem",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            counts.forEach { (weekLabel, count) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (count >= 4) BeastOrange else TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    // Minimalist 5-dot bar
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(5) { dotIdx ->
                            Box(
                                modifier = Modifier
                                    .width(8.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (dotIdx < count) BeastOrange else SubtleBorder)
                            )
                        }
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

/**
 * Borderless Historial Tab: no boxes inside boxes, subtle HorizontalDividers,
 * and clean expanded table (Serie | Carga | Reps | RIR — without Modificador).
 */
@Composable
private fun BorderlessHistorySubScreen(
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        items(history, key = { it.sessionId }) { session ->
            val isExpanded = session.sessionId in expandedIds
            val sets = setsBySessionId[session.sessionId].orEmpty()
            BorderlessHistorySessionItem(
                session = session,
                isExpanded = isExpanded,
                sets = sets,
                unitFactor = unitFactor,
                onToggle = { onToggleSession(session.sessionId) }
            )
            HorizontalDivider(color = SubtleBorder)
        }
    }
}

@Composable
private fun BorderlessHistorySessionItem(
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                tint = if (isExpanded) BeastOrange else TextSecondary
            )
        }

        if (isExpanded) {
            val grouped = sets.groupBy { it.exerciseName }
            if (grouped.isEmpty()) {
                Text(
                    text = "Cargando series...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    grouped.forEach { (exerciseName, exSets) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.titleSmall,
                                color = BeastAmber,
                                fontWeight = FontWeight.Bold
                            )

                            // Clean borderless table headers: Serie | Carga | Reps | RIR (NO Modificador)
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "SERIE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.width(56.dp)
                                )
                                Text(
                                    text = "CARGA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "REPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "RIR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(44.dp)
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
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(56.dp)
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
                                        "${s.reps}"
                                    }
                                    Text(
                                        text = repStr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${s.rir}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BeastOrange,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(44.dp)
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
