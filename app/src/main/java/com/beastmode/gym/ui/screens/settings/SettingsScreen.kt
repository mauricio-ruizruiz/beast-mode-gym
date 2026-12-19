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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.BuildConfig
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.ui.components.BeastNumericFieldBox
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
import com.beastmode.gym.ui.theme.SuccessGreen
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.SurfaceElevated
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary
import com.beastmode.gym.ui.util.BeastDrawableImage

private enum class SettingsNumTarget {
    BODY_WEIGHT,
    KG_INCREMENT,
    LBS_INCREMENT,
    DEFAULT_REST
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val context = LocalContext.current

    var showEquipmentSheet by remember { mutableStateOf(false) }
    var showNewGymDialog by remember { mutableStateOf(false) }
    var activeKeypadTarget by remember { mutableStateOf<SettingsNumTarget?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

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

    // Custom Numeric Keypad for numeric settings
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

    // Visual 1:1 Equipment Catalog Grid Sheet for the Active Gym
    if (showEquipmentSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEquipmentSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceCard,
            contentColor = TextPrimary
        ) {
            GymEquipmentVisualGridModal(
                gymName = settings?.activeGymName ?: "Mi Gimnasio",
                items = state.equipmentCatalog,
                selectedCategory = state.selectedEquipmentCategory,
                onSelectCategory = { viewModel.selectEquipmentCategory(it) },
                onToggleItem = { viewModel.toggleEquipmentInActiveGym(it) }
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AJUSTES",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Gimnasio, rotación, unidades, descanso y respaldos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // 1. Gimnasios y Equipo Disponible (1:1 visual preview + full grid button)
        item {
            SettingsCardSection(title = "GIMNASIOS Y EQUIPO DISPONIBLE") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.gyms.forEach { gym ->
                        val selected = gym.id == settings?.activeGymId
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectActiveGym(gym.id) },
                            label = { Text("${gym.name} (${gym.availableEquipment.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BeastOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = SurfaceElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showNewGymDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = BeastAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Nuevo Gym") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceElevated,
                            labelColor = BeastAmber
                        )
                    )
                }

                // 1:1 Horizontal Visual Preview of equipment in active gym
                val availableItems = state.equipmentCatalog.filter { it.isAvailableInActiveGym }
                if (availableItems.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableItems.take(10), key = { it.id }) { item ->
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showEquipmentSheet = true }
                            ) {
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
                                                colors = listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.85f))
                                            )
                                        )
                                )
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { showEquipmentSheet = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BeastOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONFIGURAR EQUIPO 1:1 (${availableItems.size}/${state.equipmentCatalog.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // 2. Rotación Semanal
        item {
            SettingsCardSection(title = "ROTACIÓN SEMANAL (PATRÓN)") {
                Text(
                    text = "Define tu cadencia entrenamiento-descanso para PPLUL:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("3-1-2-1", "5-2", "2-1-2-2", "3-1-3").forEach { pattern ->
                        val selected = settings?.weeklyPattern == pattern
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateWeeklyPattern(pattern) },
                            label = { Text(pattern) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BeastOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = SurfaceElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Unidades y Carga
        if (settings != null) {
            item {
                SettingsCardSection(title = "UNIDADES Y CARGA") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unidad principal", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("KG", "LBS").forEach { u ->
                                FilterChip(
                                    selected = settings.preferredUnit == u,
                                    onClick = { viewModel.updatePreferredUnit(u) },
                                    label = { Text(u, fontWeight = FontWeight.Bold) },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Peso corporal", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            BeastNumericFieldBox(
                                valueText = formatNumericDisplay(settings.bodyWeight),
                                suffix = settings.preferredUnit.lowercase(),
                                onClick = { activeKeypadTarget = SettingsNumTarget.BODY_WEIGHT },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Salto KG", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            BeastNumericFieldBox(
                                valueText = formatNumericDisplay(settings.kgIncrement),
                                suffix = "kg",
                                onClick = { activeKeypadTarget = SettingsNumTarget.KG_INCREMENT },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Salto LBS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            BeastNumericFieldBox(
                                valueText = formatNumericDisplay(settings.lbsIncrement),
                                suffix = "lbs",
                                onClick = { activeKeypadTarget = SettingsNumTarget.LBS_INCREMENT },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Cambio rápido KG / LBS por ejercicio",
                        subtitle = "Muestra botón de unidad en la pantalla de serie",
                        checked = settings.quickExerciseUnitSwitch,
                        onCheckedChange = { viewModel.updateQuickUnitSwitch(it) }
                    )
                    SettingsSwitchRow(
                        title = "Mostrar indicador RIR objetivo",
                        subtitle = "Muestra y permite ajustar RIR en cada ejercicio",
                        checked = settings.showRir,
                        onCheckedChange = { viewModel.updateShowRir(it) }
                    )
                }
            }

            // 4. Tiempos de Descanso
            item {
                SettingsCardSection(title = "TIEMPOS DE DESCANSO") {
                    SettingsSwitchRow(
                        title = "Auto-iniciar descanso al completar serie",
                        subtitle = "Arranca el cronómetro automáticamente al marcar OK",
                        checked = settings.autoStartRest,
                        onCheckedChange = { viewModel.updateAutoStartRest(it) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Descanso base predeterminado",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        BeastNumericFieldBox(
                            valueText = "${settings.defaultRestSeconds}",
                            suffix = "seg",
                            onClick = { activeKeypadTarget = SettingsNumTarget.DEFAULT_REST },
                            modifier = Modifier.width(110.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(60, 90, 120, 180).forEach { sec ->
                            FilterChip(
                                selected = settings.defaultRestSeconds == sec,
                                onClick = { viewModel.updateDefaultRestSeconds(sec) },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeastOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Vibración y Sonidos + 6. Pantalla y Reposo
            item {
                SettingsCardSection(title = "VIBRACIÓN, SONIDOS Y PANTALLA") {
                    SettingsSwitchRow(
                        title = "Vibración háptica",
                        subtitle = "Pulsos táctiles en teclado Beast, series y fin de descanso",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { viewModel.updateHapticFeedback(it) }
                    )
                    SettingsSwitchRow(
                        title = "Sonido al finalizar descanso",
                        subtitle = "Tono corto de alerta al terminar la cuenta regresiva",
                        checked = settings.soundEffects,
                        onCheckedChange = { viewModel.updateSoundEffects(it) }
                    )
                    HorizontalDivider(color = SubtleBorder)
                    SettingsSwitchRow(
                        title = "Mantener pantalla encendida",
                        subtitle = "Evita bloqueo durante sesiones activas",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { viewModel.updateKeepScreenOn(it) }
                    )

                    if (settings.keepScreenOn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "WHILE_TRAINING" to "Toda la sesión",
                                "DIM_AFTER_REST" to "Solo en descanso"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = settings.sleepBehavior == key,
                                    onClick = { viewModel.updateSleepBehavior(key) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BeastOrange,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = SurfaceElevated,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Respaldos y Datos
        item {
            SettingsCardSection(title = "RESPALDOS Y DATOS LOCALES") {
                Text(
                    text = "Exporta o restaura tus rutinas, gimnasios e historial en un archivo JSON local.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.requestExportBackup() },
                        border = BorderStroke(1.dp, BeastOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = BeastOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar JSON", color = BeastOrange, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar JSON", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 8. Hidden Developer Section strictly isolated by BuildConfig.DEBUG
        if (BuildConfig.DEBUG) {
            item {
                SettingsCardSection(title = "DEVELOPER · DATOS DE PRUEBA (DEBUG ONLY)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = BeastAmber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Simulación de 1 mes PPLUL",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${state.devSampleCount} sesiones históricas de prueba activas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = state.devSampleCount > 0,
                            onCheckedChange = { enable -> viewModel.toggleDevSampleData(enable) },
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

@Composable
private fun SettingsCardSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = BeastAmber
            )
            content()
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
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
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
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = BeastOrange,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated
            )
        )
    }
}

@Composable
private fun GymEquipmentVisualGridModal(
    gymName: String,
    items: List<EquipmentItemModel>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    onToggleItem: (String) -> Unit
) {
    val categories = listOf(
        null to "Todos",
        "FREE_WEIGHT" to "Peso Libre",
        "CABLES" to "Poleas",
        "ATTACHMENTS" to "Agarres",
        "MACHINES" to "Máquinas",
        "CALISTHENICS" to "Calistenia"
    )
    val filtered = if (selectedCategory == null) {
        items
    } else {
        items.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(560.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "EQUIPO EN ${gymName.uppercase()}",
            style = MaterialTheme.typography.titleMedium,
            color = BeastAmber,
            fontWeight = FontWeight.Black
        )
        Text(
            text = "Toca cada implemento (1:1) para activar o desactivar disponibilidad:",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { (key, label) ->
                val selected = selectedCategory == key
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeastOrange,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = SurfaceElevated,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { item ->
                val active = item.isAvailableInActiveGym
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) SuccessGreen else SubtleBorder),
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
                                        0.0f to ObsidianBlack.copy(alpha = if (active) 0.1f else 0.55f),
                                        0.55f to Color(0xCC121214),
                                        1.0f to ObsidianBlack.copy(alpha = 0.96f)
                                    )
                                )
                        )

                        if (active) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Disponible",
                                tint = SuccessGreen,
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
