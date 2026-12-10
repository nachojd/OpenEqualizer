package com.openequalizer.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.openequalizer.app.audio.EqualizerController
import com.openequalizer.app.audio.EqualizerService
import com.openequalizer.app.dsp.EqMath
import com.openequalizer.app.model.EqPreset
import com.openequalizer.app.model.OutputRoute
import com.openequalizer.app.ui.components.FrequencyCurveCanvas
import com.openequalizer.app.ui.components.StudioMacroSlider
import com.openequalizer.app.ui.components.VerticalBandFader
import com.openequalizer.app.ui.theme.OpenEqualizerTheme
import com.openequalizer.app.ui.theme.StudioColors
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        EqualizerService.start(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        EqualizerController.initIfNeeded(this)
        startEqServiceWithPermissionCheck()

        setContent {
            OpenEqualizerTheme {
                OpenEqualizerScreen()
            }
        }
    }

    private fun startEqServiceWithPermissionCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        EqualizerService.start(this)
    }
}

@Composable
fun OpenEqualizerScreen() {
    val context = LocalContext.current
    val state by EqualizerController.state.collectAsState()
    val presets by EqualizerController.presets.collectAsState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    val effectiveGains = remember(
        state.bandsDb,
        state.bassBoost,
        state.clarity,
        state.preampDb
    ) {
        EqMath.computeEffectiveBandGains(
            bandsDb = state.bandsDb,
            bassBoost = state.bassBoost,
            clarity = state.clarity,
            preampDb = state.preampDb
        )
    }

    Scaffold(
        containerColor = StudioColors.Background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Power Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioColors.SurfaceElevated)
                            .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (state.enabled) StudioColors.Cyan else StudioColors.TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "OpenEqualizer",
                            color = StudioColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.enabled) {
                                "DSP Activo • ${state.attachedSessionsCount.coerceAtLeast(1)} sesión(es)"
                            } else {
                                "DSP en pausa"
                            },
                            color = if (state.enabled) StudioColors.Emerald else StudioColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.enabled) StudioColors.Cyan.copy(alpha = 0.16f)
                            else StudioColors.SurfaceElevated
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (state.enabled) StudioColors.Cyan else StudioColors.Border,
                            shape = CircleShape
                        )
                        .clickable {
                            EqualizerController.updateState { it.copy(enabled = !it.enabled) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = "Activar o pausar ecualizador",
                        tint = if (state.enabled) StudioColors.Cyan else StudioColors.TextMuted
                    )
                }
            }

            // Current Output Device Badge
            val routeIcon = when (state.currentRoute) {
                OutputRoute.BLUETOOTH -> Icons.Default.BluetoothAudio
                OutputRoute.HEADPHONES -> Icons.Default.Headphones
                OutputRoute.SPEAKER -> Icons.Default.Speaker
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = routeIcon,
                        contentDescription = null,
                        tint = StudioColors.Cyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Salida: ${state.currentDeviceName}",
                            color = StudioColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.autoSwitchByDevice) {
                                "Perfil automático por dispositivo activado"
                            } else {
                                "Perfil manual"
                            },
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            state.dspError?.let { err ->
                Text(
                    text = err,
                    color = StudioColors.Rose,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioColors.Rose.copy(alpha = 0.12f))
                        .padding(10.dp)
                )
            }

            // Presets Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRESETS",
                        color = StudioColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSaveDialog = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = StudioColors.Cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Guardar actual",
                            color = StudioColors.Cyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = state.activePresetId == preset.id
                        FilterChip(
                            selected = selected,
                            onClick = { EqualizerController.applyPreset(preset) },
                            label = {
                                Text(
                                    text = preset.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (!preset.isBuiltIn) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Eliminar preset",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                EqualizerController.deleteCustomPreset(preset.id)
                                            }
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StudioColors.Surface,
                                labelColor = StudioColors.TextMuted,
                                selectedContainerColor = StudioColors.Cyan.copy(alpha = 0.18f),
                                selectedLabelColor = StudioColors.Cyan
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = StudioColors.Border,
                                selectedBorderColor = StudioColors.Cyan
                            )
                        )
                    }
                }
            }

            // 10-Band EQ + Curve Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ECUALIZADOR 10 BANDAS",
                        color = StudioColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                EqualizerController.updateState {
                                    it.copy(
                                        bandsDb = List(10) { 0f },
                                        activePresetId = "custom"
                                    )
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = StudioColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Plano",
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                FrequencyCurveCanvas(
                    effectiveGains = effectiveGains,
                    enabled = state.enabled
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EqMath.BAND_LABELS.forEachIndexed { index, label ->
                        VerticalBandFader(
                            label = label,
                            valueDb = state.bandsDb.getOrElse(index) { 0f },
                            enabled = state.enabled,
                            onValueChange = { newDb ->
                                EqualizerController.updateState { current ->
                                    val updated = current.bandsDb.toMutableList()
                                    updated[index] = newDb
                                    current.copy(
                                        bandsDb = updated,
                                        activePresetId = "custom"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // FxSound Studio Effects
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "EFECTOS ESTILO FXSOUND",
                    color = StudioColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                StudioMacroSlider(
                    title = "Bass Boost",
                    subtitle = "Subgraves profundos (31–125 Hz)",
                    valueText = "${(state.bassBoost * 100).roundToInt()}%",
                    value = state.bassBoost,
                    accentColor = StudioColors.Cyan,
                    onValueChange = { v ->
                        EqualizerController.updateState {
                            it.copy(bassBoost = v, activePresetId = "custom")
                        }
                    }
                )

                StudioMacroSlider(
                    title = "Clarity",
                    subtitle = "Brillo vocal y agudos definidos (2–16 kHz)",
                    valueText = "${(state.clarity * 100).roundToInt()}%",
                    value = state.clarity,
                    accentColor = StudioColors.Indigo,
                    onValueChange = { v ->
                        EqualizerController.updateState {
                            it.copy(clarity = v, activePresetId = "custom")
                        }
                    }
                )

                StudioMacroSlider(
                    title = "Dynamic Boost",
                    subtitle = "Compresor multibanda para más cuerpo y presencia",
                    valueText = "${(state.dynamicBoost * 100).roundToInt()}%",
                    value = state.dynamicBoost,
                    accentColor = StudioColors.Emerald,
                    onValueChange = { v ->
                        EqualizerController.updateState {
                            it.copy(dynamicBoost = v, activePresetId = "custom")
                        }
                    }
                )

                StudioMacroSlider(
                    title = "Preamp (Ganancia)",
                    subtitle = "Ajuste maestro antes del limitador",
                    valueText = "${if (state.preampDb > 0f) "+" else ""}${String.format("%.1f", state.preampDb)} dB",
                    value = state.preampDb,
                    valueRange = -12f..12f,
                    accentColor = StudioColors.Amber,
                    onValueChange = { v ->
                        EqualizerController.updateState {
                            it.copy(preampDb = v, activePresetId = "custom")
                        }
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Limitador Anti-Clip",
                            color = StudioColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Evita distorsión al subir graves o volumen",
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.limiterEnabled,
                        onCheckedChange = { checked ->
                            EqualizerController.updateState { it.copy(limiterEnabled = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioColors.Background,
                            checkedTrackColor = StudioColors.Cyan
                        )
                    )
                }
            }

            // Auto-profiles per output route + Xiaomi/HyperOS battery helper
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Perfiles por dispositivo",
                            color = StudioColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cambia el preset solo al conectar Bluetooth o auriculares",
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.autoSwitchByDevice,
                        onCheckedChange = { checked ->
                            EqualizerController.updateState { it.copy(autoSwitchByDevice = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioColors.Background,
                            checkedTrackColor = StudioColors.Cyan
                        )
                    )
                }

                if (state.autoSwitchByDevice && presets.isNotEmpty()) {
                    OutputRoute.entries.forEach { route ->
                        val assignedId = state.routePresets[route] ?: presets.first().id
                        val assignedName = presets.find { it.id == assignedId }?.name ?: presets.first().name
                        RoutePresetSelectorRow(
                            route = route,
                            presetName = assignedName,
                            onCycle = {
                                val idx = presets.indexOfFirst { it.id == assignedId }
                                val nextPreset: EqPreset = presets[(idx + 1) % presets.size]
                                EqualizerController.updateState { current ->
                                    val map = current.routePresets.toMutableMap()
                                    map[route] = nextPreset.id
                                    current.copy(routePresets = map)
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioColors.Background)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(10.dp))
                        .clickable {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            runCatching { context.startActivity(intent) }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            tint = StudioColors.Amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HyperOS / Batería: Permitir sin restricciones para que no se cierre en segundo plano",
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = StudioColors.Surface,
            title = { Text("Guardar preset", color = StudioColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    placeholder = { Text("Ej: Mi Auto Bluetooth") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPresetName.isNotBlank()) {
                            EqualizerController.saveCustomPreset(newPresetName)
                            newPresetName = ""
                            showSaveDialog = false
                        }
                    }
                ) {
                    Text("Guardar", color = StudioColors.Cyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancelar", color = StudioColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun RoutePresetSelectorRow(
    route: OutputRoute,
    presetName: String,
    onCycle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioColors.Background)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(10.dp))
            .clickable(onClick = onCycle)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = route.label,
            color = StudioColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "$presetName ↻",
            color = StudioColors.Cyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
