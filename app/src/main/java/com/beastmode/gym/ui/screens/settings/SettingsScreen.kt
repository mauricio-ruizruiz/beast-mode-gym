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
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beastmode.gym.BuildConfig
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.ui.components.BeastCircleIconButton
import com.beastmode.gym.ui.components.BeastNumericKeypadSheet
import com.beastmode.gym.ui.components.BeastTopBar
import com.beastmode.gym.ui.components.KeypadRequest
import com.beastmode.gym.ui.components.NumericKeypadMode
import com.beastmode.gym.ui.components.formatNumericDisplay
import com.beastmode.gym.ui.theme.BeastAmber
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SubtleBorder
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
    var showRenameGymDialog by remember { mutableStateOf(false) }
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

    if (showRenameGymDialog && settings != null) {
        var editedName by remember(settings.activeGymName) { mutableStateOf(settings.activeGymName) }
        AlertDialog(
            onDismissRequest = { showRenameGymDialog = false },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            title = { Text("Renombrar Gimnasio") },
            text = {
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
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameActiveGym(editedName)
                    showRenameGymDialog = false
                }) {
                    Text("Guardar", color = BeastOrange, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameGymDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Unified 64.dp Top Bar
        BeastTopBar(
            title = "AJUSTES",
            subtitle = "Gimnasio, rotación, unidades y respaldos"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Gimnasios (NO equipment thumbnails here; includes rename option + configure button)
            item {
                BorderlessSection(title = "GIMNASIOS") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings?.activeGymName ?: "Mi Gimnasio",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Black
                            )
                            val availableCount = state.equipmentCatalog.count { it.isAvailableInActiveGym }
                            Text(
                                text = "$availableCount de ${state.equipmentCatalog.size} implementos activos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeastCircleIconButton(
                                icon = Icons.Default.Edit,
                                contentDescription = "Editar nombre del gimnasio",
                                containerColor = SurfaceCard,
                                tint = BeastOrange,
                                onClick = { showRenameGymDialog = true }
                            )
                            BeastCircleIconButton(
                                icon = Icons.Default.Add,
                                contentDescription = "Crear nuevo gimnasio",
                                containerColor = SurfaceCard,
                                tint = TextPrimary,
                                onClick = { showNewGymDialog = true }
                            )
                        }
                    }

                    if (state.gyms.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.gyms.forEach { gym ->
                                val selected = gym.id == settings?.activeGymId
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectActiveGym(gym.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    label = { Text(gym.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BeastOrange,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = SurfaceCard,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }

                    val availableCount = state.equipmentCatalog.count { it.isAvailableInActiveGym }
                    Button(
                        onClick = { showEquipmentSheet = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BeastOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Configurar equipo ($availableCount/${state.equipmentCatalog.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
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
                            "3-1-2-1" to "3-1-2-1 (Descanso Jue/Dom)",
                            "2-1-3-1" to "2-1-3-1 (Descanso Mié/Dom)"
                        ).forEach { (pattern, label) ->
                            val selected = (settings?.weeklyPattern ?: "3-1-2-1") == pattern
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BeastOrange else SurfaceCard,
                                border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clickable { viewModel.updateWeeklyPattern(pattern) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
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
                    }
                }
            }

            // 3. Unidades y Carga (clean aligned rows, NO unit-switch/show-RIR toggles)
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
                                    val selected = settings.preferredUnit == u
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) BeastOrange else SurfaceCard,
                                        border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clickable { viewModel.updatePreferredUnit(u) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = u,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) ObsidianBlack else TextPrimary,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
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
                            title = "Auto-iniciar descanso al completar serie",
                            subtitle = "Arranca el temporizador al marcar serie completada",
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
                                val selected = settings.defaultRestSeconds == sec
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) BeastOrange else SurfaceCard,
                                    border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clickable { viewModel.updateDefaultRestSeconds(sec) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${sec}s",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) ObsidianBlack else TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Vibración, Sonidos y Pantalla
                item {
                    BorderlessSection(title = "VIBRACIÓN, SONIDOS Y PANTALLA") {
                        SettingsSwitchRow(
                            title = "Vibración háptica",
                            subtitle = "Pulsos táctiles en teclado, series y fin de descanso",
                            checked = settings.hapticFeedback,
                            onCheckedChange = { viewModel.updateHapticFeedback(it) }
                        )
                        SettingsSwitchRow(
                            title = "Sonido al finalizar descanso",
                            subtitle = "Alerta sonora corta al terminar la cuenta regresiva",
                            checked = settings.soundEffects,
                            onCheckedChange = { viewModel.updateSoundEffects(it) }
                        )
                        SettingsSwitchRow(
                            title = "Mantener pantalla encendida",
                            subtitle = "Evita suspensión durante sesiones activas",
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
                                    val selected = settings.sleepBehavior == key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) BeastOrange else SurfaceCard,
                                        border = BorderStroke(1.dp, if (selected) BeastOrange else SubtleBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clickable { viewModel.updateSleepBehavior(key) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) ObsidianBlack else TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Respaldos y Datos
            item {
                BorderlessSection(title = "RESPALDOS Y DATOS LOCALES") {
                    Text(
                        text = "Exporta o restaura tus rutinas, gimnasios e historial en formato JSON local.",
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
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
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
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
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
                                tint = BeastAmber
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Simulación de 1 mes PPLUL (Ciclos A/B)",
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
}

@Composable
private fun BorderlessSection(
    title: String,
    showBottomDivider: Boolean = true,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = BeastAmber,
            fontWeight = FontWeight.Black
        )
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
            .padding(vertical = 4.dp),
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
                color = BeastOrange,
                fontWeight = FontWeight.Black,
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
                    shape = RoundedCornerShape(10.dp),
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
                // Zero green: active items use BeastOrange border & checkmark
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) BeastOrange else SubtleBorder),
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
