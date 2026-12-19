package com.beastmode.gym.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.HapticHelper

private data class RirOptionMeta(
    val value: Int,
    val title: String,
    val description: String
)

private val RIR_OPTIONS = listOf(
    RirOptionMeta(0, "0 · Fallo", "Máximo esfuerzo, 0 en reserva"),
    RirOptionMeta(1, "1", "1 repetición en reserva"),
    RirOptionMeta(2, "2", "2 repeticiones en reserva"),
    RirOptionMeta(3, "3", "3 en reserva · Control sólido"),
    RirOptionMeta(4, "4", "4 en reserva · Moderado"),
    RirOptionMeta(5, "5", "5+ en reserva · Calentamiento")
)

/**
 * Exclusive touch selector for RIR (0..5). Never invokes numeric or system keyboards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeastRirSelectorSheet(
    setNumber: Int,
    currentRir: Int,
    hapticEnabled: Boolean = true,
    onSelectRir: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SERIE #$setNumber · SELECCIONA RIR",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeastAmber,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Repeticiones en reserva",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // 2x3 Grid of exclusive tactile RIR options (0 to 5)
            RIR_OPTIONS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { opt ->
                        val selected = opt.value == currentRir
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BeastOrange else SurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) BeastOrange else SubtleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (hapticEnabled) HapticHelper.vibrateTick(context)
                                    onSelectRir(opt.value)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = opt.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selected) ObsidianBlack else TextPrimary
                                )
                                Text(
                                    text = opt.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ObsidianBlack.copy(alpha = 0.8f) else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
