package com.beastmode.gym.ui.screens.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.beastmode.gym.domain.model.PlateCalculator
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorSheet(
    initialWeightKg: Double,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weightText by remember(initialWeightKg) {
        mutableStateOf(formatKgValue(initialWeightKg.coerceAtLeast(PlateCalculator.BAR_WEIGHT_KG)))
    }

    val targetKg = weightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: PlateCalculator.BAR_WEIGHT_KG
    val result = remember(targetKg) { PlateCalculator.calculate(targetKg) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "CALCULADORA DE DISCOS (BARRA 20 KG)",
                style = MaterialTheme.typography.titleMedium,
                color = BeastAmber,
                fontWeight = FontWeight.Black
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepChipButton(label = "-5") {
                    val next = (targetKg - 5.0).coerceAtLeast(PlateCalculator.BAR_WEIGHT_KG)
                    weightText = formatKgValue(next)
                }
                StepChipButton(label = "-2.5") {
                    val next = (targetKg - 2.5).coerceAtLeast(PlateCalculator.BAR_WEIGHT_KG)
                    weightText = formatKgValue(next)
                }
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                            weightText = input
                        }
                    },
                    singleLine = true,
                    suffix = { Text("kg", color = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeastOrange,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    ),
                    modifier = Modifier.weight(1f)
                )
                StepChipButton(label = "+2.5") {
                    weightText = formatKgValue(targetKg + 2.5)
                }
                StepChipButton(label = "+5") {
                    weightText = formatKgValue(targetKg + 5.0)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(40.0, 60.0, 80.0, 100.0, 120.0, 140.0).forEach { preset ->
                    val selected = kotlin.math.abs(targetKg - preset) < 0.01
                    FilterChip(
                        selected = selected,
                        onClick = { weightText = formatKgValue(preset) },
                        label = { Text("${preset.toInt()} kg") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeastOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = SurfaceElevated,
                            labelColor = TextPrimary
                        )
                    )
                }
            }

            // Barbell Sleeve Visual
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBlack,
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
                            text = "TOTAL CARGADO",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${formatKgValue(result.achievableKg)} kg",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BeastOrange,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Visual sleeve representation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(12.dp)
                                .background(Color(0xFF7A7A85))
                        )
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(32.dp)
                                .background(Color(0xFFA0A0AA))
                        )
                        if (result.perSide.isEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Solo barra olímpica (20 kg)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                result.perSide.forEach { entry ->
                                    repeat(entry.count.coerceAtMost(6)) {
                                        Box(
                                            modifier = Modifier
                                                .width(plateVisualWidth(entry.weightKg).dp)
                                                .height(plateVisualHeight(entry.weightKg).dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(plateColor(entry.weightKg))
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

                    if (result.perSide.isEmpty()) {
                        Text(
                            text = "Sin discos (20 kg barra vacía)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.perSide.forEach { plate ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${plate.count} × ${formatKgValue(plate.weightKg)} kg",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${formatKgValue(plate.count * plate.weightKg)} kg / lado",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (result.remainderKg >= 0.1) {
                        Text(
                            text = "Diferencia sin discos menores a 1.25 kg: ${formatKgValue(result.remainderKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = BeastAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StepChipButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, SubtleBorder),
        shape = RoundedCornerShape(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.height(48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}

private fun plateColor(weightKg: Double): Color {
    return when (weightKg) {
        25.0 -> Color(0xFFD9383A)
        20.0 -> Color(0xFF2B6CB0)
        15.0 -> Color(0xFFD69E2E)
        10.0 -> Color(0xFF2F855A)
        5.0 -> Color(0xFFE2E8F0)
        2.5 -> Color(0xFFFF6B00)
        else -> Color(0xFFA0AEC0)
    }
}

private fun plateVisualHeight(weightKg: Double): Int {
    return when {
        weightKg >= 20.0 -> 58
        weightKg >= 15.0 -> 50
        weightKg >= 10.0 -> 44
        weightKg >= 5.0 -> 36
        else -> 28
    }
}

private fun plateVisualWidth(weightKg: Double): Int {
    return when {
        weightKg >= 20.0 -> 14
        weightKg >= 10.0 -> 11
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
