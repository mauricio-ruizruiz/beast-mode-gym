package com.beastmode.gym.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beastmode.gym.ui.screens.workout.FullScreenPlateCalculatorDialog
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.HapticHelper
import java.util.Locale

enum class NumericKeypadMode {
    WEIGHT_KG,
    WEIGHT_LBS,
    DECIMAL,
    REPS,
    TIME_SECONDS,
    RIR
}

data class KeypadRequest(
    val title: String,
    val unitSuffix: String = "",
    val initialValue: String,
    val mode: NumericKeypadMode,
    val showNextSetAction: Boolean = false,
    val nextActionLabel: String = "",
    val showPlateCalculator: Boolean = false
)

/**
 * Custom dark-themed numeric keypad BottomSheet replacing Android's native soft keyboard.
 * - Large comfortable touch area for LIMPIAR
 * - Single clean CONFIRMAR action (no distracting "Siguiente campo / Reps ->" button)
 * - Plate Calculator trigger ONLY when [request.showPlateCalculator] is true
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeastNumericKeypadSheet(
    request: KeypadRequest,
    hapticEnabled: Boolean = true,
    onConfirm: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onNextSet: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var buffer by remember(request) { mutableStateOf(request.initialValue) }
    var replaceOnFirstDigit by remember(request) { mutableStateOf(true) }
    var showFullScreenPlates by remember { mutableStateOf(false) }

    val allowDecimal = request.mode == NumericKeypadMode.WEIGHT_KG ||
        request.mode == NumericKeypadMode.WEIGHT_LBS ||
        request.mode == NumericKeypadMode.DECIMAL

    if (showFullScreenPlates) {
        val currentVal = buffer.toDoubleOrNull() ?: 45.0
        val unit = if (request.mode == NumericKeypadMode.WEIGHT_LBS) "LBS" else "KG"
        FullScreenPlateCalculatorDialog(
            initialWeight = currentVal,
            initialUnit = unit,
            onApplyWeight = { applied ->
                replaceOnFirstDigit = false
                buffer = formatNumericDisplay(applied)
            },
            onDismiss = { showFullScreenPlates = false }
        )
    }

    fun tick() {
        if (hapticEnabled) HapticHelper.vibrateTick(context)
    }

    fun appendDigit(digit: String) {
        tick()
        val next = if (replaceOnFirstDigit) {
            replaceOnFirstDigit = false
            if (digit == ".") "0." else digit
        } else {
            if (digit == "." && buffer.contains(".")) return
            if (buffer == "0" && digit != ".") digit else buffer + digit
        }
        if (next.length <= 7) {
            buffer = next
        }
    }

    fun backspace() {
        tick()
        replaceOnFirstDigit = false
        buffer = if (buffer.length <= 1) "0" else buffer.dropLast(1)
    }

    fun applyDelta(delta: Double) {
        tick()
        replaceOnFirstDigit = false
        val current = buffer.toDoubleOrNull() ?: 0.0
        val raw = (current + delta).coerceAtLeast(0.0)
        val clamped = if (request.mode == NumericKeypadMode.RIR) raw.coerceIn(0.0, 5.0) else raw
        buffer = if (allowDecimal) {
            formatNumericDisplay(clamped)
        } else {
            clamped.toInt().toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top title + Plate Calculator button + Large comfortable LIMPIAR button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.title.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (request.showPlateCalculator) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .height(40.dp)
                                .clickable {
                                    tick()
                                    showFullScreenPlates = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = "Calculadora de discos",
                                    tint = BeastOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "DISCOS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Much larger and comfortable touch area for LIMPIAR (40.dp height, wide padding)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable {
                                tick()
                                replaceOnFirstDigit = false
                                buffer = "0"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "LIMPIAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = buffer.ifEmpty { "0" },
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    if (request.unitSuffix.isNotBlank()) {
                        Text(
                            text = request.unitSuffix,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }

            QuickAdjustRow(
                mode = request.mode,
                onDelta = { applyDelta(it) },
                onExactValue = { exact ->
                    tick()
                    replaceOnFirstDigit = false
                    buffer = exact
                }
            )

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(if (allowDecimal) "." else "00", "0", "BACK")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            KeypadDigitButton(
                                key = key,
                                onClick = {
                                    when (key) {
                                        "BACK" -> backspace()
                                        "00" -> {
                                            appendDigit("0")
                                            appendDigit("0")
                                        }
                                        else -> appendDigit(key)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Single clean CONFIRMAR button
            Button(
                onClick = {
                    tick()
                    onConfirm(buffer.ifBlank { "0" })
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BeastOrange,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CONFIRMAR",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun QuickAdjustRow(
    mode: NumericKeypadMode,
    onDelta: (Double) -> Unit,
    onExactValue: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (mode) {
            NumericKeypadMode.WEIGHT_KG, NumericKeypadMode.DECIMAL -> {
                listOf(-5.0 to "-5", -2.5 to "-2.5", 2.5 to "+2.5", 5.0 to "+5").forEach { (d, lbl) ->
                    QuickPill(label = lbl, highlight = d > 0, onClick = { onDelta(d) }, modifier = Modifier.weight(1f))
                }
            }
            NumericKeypadMode.WEIGHT_LBS -> {
                listOf(-10.0 to "-10", -5.0 to "-5", 5.0 to "+5", 10.0 to "+10").forEach { (d, lbl) ->
                    QuickPill(label = lbl, highlight = d > 0, onClick = { onDelta(d) }, modifier = Modifier.weight(1f))
                }
            }
            NumericKeypadMode.TIME_SECONDS -> {
                listOf(-15.0 to "-15s", -5.0 to "-5s", 5.0 to "+5s", 15.0 to "+15s").forEach { (d, lbl) ->
                    QuickPill(label = lbl, highlight = d > 0, onClick = { onDelta(d) }, modifier = Modifier.weight(1f))
                }
            }
            NumericKeypadMode.RIR -> {
                listOf("0", "1", "2", "3").forEach { rir ->
                    QuickPill(label = "RIR $rir", highlight = true, onClick = { onExactValue(rir) }, modifier = Modifier.weight(1f))
                }
            }
            NumericKeypadMode.REPS -> {
                listOf(-2.0 to "-2", -1.0 to "-1", 1.0 to "+1", 2.0 to "+2").forEach { (d, lbl) ->
                    QuickPill(label = lbl, highlight = d > 0, onClick = { onDelta(d) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickPill(
    label: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
            .height(38.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlight) TextPrimary else TextSecondary,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun KeypadDigitButton(
    key: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
            .height(54.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (key == "BACK") {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Borrar",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = key,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Tappable read-only numeric display cell that triggers BeastNumericKeypad (never opens system IME).
 */
@Composable
fun BeastNumericFieldBox(
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = "",
    isHighlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBlack,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) BeastOrange else SubtleBorder
        ),
        modifier = modifier
            .height(42.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            if (suffix.isNotBlank()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

fun formatNumericDisplay(value: Double): String {
    return if (kotlin.math.abs(value - value.toInt()) < 0.01) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
