package com.beastmode.gym.ui.screens.routines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastHeaderActionButton
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage

@Composable
fun RoutinesScreen(
    viewModel: RoutinesViewModel,
    onEditRoutine: (String) -> Unit,
    onCreateRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Unified 64.dp Top Bar
        BeastTopBar(
            title = "RUTINAS",
            subtitle = "Ciclos A/B y personalizadas",
            actions = {
                BeastHeaderActionButton(
                    label = "Nueva",
                    icon = Icons.Default.Add,
                    isPrimary = true,
                    onClick = onCreateRoutine
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.weekARoutines.isNotEmpty()) {
                item {
                    Text(
                        text = "ROTACIÓN PPLUL · SEMANA A",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                }
                items(state.weekARoutines, key = { it.id }) { routine ->
                    VisualRoutineListItem(
                        routine = routine,
                        onEdit = { onEditRoutine(routine.id) }
                    )
                }
            }

            if (state.weekBRoutines.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ROTACIÓN PPLUL · SEMANA B",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                }
                items(state.weekBRoutines, key = { it.id }) { routine ->
                    VisualRoutineListItem(
                        routine = routine,
                        onEdit = { onEditRoutine(routine.id) }
                    )
                }
            }

            if (state.extraRoutines.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "RUTINAS EXTRA Y PERSONALIZADAS",
                        style = MaterialTheme.typography.labelLarge,
                        color = BeastAmber
                    )
                }
                items(state.extraRoutines, key = { it.id }) { routine ->
                    VisualRoutineListItem(
                        routine = routine,
                        onEdit = { onEditRoutine(routine.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualRoutineListItem(
    routine: RoutineCardModel,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            BeastDrawableImage(
                drawableName = routine.coverDrawable,
                contentDescription = routine.name,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                fallbackLabel = routine.coverTitle
            )
            // Lighter 0.65f scrim so cover illustrations pop clearly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBlack.copy(alpha = 0.08f),
                            0.45f to ObsidianBlack.copy(alpha = 0.60f),
                            1.0f to ObsidianBlack.copy(alpha = 0.94f)
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tag = when {
                    routine.isBase && !routine.weekCycle.isNullOrBlank() ->
                        "SEM ${routine.weekCycle} · DÍA ${routine.rotationOrder}"
                    routine.isBase -> "DÍA ${routine.rotationOrder} · PPLUL"
                    else -> "EXTRA · ${routine.blockType}"
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeastAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Only 40.dp CircleShape Edit icon on main card — NO trash can delete icon here
                BeastCircleIconButton(
                    icon = Icons.Default.Edit,
                    contentDescription = "Editar rutina",
                    tint = BeastOrange,
                    onClick = onEdit
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = routine.exercisesPreview.joinToString(" · ") { it.name }
                        .ifBlank { routine.description },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${routine.exerciseCount} ejercicios · ${routine.totalSets} series totales",
                    style = MaterialTheme.typography.labelMedium,
                    color = BeastOrange
                )
            }
        }
    }
}
