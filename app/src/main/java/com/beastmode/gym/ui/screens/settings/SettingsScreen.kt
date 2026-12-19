package com.beastmode.gym.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.BuildConfig
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage
import com.beastmode.gym.ui.util.BeastSoundManager
import com.beastmode.gym.ui.util.HapticHelper
import com.beastmode.gym.ui.util.HapticIntensityOption
import com.beastmode.gym.ui.util.NotificationToneOption

private enum class SettingsNumTarget {
    BODY_WEIGHT,
    KG_INCREMENT,
    LBS_INCREMENT,
    DEFAULT_REST
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val context = LocalContext.current

    var configuringGymId by remember { mutableStateOf<String?>(null) }
    var showNewGymDialog by remember { mutableStateOf(false) }
    var activeKeypadTarget by remember { mutableStateOf<SettingsNumTarget?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        BeastSoundManager.warmUp(context)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingExportJson
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(json)
                }
                Toast.makeText(context, "Respaldo guardado", Toast.LENGTH_SHORT).show()
            }
        }
        pendingExportJson = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
                if (!content.isNullOrBlank()) {
                    viewModel.importBackup(content)
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsMessageEvent.ToastMessage -> {
                    Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                }
                is SettingsMessageEvent.ExportJsonReady -> {
                    pendingExportJson = event.json
                    exportLauncher.launch("beastmode_backup.json")
                }
            }
        }
    }

    if (activeKeypadTarget != null && settings != null) {
        val target = activeKeypadTarget!!
        val req = when (target) {
            SettingsNumTarget.BODY_WEIGHT -> KeypadRequest(
                title = "Peso Corporal",
                unitSuffix = settings.preferredUnit,
                initialValue = formatNumericDisplay(settings.bodyWeight),
                mode = NumericKeypadMode.DECIMAL
            )
            SettingsNumTarget.KG_INCREMENT -> KeypadRequest(
                title = "Incremento en KG",
                unitSuffix = "KG",
                initialValue = formatNumericDisplay(settings.kgIncrement),
                mode = NumericKeypadMode.DECIMAL
            )
            SettingsNumTarget.LBS_INCREMENT -> KeypadRequest(
                title = "Incremento en LBS",
                unitSuffix = "LBS",
                initialValue = formatNumericDisplay(settings.lbsIncrement),
                mode = NumericKeypadMode.DECIMAL
            )
            SettingsNumTarget.DEFAULT_REST -> KeypadRequest(
                title = "Descanso Predeterminado",
                unitSuffix = "SEG",
                initialValue = settings.defaultRestSeconds.toString(),
                mode = NumericKeypadMode.TIME_SECONDS
            )
        }

        BeastNumericKeypadSheet(
            request = req,
            hapticEnabled = settings.hapticFeedback,
            onConfirm = { valStr ->
                val num = valStr.toDoubleOrNull() ?: 0.0
                when (target) {
                    SettingsNumTarget.BODY_WEIGHT -> viewModel.updateBodyWeight(num)
                    SettingsNumTarget.KG_INCREMENT -> viewModel.updateKgIncrement(num)
                    SettingsNumTarget.LBS_INCREMENT -> viewModel.updateLbsIncrement(num)
                    SettingsNumTarget.DEFAULT_REST -> viewModel.updateDefaultRestSeconds(num.toInt())
                }
                activeKeypadTarget = null
            },
            onDismiss = { activeKeypadTarget = null }
        )
    }

    if (showNewGymDialog) {
        var newGymName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewGymDialog = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            title = { Text("Nuevo Gimnasio") },
            text = {
                OutlinedTextField(
                    value = newGymName,
                    onValueChange = { newGymName = it },
                    label = { Text("Nombre del gimnasio") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BeastOrange,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createNewGym(newGymName)
                    showNewGymDialog = false
                }) {
                    Text("Crear", color = BeastOrange, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGymDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    configuringGymId?.let { targetGymId ->
        val gym = state.gyms.firstOrNull { it.id == targetGymId }
        if (gym != null) {
            FullScreenGymConfigDialog(
                gym = gym,
                isActiveGym = gym.id == settings?.activeGymId,
                allEquipment = state.equipmentCatalog,
                selectedCategory = state.selectedEquipmentCategory,
                onSelectCategory = { viewModel.selectEquipmentCategory(it) },
                onSaveGymName = { newName -> viewModel.renameGymById(gym.id, newName) },
                onSetActiveGym = { viewModel.selectActiveGym(gym.id) },
                onToggleItem = { eqId -> viewModel.toggleEquipmentInGym(gym.id, eqId) },
                onDismiss = { configuringGymId = null }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        BeastTopBar(
            title = "AJUSTES",
            subtitle = "Gimnasios, rotación, audio, standby y respaldos"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. GIMNASIOS: Title + "+" button on the right, clean vertical list below
            item {
                BorderlessSection(
                    title = "GIMNASIOS",
                    headerTrailing = {
                        Surface(
                            shape = CircleShape,
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { showNewGymDialog = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Añadir gimnasio",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.gyms.forEach { gym ->
                            val isActive = gym.id == settings?.activeGymId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) BeastOrange.copy(alpha = 0.55f) else SubtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { configuringGymId = gym.id }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = gym.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isActive) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = BeastOrange.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.5f))
                                                ) {
                                                    Text(
                                                        text = "ACTIVO",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = BeastOrange,
                                                        fontWeight = FontWeight.Black,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${gym.availableEquipment.size} de ${state.equipmentCatalog.size} implementos · Toca para configurar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Configurar gimnasio",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Rotación Semanal (ONLY 3-1-2-1 and 2-1-3-1)
            item {
                BorderlessSection(title = "ROTACIÓN SEMANAL") {
                    Text(
                        text = "Ciclo semanal de 5 entrenamientos PPLUL y 2 días de descanso:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "3-1-2-1" to "3-1-2-1 (Jue/Dom)",
                            "2-1-3-1" to "2-1-3-1 (Mié/Dom)"
                        ).forEach { (pattern, label) ->
                            val selected = (settings?.weeklyPattern ?: "3-1-2-1") == pattern
                            SelectableOptionButton(
                                label = label,
                                selected = selected,
                                onClick = { viewModel.updateWeeklyPattern(pattern) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Unidades y Carga
            if (settings != null) {
                item {
                    BorderlessSection(title = "UNIDADES Y CARGA") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unidad predeterminada",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("KG", "LBS").forEach { u ->
                                    SelectableOptionButton(
                                        label = u,
                                        selected = settings.preferredUnit == u,
                                        onClick = { viewModel.updatePreferredUnit(u) },
                                        heightDp = 36
                                    )
                                }
                            }
                        }

                        AlignedSettingValueRow(
                            label = "Peso corporal",
                            valueText = "${formatNumericDisplay(settings.bodyWeight)} ${settings.preferredUnit}",
                            onClick = { activeKeypadTarget = SettingsNumTarget.BODY_WEIGHT }
                        )
                        AlignedSettingValueRow(
                            label = "Incremento rápido en KG",
                            valueText = "${formatNumericDisplay(settings.kgIncrement)} kg",
                            onClick = { activeKeypadTarget = SettingsNumTarget.KG_INCREMENT }
                        )
                        AlignedSettingValueRow(
                            label = "Incremento rápido en LBS",
                            valueText = "${formatNumericDisplay(settings.lbsIncrement)} lb",
                            onClick = { activeKeypadTarget = SettingsNumTarget.LBS_INCREMENT }
                        )
                    }
                }

                // 4. Tiempos de Descanso
                item {
                    BorderlessSection(title = "TIEMPOS DE DESCANSO") {
                        SettingsSwitchRow(
                            title = "Auto-iniciar descanso",
                            subtitle = "Arranca el cronómetro al completar una serie",
                            checked = settings.autoStartRest,
                            onCheckedChange = { viewModel.updateAutoStartRest(it) }
                        )

                        AlignedSettingValueRow(
                            label = "Descanso base predeterminado",
                            valueText = "${settings.defaultRestSeconds} seg",
                            onClick = { activeKeypadTarget = SettingsNumTarget.DEFAULT_REST }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(60, 90, 120, 180).forEach { sec ->
                                SelectableOptionButton(
                                    label = "${sec}s",
                                    selected = settings.defaultRestSeconds == sec,
                                    onClick = { viewModel.updateDefaultRestSeconds(sec) },
                                    heightDp = 38,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 5. Vibración, Sonidos Agudos (Sin Audio Focus) y Falso Bloqueo AMOLED
                item {
                    BorderlessSection(title = "VIBRACIÓN, SONIDOS Y PANTALLA") {
                        // Haptic Feedback + Intensity
                        SettingsSwitchRow(
                            title = "Vibración háptica",
                            subtitle = "Pulsos táctiles en teclado, series y descanso",
                            checked = settings.hapticFeedback,
                            onCheckedChange = { viewModel.updateHapticFeedback(it) }
                        )

                        if (settings.hapticFeedback) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Intensidad de vibración",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                HapticIntensityOption.entries.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { opt ->
                                            val selected = settings.hapticIntensity.equals(opt.key, ignoreCase = true)
                                            SelectableOptionButton(
                                                label = opt.label,
                                                selected = selected,
                                                onClick = {
                                                    viewModel.updateHapticIntensity(opt.key)
                                                    HapticHelper.previewIntensity(context, opt.key)
                                                },
                                                heightDp = 38,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

                        // High-frequency SoundPool Notification Tones (Zero AudioFocus)
                        SettingsSwitchRow(
                            title = "Sonido al finalizar descanso",
                            subtitle = "Tonos agudos sobre tu música (nunca pausa ni baja el volumen)",
                            checked = settings.soundEffects,
                            onCheckedChange = { viewModel.updateSoundEffects(it) }
                        )

                        if (settings.soundEffects) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tono de alerta (toca para probar)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                NotificationToneOption.entries.chunked(2).forEach { rowTones ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowTones.forEach { tone ->
                                            val selected = settings.soundTone.equals(tone.key, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) BeastOrange else SurfaceCard,
                                                border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clickable {
                                                        viewModel.updateSoundTone(tone.key)
                                                        BeastSoundManager.playTone(context, tone.key)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                        contentDescription = null,
                                                        tint = if (selected) ObsidianBlack else TextSecondary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = tone.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (selected) ObsidianBlack else TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

                        // AMOLED Cinematic Fake Lock (Standby)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Falso bloqueo AMOLED en entrenamiento",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Pantalla negra cinematográfica con cronómetro tras inactividad",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Off",
                                    15 to "15s",
                                    30 to "30s",
                                    60 to "60s"
                                ).forEach { (sec, label) ->
                                    SelectableOptionButton(
                                        label = label,
                                        selected = settings.standbyTimeoutSeconds == sec,
                                        onClick = { viewModel.updateStandbyTimeout(sec) },
                                        heightDp = 38,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

                        // Keep Screen On
                        SettingsSwitchRow(
                            title = "Mantener pantalla encendida",
                            subtitle = "Evita suspensión del sistema durante sesiones activas",
                            checked = settings.keepScreenOn,
                            onCheckedChange = { viewModel.updateKeepScreenOn(it) }
                        )

                        if (settings.keepScreenOn) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(
                                    "WHILE_TRAINING" to "Toda la sesión",
                                    "DIM_AFTER_REST" to "Solo en descanso"
                                ).forEach { (key, label) ->
                                    SelectableOptionButton(
                                        label = label,
                                        selected = settings.sleepBehavior == key,
                                        onClick = { viewModel.updateSleepBehavior(key) },
                                        heightDp = 38,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Respaldos y Datos (Fixed non-clipping Exportar JSON / Importar JSON buttons)
            item {
                BorderlessSection(title = "RESPALDOS Y DATOS LOCALES") {
                    Text(
                        text = "Exporta o restaura tus rutinas, gimnasios e historial en JSON local.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.requestExportBackup() },
                            border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = BeastOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Exportar JSON",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Importar JSON",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 7. Hidden Developer Section strictly isolated by BuildConfig.DEBUG
            if (BuildConfig.DEBUG) {
                item {
                    BorderlessSection(
                        title = "DEVELOPER · DATOS DE PRUEBA (DEBUG ONLY)",
                        showBottomDivider = false
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Simulación de 1 mes PPLUL (Ciclos A/B)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${state.devSampleCount} sesiones históricas activas",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = state.devSampleCount > 0,
                                onCheckedChange = { enable -> viewModel.toggleDevSampleData(enable) },
                                modifier = Modifier.scale(0.8f),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = BeastOrange,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = SurfaceElevated
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 44
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BeastOrange else SurfaceCard,
        border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
        modifier = modifier
            .height(heightDp.dp)
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ObsidianBlack else TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BorderlessSection(
    title: String,
    showBottomDivider: Boolean = true,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                fontWeight = FontWeight.Bold
            )
            headerTrailing?.invoke()
        }
        content()
        if (showBottomDivider) {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = SubtleBorder)
        }
    }
}

@Composable
private fun AlignedSettingValueRow(
    label: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.8f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = BeastOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated
            )
        )
    }
}

/**
 * Full-screen dedicated Gym Configuration screen (name editing + active toggle + 1:1 visual equipment grid).
 */
@Composable
private fun FullScreenGymConfigDialog(
    gym: GymModel,
    isActiveGym: Boolean,
    allEquipment: List<EquipmentItemModel>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    onSaveGymName: (String) -> Unit,
    onSetActiveGym: () -> Unit,
    onToggleItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editedName by remember(gym.id, gym.name) { mutableStateOf(gym.name) }
    val nameChanged = editedName.trim().isNotEmpty() && editedName.trim() != gym.name

    val categories = listOf(
        null to "Todos",
        "FREE_WEIGHT" to "Peso Libre",
        "CABLES" to "Poleas",
        "ATTACHMENTS" to "Agarres",
        "MACHINES" to "Máquinas",
        "CALISTHENICS" to "Calistenia"
    )
    val filtered = if (selectedCategory == null) {
        allEquipment
    } else {
        allEquipment.filter { it.category == selectedCategory }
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
            // Top Bar
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BeastCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            containerColor = ObsidianBlack,
                            onClick = {
                                if (nameChanged) onSaveGymName(editedName.trim())
                                onDismiss()
                            }
                        )
                        Column {
                            Text(
                                text = "Configurar gimnasio",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${gym.availableEquipment.size} de ${allEquipment.size} implementos activos",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (!isActiveGym) {
                        OutlinedButton(
                            onClick = onSetActiveGym,
                            border = BorderStroke(1.dp, BeastOrange),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = "Usar activo",
                                style = MaterialTheme.typography.labelMedium,
                                color = BeastOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BeastOrange.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BeastOrange.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "ACTIVO",
                                style = MaterialTheme.typography.labelSmall,
                                color = BeastOrange,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Editable Gym Name Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Nombre del gimnasio") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BeastOrange,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    if (nameChanged) {
                        Button(
                            onClick = { onSaveGymName(editedName.trim()) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BeastOrange,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Guardar nombre",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Category Filter Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { (key, label) ->
                        val selected = selectedCategory == key
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(key) },
                            shape = RoundedCornerShape(10.dp),
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BeastOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = SurfaceCard,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }

                // 2-Column 1:1 Visual Equipment Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val active = item.id in gym.availableEquipment
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCard,
                            border = BorderStroke(
                                if (active) 1.5.dp else 1.dp,
                                if (active) BeastOrange else SubtleBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clickable { onToggleItem(item.id) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                BeastDrawableImage(
                                    drawableName = item.drawable,
                                    contentDescription = item.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to ObsidianBlack.copy(alpha = if (active) 0.08f else 0.55f),
                                                0.55f to ObsidianBlack.copy(alpha = 0.62f),
                                                1.0f to ObsidianBlack.copy(alpha = 0.94f)
                                            )
                                        )
                                )

                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Disponible",
                                        tint = BeastOrange,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(22.dp)
                                    )
                                }

                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) TextPrimary else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
