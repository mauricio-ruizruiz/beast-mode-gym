package com.beastmode.gym.ui.screens.finish

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.screens.workout.formatSecondsClock
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import java.util.Locale
import kotlin.math.sin

private data class SparkSeed(
    val xFraction: Float,
    val speed: Float,
    val phaseOffset: Float,
    val radiusDp: Float,
    val isAmber: Boolean
)

@Composable
fun FinishScreen(
    viewModel: FinishViewModel,
    onDoneClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BeastOrange)
        }
        return
    }

    val detail = state.detail
    if (detail == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = onDoneClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BeastOrange,
                    contentColor = ObsidianBlack
                )
            ) {
                Text("VOLVER A ARENA", fontWeight = FontWeight.Black)
            }
        }
        return
    }

    val entranceScale = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
            }
    ) {
        VisualFinishHeroCard(
            detail = detail,
            showCelebrationSparks = true,
            primaryActionLabel = "VOLVER A ARENA",
            onPrimaryAction = onDoneClick,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Reusable Visual-First Finish Card (zero green; uses BeastOrange & TextPrimary, 40.dp CircleShape edit icon,
 * and optional Beast Mode orange ember/spark celebration particles).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualFinishHeroCard(
    detail: FinishedWorkoutDetail,
    modifier: Modifier = Modifier,
    topTag: String = "SESIÓN COMPLETADA",
    calendarDateLabel: String? = null,
    showCelebrationSparks: Boolean = false,
    onEditSessionClick: (() -> Unit)? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null
) {
    val displayVolume = if (detail.preferredUnit.equals("LBS", ignoreCase = true)) {
        detail.totalVolumeKg * 2.20462262
    } else {
        detail.totalVolumeKg
    }
    val volumeFormatted = String.format(Locale.US, "%,.0f %s", displayVolume, detail.preferredUnit)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.5.dp, BeastOrange.copy(alpha = 0.78f)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BeastDrawableImage(
                drawableName = detail.completionCoverDrawable,
                contentDescription = detail.completionCoverTitle,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                fallbackLabel = detail.completionCoverTitle
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.16f),
                            0.40f to Color.Transparent,
                            0.64f to ObsidianBlack.copy(alpha = 0.68f),
                            1.0f to ObsidianBlack
                        )
                    )
            )

            if (showCelebrationSparks) {
                BeastCelebrationSparksCanvas(modifier = Modifier.fillMaxSize())
            }

            // Top row: Orange/White completion pill + date pill + 40.dp CircleShape Pencil Edit button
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
                        color = BeastOrange
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = ObsidianBlack,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = topTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    if (!calendarDateLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianBlack.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = calendarDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (onEditSessionClick != null) {
                    BeastCircleIconButton(
                        icon = Icons.Default.Edit,
                        contentDescription = "Editar entrenamiento",
                        tint = TextPrimary,
                        onClick = onEditSessionClick
                    )
                }
            }

            // Bottom integrated content
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = detail.completionCoverTitle.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = detail.routineName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BeastAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (detail.achievements.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        detail.achievements.forEach { badge ->
                            AchievementBadgePill(label = badge)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OverlayStatItem(label = "VOLUMEN", value = volumeFormatted, highlight = BeastOrange)
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(SubtleBorder)
                        )
                        OverlayStatItem(
                            label = "DURACIÓN",
                            value = formatDurationCompact(detail.durationSeconds),
                            highlight = TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(SubtleBorder)
                        )
                        OverlayStatItem(
                            label = "SERIES",
                            value = "${detail.completedSetsCount}",
                            highlight = BeastAmber
                        )
                    }
                }

                if (primaryActionLabel != null && onPrimaryAction != null) {
                    Button(
                        onClick = onPrimaryAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = primaryActionLabel,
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
private fun BeastCelebrationSparksCanvas(modifier: Modifier = Modifier) {
    val sparks = remember {
        List(22) { i ->
            SparkSeed(
                xFraction = ((i * 37 + 11) % 92 + 4) / 100f,
                speed = 0.65f + (i % 5) * 0.18f,
                phaseOffset = (i * 0.19f) % 1f,
                radiusDp = 1.8f + (i % 4) * 0.9f,
                isAmber = i % 2 == 0
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "beastSparks")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkProgress"
    )

    Canvas(modifier = modifier) {
        sparks.forEach { s ->
            val t = ((progress * s.speed) + s.phaseOffset) % 1f
            val y = size.height * (1f - t * 0.85f)
            val driftX = sin((t * 6.28f) + s.phaseOffset * 10f) * 14.dp.toPx()
            val x = (size.width * s.xFraction) + driftX
            val alpha = (1f - t).coerceIn(0f, 1f) * 0.78f
            val color = if (s.isAmber) BeastAmber else BeastOrange

            drawCircle(
                color = color.copy(alpha = alpha * 0.32f),
                radius = (s.radiusDp * 2.4f).dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = s.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun AchievementBadgePill(label: String) {
    val icon = when {
        label.contains("PR", ignoreCase = true) -> Icons.Default.EmojiEvents
        label.contains("Racha", ignoreCase = true) -> Icons.Default.LocalFireDepartment
        else -> Icons.Default.WorkspacePremium
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = ObsidianBlack.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, BeastAmber.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BeastAmber,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun OverlayStatItem(
    label: String,
    value: String,
    highlight: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = highlight,
            fontWeight = FontWeight.Black
        )
    }
}

fun formatDurationCompact(durationSeconds: Int): String {
    val hours = durationSeconds / 3600
    val mins = (durationSeconds % 3600) / 60
    return if (hours > 0) "${hours}h ${mins}m" else formatSecondsClock(durationSeconds)
}
