package com.beastmode.gym.ui.screens.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.beastmode.gym.domain.model.BarbellType
import com.beastmode.gym.domain.model.PlateCalculator
import com.beastmode.gym.domain.model.PlateCount
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import java.util.Locale

private const val LBS_TO_KG = 0.45359237
private const val KG_TO_LBS = 2.20462262

/**
 * Full-screen Plate Calculator supporting Olympic, Standard, and EZ bars,
 * tactile LBS plate buttons (45, 35, 25, 10, 5, 2.5 lb), presets, and active unit display.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenPlateCalculatorDialog(
    initialWeight: Double,
    initialUnit: String,
    defaultBarbellType: BarbellType = BarbellType.OLYMPIC,
    onApplyWeight: ((Double) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var activeUnit by remember(initialUnit) {
        mutableStateOf(if (initialUnit.equals("LBS", ignoreCase = true)) "LBS" else "KG")
    }
    var selectedBar by remember(defaultBarbellType) { mutableStateOf(defaultBarbellType) }

    // Track manually loaded LBS plates per side: map of plateLb -> countPerSide
    val lbsPlatesPerSide = remember {
        mutableStateMapOf<Double, Int>().apply {
            val initLbs = if (initialUnit.equals("LBS", ignoreCase = true)) {
                initialWeight
            } else {
                initialWeight * KG_TO_LBS
            }
            val calc = PlateCalculator.calculate(initLbs, defaultBarbellType, "LBS")
            calc.perSide.forEach { put(it.weight, it.count) }
        }
    }

    val lbsPlateOptions = PlateCalculator.AVAILABLE_PLATES_LBS // 45, 35, 25, 10, 5, 2.5

    val perSideLoadedList = lbsPlateOptions.mapNotNull { w ->
        val c = lbsPlatesPerSide[w] ?: 0
        if (c > 0) PlateCount(w, c) else null
    }
    val totalLbs = selectedBar.weightLbs + 2.0 * perSideLoadedList.sumOf { it.weight * it.count }
    val totalKg = selectedBar.weightKg + (2.0 * perSideLoadedList.sumOf { it.weight * it.count } * LBS_TO_KG)

    val primaryDisplayTotal = if (activeUnit == "LBS") totalLbs else kotlin.math.round(totalKg * 2.0) / 2.0
    val secondaryDisplayText = if (activeUnit == "LBS") {
        "≈ ${formatKgValue(totalKg)} KG"
    } else {
        "≈ ${formatKgValue(totalLbs)} LBS"
    }

    fun applyPresetInActiveUnit(targetInActiveUnit: Double) {
        val targetLbs = if (activeUnit == "LBS") targetInActiveUnit else targetInActiveUnit * KG_TO_LBS
        val breakdown = PlateCalculator.calculate(targetLbs, selectedBar, "LBS")
        lbsPlatesPerSide.clear()
        breakdown.perSide.forEach { lbsPlatesPerSide[it.weight] = it.count }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Full-screen Top Bar
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 6.dp)
                    ) {
                        BeastCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Cerrar",
                            onClick = onDismiss
                        )
                        Text(
                            text = "CALCULADORA DE DISCOS",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        listOf("KG", "LBS").forEach { unit ->
                            FilterChip(
                                selected = activeUnit == unit,
                                onClick = { activeUnit = unit },
                                label = { Text(unit, fontWeight = FontWeight.Black) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeastOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Barbell Type Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TIPO DE BARRA",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BarbellType.entries.forEach { bar ->
                            val selected = selectedBar == bar
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BeastOrange.copy(alpha = 0.18f) else SurfaceCard,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) BeastOrange else SubtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedBar = bar }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = bar.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) BeastOrange else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${bar.weightKg.toInt()} kg / ${bar.weightLbs.toInt()} lb",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Visual Barbell Sleeve & Total Readout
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
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "PESO TOTAL EN BARRA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${formatKgValue(primaryDisplayTotal)} $activeUnit",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = BeastOrange,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = secondaryDisplayText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BeastAmber
                                )
                            }

                            OutlinedButton(
                                onClick = { lbsPlatesPerSide.clear() },
                                border = BorderStroke(1.dp, SubtleBorder),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Vaciar", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Visual Sleeve
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBlack)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(12.dp)
                                    .background(Color(0xFF7A7A85))
                            )
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(34.dp)
                                    .background(Color(0xFFA0A0AA))
                            )
                            if (perSideLoadedList.isEmpty()) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Solo barra (${selectedBar.weightKg.toInt()} kg / ${selectedBar.weightLbs.toInt()} lb)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    perSideLoadedList.forEach { entry ->
                                        repeat(entry.count.coerceAtMost(6)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(lbsPlateVisualWidth(entry.weight).dp)
                                                    .height(lbsPlateVisualHeight(entry.weight).dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(lbsPlateColor(entry.weight))
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .background(Color(0xFF5A5A64))
                            )
                        }

                        HorizontalDivider(color = SubtleBorder)

                        Text(
                            text = "POR CADA LADO DE LA BARRA:",
                            style = MaterialTheme.typography.labelMedium,
                            color = BeastAmber
                        )

                        if (perSideLoadedList.isEmpty()) {
                            Text(
                                text = "Sin discos cargados",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                perSideLoadedList.forEach { plate ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ObsidianBlack,
                                        border = BorderStroke(1.dp, SubtleBorder)
                                    ) {
                                        Text(
                                            text = "${plate.count} × ${formatKgValue(plate.weight)} lb",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Tactile LBS Plate Buttons (45, 35, 25, 10, 5, 2.5 lb per side)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DISCOS EN LIBRAS (POR LADO)",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lbsPlateOptions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { plateLb ->
                                    val count = lbsPlatesPerSide[plateLb] ?: 0
                                    LbsPlateStepperCard(
                                        plateLb = plateLb,
                                        countPerSide = count,
                                        onAdd = {
                                            lbsPlatesPerSide[plateLb] = count + 1
                                        },
                                        onRemove = {
                                            if (count > 1) {
                                                lbsPlatesPerSide[plateLb] = count - 1
                                            } else {
                                                lbsPlatesPerSide.remove(plateLb)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Quick Presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PRESETS RÁPIDOS ($activeUnit)",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                    val presets = if (activeUnit == "LBS") {
                        listOf(95.0, 135.0, 185.0, 225.0, 275.0, 315.0)
                    } else {
                        listOf(40.0, 60.0, 80.0, 100.0, 120.0, 140.0)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(primaryDisplayTotal - preset) < 1.0,
                                onClick = { applyPresetInActiveUnit(preset) },
                                label = { Text("${preset.toInt()} $activeUnit") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeastOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = SurfaceCard,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Footer Apply / Close button
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val returnVal = if (initialUnit.equals("LBS", ignoreCase = true)) {
                            totalLbs
                        } else {
                            kotlin.math.round(totalKg * 2.0) / 2.0
                        }
                        onApplyWeight?.invoke(returnVal)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BeastOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (onApplyWeight != null) {
                            "USAR ${formatKgValue(primaryDisplayTotal)} $activeUnit"
                        } else {
                            "CERRAR CALCULADORA"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun LbsPlateStepperCard(
    plateLb: Double,
    countPerSide: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (countPerSide > 0) BeastOrange else SubtleBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onRemove,
                enabled = countPerSide > 0,
                modifier = Modifier
                    .size(36.dp)
                    .background(ObsidianBlack, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Quitar ${formatKgValue(plateLb)} lb",
                    tint = if (countPerSide > 0) TextPrimary else SubtleBorder,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${formatKgValue(plateLb)} lb",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (countPerSide > 0) "$countPerSide / lado" else "0 / lado",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (countPerSide > 0) BeastOrange else TextSecondary
                )
            }

            IconButton(
                onClick = onAdd,
                modifier = Modifier
                    .size(36.dp)
                    .background(BeastOrange, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Sumar ${formatKgValue(plateLb)} lb",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun lbsPlateColor(weightLb: Double): Color {
    return when (weightLb) {
        45.0 -> Color(0xFF2B6CB0)
        35.0 -> Color(0xFFD69E2E)
        25.0 -> Color(0xFF64748B)
        10.0 -> Color(0xFFE2E8F0)
        5.0 -> Color(0xFFFF6B00)
        else -> Color(0xFFA0AEC0)
    }
}

private fun lbsPlateVisualHeight(weightLb: Double): Int {
    return when {
        weightLb >= 45.0 -> 60
        weightLb >= 35.0 -> 52
        weightLb >= 25.0 -> 46
        weightLb >= 10.0 -> 38
        else -> 28
    }
}

private fun lbsPlateVisualWidth(weightLb: Double): Int {
    return when {
        weightLb >= 35.0 -> 14
        weightLb >= 10.0 -> 11
        else -> 8
    }
}

fun formatKgValue(value: Double): String {
    return if (kotlin.math.abs(value - value.toInt()) < 0.01) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
