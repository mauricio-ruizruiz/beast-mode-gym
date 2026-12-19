package com.beastmode.gym.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class RirDialMeta(
    val value: Int,
    val badge: String,
    val description: String
)

private val RIR_DIAL_OPTIONS = listOf(
    RirDialMeta(0, "FALLO MUSCULAR", "Máximo esfuerzo · 0 repeticiones en reserva"),
    RirDialMeta(1, "1 EN RESERVA", "Esfuerzo muy alto · Podrías hacer 1 más"),
    RirDialMeta(2, "2 EN RESERVA", "Zona óptima de hipertrofia · 2 en reserva"),
    RirDialMeta(3, "3 EN RESERVA", "Control técnico sólido · 3 en reserva"),
    RirDialMeta(4, "4 EN RESERVA", "Esfuerzo moderado · 4 en reserva"),
    RirDialMeta(5, "5+ EN RESERVA", "Serie ligera o calentamiento")
)

/**
 * Horizontal swipeable analog radio/dial RIR selector (0..5) with magnetic center snapping.
 * Never invokes numeric or system keyboards.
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
    val scope = rememberCoroutineScope()
    val initialIndex = currentRir.coerceIn(0, 5)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    val snappedIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) {
                initialIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visible.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: initialIndex
            }
        }
    }

    var lastTickedIndex by remember { mutableIntStateOf(initialIndex) }
    LaunchedEffect(snappedIndex) {
        if (snappedIndex != lastTickedIndex) {
            lastTickedIndex = snappedIndex
            if (hapticEnabled && listState.isScrollInProgress) {
                HapticHelper.vibrateTick(context)
            }
        }
    }

    val activeMeta = RIR_DIAL_OPTIONS.getOrElse(snappedIndex) { RIR_DIAL_OPTIONS[1] }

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
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SERIE #$setNumber · RIR",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Desliza el dial",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Analog Tuner / Radio Dial Container
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val itemWidth = 76.dp
                    val sidePadding = ((maxWidth - itemWidth) / 2).coerceAtLeast(0.dp)

                    // Center Highlight Window + Top/Bottom Analog Pointer Needle
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        // Center subtle vertical tuner line
                        drawLine(
                            color = BeastOrange.copy(alpha = 0.22f),
                            start = Offset(cx, 14.dp.toPx()),
                            end = Offset(cx, size.height - 14.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                        // Top triangle pointer
                        val triHalf = 6.dp.toPx()
                        val triH = 7.dp.toPx()
                        val topTriangle = Path().apply {
                            moveTo(cx - triHalf, 0f)
                            lineTo(cx + triHalf, 0f)
                            lineTo(cx, triH)
                            close()
                        }
                        drawPath(path = topTriangle, color = BeastOrange)

                        // Bottom triangle pointer
                        val bottomTriangle = Path().apply {
                            moveTo(cx - triHalf, size.height)
                            lineTo(cx + triHalf, size.height)
                            lineTo(cx, size.height - triH)
                            close()
                        }
                        drawPath(path = bottomTriangle, color = BeastOrange)
                    }

                    LazyRow(
                        state = listState,
                        flingBehavior = snapFling,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(RIR_DIAL_OPTIONS, key = { _, item -> item.value }) { idx, option ->
                            val isCentered = idx == snappedIndex
                            val scale by animateFloatAsState(
                                targetValue = if (isCentered) 1.24f else 0.86f,
                                animationSpec = spring(),
                                label = "rirDialScale"
                            )
                            val interactionSource = remember { MutableInteractionSource() }

                            Box(
                                modifier = Modifier
                                    .width(itemWidth)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (hapticEnabled) HapticHelper.vibrateTick(context)
                                        scope.launch { listState.animateScrollToItem(idx) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                // Minor tick marks on left/right edges of each dial unit
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val midY = size.height / 2f
                                    // Sub-ticks along bottom scale
                                    val tickBottom = size.height - 10.dp.toPx()
                                    for (sub in -2..2) {
                                        val tx = size.width / 2f + sub * (size.width / 5f)
                                        val len = if (sub == 0) 10.dp.toPx() else 5.dp.toPx()
                                        val col = if (sub == 0 && isCentered) BeastOrange else SubtleBorder
                                        drawLine(
                                            color = col,
                                            start = Offset(tx, tickBottom),
                                            end = Offset(tx, tickBottom - len),
                                            strokeWidth = if (sub == 0) 2.dp.toPx() else 1.dp.toPx()
                                        )
                                    }
                                    // Subtle midpoint mark
                                    drawCircle(
                                        color = SubtleBorder,
                                        radius = 1.5.dp.toPx(),
                                        center = Offset(size.width, midY)
                                    )
                                }

                                Text(
                                    text = "${option.value}",
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isCentered) TextPrimary else TextSecondary.copy(alpha = 0.45f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                )
                            }
                        }
                    }

                    // Left/right edge vignette so numbers fade into the dial housing smoothly
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to ObsidianBlack,
                                    0.18f to Color.Transparent,
                                    0.82f to Color.Transparent,
                                    1.0f to ObsidianBlack
                                )
                            )
                    )
                }
            }

            // Centered Label & Meaning below the magnetic dial position
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "RIR ${activeMeta.value} · ${activeMeta.badge}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (activeMeta.value == 0) BeastOrange else TextPrimary,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = activeMeta.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = {
                    if (hapticEnabled) HapticHelper.vibrateTick(context)
                    onSelectRir(activeMeta.value)
                },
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
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CONFIRMAR RIR ${activeMeta.value}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
