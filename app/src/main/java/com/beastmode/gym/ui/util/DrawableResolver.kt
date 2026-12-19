package com.beastmode.gym.ui.util

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextSecondary
import java.util.concurrent.ConcurrentHashMap

private val drawableCache = ConcurrentHashMap<String, Int>()

/**
 * Resolves a drawable resource ID safely by name, returning 0 if missing or blank.
 */
@SuppressLint("DiscouragedApi")
fun getDrawableResId(context: Context, name: String?): Int {
    if (name.isNullOrBlank()) return 0
    val normalized = name.trim()
        .lowercase()
        .removeSuffix(".webp")
        .removeSuffix(".png")
        .removeSuffix(".jpg")
    if (normalized.isEmpty()) return 0

    return drawableCache.getOrPut(normalized) {
        context.resources.getIdentifier(normalized, "drawable", context.packageName)
    }
}

/**
 * Renders a drawable by name with configurable alignment and dark-mode fallback placeholder.
 */
@Composable
fun BeastDrawableImage(
    drawableName: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    fallbackLabel: String? = null
) {
    val context = LocalContext.current
    val resId = remember(drawableName) { getDrawableResId(context, drawableName) }

    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment
        )
    } else {
        Box(
            modifier = modifier
                .background(SurfaceCard)
                .border(1.dp, SubtleBorder),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = contentDescription,
                    tint = BeastOrange,
                    modifier = Modifier.size(32.dp)
                )
                if (!fallbackLabel.isNullOrBlank()) {
                    Text(
                        text = fallbackLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Standard Visual-First dark vertical scrim ensuring readable text over artwork.
 */
@Composable
fun VisualScrimOverlay(
    modifier: Modifier = Modifier,
    topAlpha: Float = 0.08f,
    midAlpha: Float = 0.72f,
    bottomAlpha: Float = 0.96f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to ObsidianBlack.copy(alpha = topAlpha),
                    0.48f to Color(0xCC121214).copy(alpha = midAlpha),
                    1.0f to ObsidianBlack.copy(alpha = bottomAlpha)
                )
            )
    )
}
