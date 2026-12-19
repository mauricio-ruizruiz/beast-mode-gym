package com.beastmode.gym.ui.screens.evolution

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.ExerciseProgressionModel
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.VolumePoint
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.screens.finish.formatDurationCompact
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.BeastOrangeLight
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TableRowEven
import com.beastmode.gym.ui.theme.TableRowOdd
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Main Evolución screen (v5):
 * - No tabs; Gráficas is the primary view with a clean "Ver historial de sesiones >" navigation row at the bottom
 * - Enhanced KPI cards with small icons and crisp neutral hierarchy
 * - Volume chart using rounded line bars (StrokeCap.Round) and dual-tone orange/amber gradient (#FF6B00 -> #FF9E2C) + Y/X axis guides
 * - Exercise progression chart with clickable 4:3 exercise card BELOW the chart (no "Cambiar" button)
 * - No RIR distribution chart
 * - Weekly frequency with clear date labels and 5 legible visual indicators per week
 */
@Composable
fun EvolutionScreen(
    viewModel: EvolutionViewModel,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics = state.analytics
    val isLbs = analytics.preferredUnit.equals("LBS", ignoreCase = true)
    val unitFactor = if (isLbs) 2.20462262 else 1.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        BeastTopBar(
            title = "EVOLUCIÓN",
            subtitle = "Rendimiento y sobrecarga progresiva"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Enhanced KPI Row with small icons and clear hierarchy
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EnhancedKpiCard(
                        icon = Icons.Rounded.FitnessCenter,
                        value = "${analytics.totalSessions30d}",
                        label = "Sesiones 30d",
                        accentIcon = false,
                        modifier = Modifier.weight(1f)
                    )
                    EnhancedKpiCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = "${analytics.activeStreakWeeks} sem",
                        label = "Racha activa",
                        accentIcon = true,
                        modifier = Modifier.weight(1f)
                    )
                    EnhancedKpiCard(
                        icon = Icons.Rounded.EmojiEvents,
                        value = "${analytics.totalPrs30d}",
                        label = "Nuevos PR",
                        accentIcon = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1. Volumen Levantado (StrokeCap.Round line bars + #FF6B00 -> #FF9E2C gradient + axis labels)
            item {
                VolumeProgressChartCard(
                    points = if (state.showWeeklyVolume) analytics.weeklyVolumePoints else analytics.sessionVolumePoints,
                    showWeekly = state.showWeeklyVolume,
                    unit = analytics.preferredUnit,
                    unitFactor = unitFactor,
                    onToggleWeekly = { viewModel.setVolumeGrouping(it) }
                )
            }

            // 2. Progresión por Ejercicio (Chart on top, tappable 4:3 exercise thumbnail below)
            if (analytics.exerciseProgressions.isNotEmpty()) {
                item {
                    CleanExerciseProgressionCard(
                        allExercises = analytics.exerciseProgressions,
                        selectedMuscle = state.selectedMuscleFilter,
                        selectedExerciseId = state.selectedExerciseId,
                        unit = analytics.preferredUnit,
                        unitFactor = unitFactor,
                        onSelectMuscle = { viewModel.selectMuscleFilter(it) },
                        onSelectExercise = { viewModel.selectExercise(it) }
                    )
                }
            }

            // 3. Frecuencia Semanal (Clear date labels + 5 legible indicators)
            item {
                ClearWeeklyFrequencyCard(counts = analytics.weeklyFrequencyCounts)
            }

            // 4. Clean bottom navigation button -> Dedicated Historial screen
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenHistory() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = BeastOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Ver historial de sesiones",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${analytics.history.size} sesiones completadas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Abrir historial",
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnhancedKpiCard(
    icon: ImageVector,
    value: String,
    label: String,
    accentIcon: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accentIcon) BeastOrange else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            modifier = Modifier.padding(16.dp),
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
                        color = TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                    val totalShown = points.sumOf { it.volumeKg * unitFactor }
                    Text(
                        text = String.format(Locale.US, "Acumulado: %,.0f %s", totalShown, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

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
                val maxVolDisplay = (points.maxOfOrNull { it.volumeKg * unitFactor } ?: 1.0).coerceAtLeast(1.0)
                val midVolDisplay = maxVolDisplay / 2.0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-Axis Labels (Max, Mid, 0)
                    Column(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = formatCompactAxisNumber(maxVolDisplay),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = formatCompactAxisNumber(midVolDisplay),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.75f)
                        )
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.6f)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Rounded Line Bars Canvas
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                    ) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val gy = size.height * frac
                            drawLine(
                                color = SubtleBorder,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (frac < 1f) dash else null
                            )
                        }

                        val count = points.size
                        val slotWidth = size.width / count.coerceAtLeast(1)
                        val strokeW = (slotWidth * 0.42f).coerceIn(8.dp.toPx(), 16.dp.toPx())
                        val halfCap = strokeW / 2f
                        val usableHeight = (size.height - strokeW).coerceAtLeast(10f)

                        points.forEachIndexed { idx, pt ->
                            val cx = slotWidth * idx + slotWidth / 2f
                            val displayVal = pt.volumeKg * unitFactor
                            val ratio = (displayVal / maxVolDisplay).toFloat().coerceIn(0.06f, 1f)

                            val bottomY = size.height - halfCap
                            val topY = (bottomY - usableHeight * ratio).coerceAtMost(bottomY - 2.dp.toPx())

                            // Subtle background track line
                            drawLine(
                                color = TableRowOdd,
                                start = Offset(cx, halfCap),
                                end = Offset(cx, bottomY),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )

                            // Dual-tone vertical gradient line bar (#FF6B00 -> #FF9E2C) with circular StrokeCap.Round
                            drawLine(
                                brush = Brush.verticalGradient(
                                    colors = listOf(BeastOrange, BeastOrangeLight),
                                    startY = topY - halfCap,
                                    endY = bottomY + halfCap
                                ),
                                start = Offset(cx, topY),
                                end = Offset(cx, bottomY),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // X-Axis Labels aligned beneath the chart area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (points.size <= 6) {
                        points.forEach { pt ->
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = points.first().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = points[points.size / 2].label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = points.last().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactAxisNumber(value: Double): String {
    return when {
        value >= 1000.0 -> String.format(Locale.US, "%.1fk", value / 1000.0).replace(".0k", "k")
        else -> String.format(Locale.US, "%.0f", value)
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
            .height(32.dp)
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 11.dp)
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
                    color = TextPrimary,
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
            modifier = Modifier.padding(16.dp),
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
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                if (pts.isNotEmpty()) {
                    Text(
                        text = "PR ${formatNumericDisplay(activeExercise.currentMaxKg * factor)} $metricSuffix",
                        style = MaterialTheme.typography.labelMedium,
                        color = BeastOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Chart FIRST at top
            if (pts.isNotEmpty()) {
                val minVal = (pts.minOf { it.weightKg * factor } - 2.5).coerceAtLeast(0.0)
                val maxVal = (pts.maxOf { it.weightKg * factor } + 2.5).coerceAtLeast(minVal + 5.0)
                val dash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(38.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = formatNumericDisplay(maxVal),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = formatNumericDisplay((minVal + maxVal) / 2.0),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.7f)
                        )
                        Text(
                            text = formatNumericDisplay(minVal),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.6f)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 6.dp)
                    ) {
                        for (grid in 0..2) {
                            val y = size.height * (grid / 2f)
                            drawLine(
                                color = SubtleBorder,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (grid < 2) dash else null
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
                                    colors = listOf(BeastOrange.copy(alpha = 0.28f), Color.Transparent)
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
                            drawCircle(color = ObsidianBlack, radius = 5.5.dp.toPx(), center = pt)
                            drawCircle(color = BeastOrangeLight, radius = 3.5.dp.toPx(), center = pt)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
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
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin sesiones registradas para este ejercicio todavía.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Exercise 4:3 Thumbnail BELOW the chart — tapping the image/row opens the exercise selector (NO Cambiar button)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPickerSheet = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BeastDrawableImage(
                        drawableName = activeExercise.drawable,
                        contentDescription = "Toca para elegir ejercicio",
                        modifier = Modifier
                            .width(82.dp)
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(8.dp))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = activeExercise.exerciseName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailLine = if (pts.isNotEmpty()) {
                            "Último: ${formatNumericDisplay(pts.last().weightKg * factor)} $metricSuffix · Toca para cambiar"
                        } else {
                            "Toca la imagen para cambiar de ejercicio"
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Cambiar ejercicio",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Weekly Frequency with clear date labels and 5 legible visual capsule indicators per week.
 */
@Composable
private fun ClearWeeklyFrequencyCard(counts: List<Pair<String, Int>>) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FRECUENCIA SEMANAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Meta: 5 sesiones",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                counts.forEachIndexed { idx, (weekLabel, count) ->
                    val isCurrentWeek = idx == counts.lastIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$count/5",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (count >= 5) BeastOrange else TextPrimary,
                            fontWeight = FontWeight.Black
                        )

                        // 5 clear vertical stacked capsule indicators (bottom-to-top fill: 1..5)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            for (level in 5 downTo 1) {
                                val filled = count >= level
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            when {
                                                filled && count >= 4 -> BeastOrange
                                                filled -> TextPrimary
                                                else -> SubtleBorder
                                            }
                                        )
                                )
                            }
                        }

                        Text(
                            text = weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrentWeek) TextPrimary else TextSecondary,
                            fontWeight = if (isCurrentWeek) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated full-screen Session History view accessed via "Ver historial de sesiones >"
 * with soft alternating row colors (#18181B / #1E1E22), clean REPS/RIR spacing, and smooth animateContentSize accordions.
 */
@Composable
fun EvolutionHistoryScreen(
    viewModel: EvolutionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics = state.analytics
    val isLbs = analytics.preferredUnit.equals("LBS", ignoreCase = true)
    val unitFactor = if (isLbs) 2.20462262 else 1.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Dedicated 64.dp Header with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BeastCircleIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver a Evolución",
                containerColor = SurfaceCard,
                onClick = onNavigateBack
            )
            Column {
                Text(
                    text = "HISTORIAL DE SESIONES",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${analytics.history.size} entrenamientos registrados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        HorizontalDivider(color = SubtleBorder)

        if (analytics.history.isEmpty()) {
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
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                items(analytics.history, key = { it.sessionId }) { session ->
                    val isExpanded = session.sessionId in state.expandedSessionIds
                    val sets = state.sessionSetsBySessionId[session.sessionId].orEmpty()
                    HistoryAccordionSessionItem(
                        session = session,
                        isExpanded = isExpanded,
                        sets = sets,
                        unitFactor = unitFactor,
                        onToggle = { viewModel.toggleSessionExpanded(session.sessionId) }
                    )
                    HorizontalDivider(color = SubtleBorder)
                }
            }
        }
    }
}

@Composable
private fun HistoryAccordionSessionItem(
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
            .animateContentSize()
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
                        color = TextSecondary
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    grouped.forEach { (exerciseName, exSets) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            // Balanced column headers with generous spacing between REPS and RIR
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                    modifier = Modifier.weight(1.15f)
                                )
                                Text(
                                    text = "REPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.85f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "RIR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(48.dp)
                                )
                            }

                            // Soft alternating row colors (#18181B / #1E1E22)
                            exSets.forEachIndexed { rowIdx, s ->
                                val rowColor = if (rowIdx % 2 == 0) TableRowEven else TableRowOdd
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(rowColor)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${s.setNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.width(52.dp)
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
                                        modifier = Modifier.weight(1.15f)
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
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "${s.rir}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(48.dp)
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
