package com.beastmode.gym.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.PureAmoledBlack
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import java.util.Locale

/**
 * Wraps active workout screens to monitor touch inactivity and render the AMOLED-friendly
 * Cinematic Fake Lock Screen (#000000) after the configured standby timeout.
 */
@Composable
fun WorkoutStandbyContainer(
    isStandbyActive: Boolean,
    stripDrawable: String,
    contextTitle: String,
    elapsedSeconds: Int,
    restTimer: RestTimerState,
    onUserTouch: () -> Unit,
    onUnlockStandby: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isStandbyActive) {
                if (!isStandbyActive) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                onUserTouch()
                            }
                        }
                    }
                }
            }
    ) {
        content()

        AnimatedVisibility(
            visible = isStandbyActive,
            enter = fadeIn(animationSpec = tween(durationMillis = 360)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200))
        ) {
            BeastCinematicStandbyOverlay(
                stripDrawable = stripDrawable,
                contextTitle = contextTitle,
                elapsedSeconds = elapsedSeconds,
                restTimer = restTimer,
                onUnlock = onUnlockStandby
            )
        }
    }
}

@Composable
private fun BeastCinematicStandbyOverlay(
    stripDrawable: String,
    contextTitle: String,
    elapsedSeconds: Int,
    restTimer: RestTimerState,
    onUnlock: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureAmoledBlack)
            .pointerInput(Unit) {
                // Consume the wake touch so underlying workout controls are never clicked accidentally
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    waitForUpOrCancellation()?.consume()
                    onUnlock()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top subtle status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, start = 24.dp, end = 24.dp)
            ) {
                Text(
                    text = "STANDBY · ENTRENAMIENTO ACTIVO",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.55f),
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = contextTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary.copy(alpha = 0.82f),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Center section: Edge-to-edge Cinematic Horizontal Strip + Active Rest OR Session Time
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                // Edge-to-edge horizontal letterbox strip (NOT full screen)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    BeastDrawableImage(
                        drawableName = stripDrawable,
                        contentDescription = contextTitle,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                        fallbackLabel = contextTitle
                    )
                    // Top and bottom black letterbox fade into #000000 AMOLED canvas
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to PureAmoledBlack,
                                    0.18f to PureAmoledBlack.copy(alpha = 0.25f),
                                    0.50f to Color.Transparent,
                                    0.82f to PureAmoledBlack.copy(alpha = 0.28f),
                                    1.0f to PureAmoledBlack
                                )
                            )
                    )
                }

                // Timer display: Active Rest Countdown + Progress Bar OR Session Time Only
                if (restTimer.isRunning && restTimer.remainingSeconds > 0) {
                    val progress = if (restTimer.totalSeconds > 0) {
                        (restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat())
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp)
                    ) {
                        Text(
                            text = "DESCANSO EN CURSO",
                            style = MaterialTheme.typography.labelMedium,
                            color = BeastOrange,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = formatSecondsClock(restTimer.remainingSeconds),
                            fontSize = 64.sp,
                            lineHeight = 68.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = BeastOrange,
                            trackColor = SurfaceCard,
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TIEMPO DE SESIÓN",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary.copy(alpha = 0.65f),
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = formatStandbyElapsed(elapsedSeconds),
                            fontSize = 54.sp,
                            lineHeight = 58.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            // Bottom discrete unlock prompt
            Text(
                text = "Toca en cualquier parte para desbloquear",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary.copy(alpha = 0.42f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 28.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}

private fun formatStandbyElapsed(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
