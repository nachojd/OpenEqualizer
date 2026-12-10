package com.openequalizer.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.openequalizer.app.audio.EqualizerController
import com.openequalizer.app.audio.EqualizerService
import com.openequalizer.app.dsp.EqMath
import com.openequalizer.app.model.OutputRoute
import com.openequalizer.app.ui.components.FrequencyCurveCanvas
import com.openequalizer.app.ui.components.HorizontalBandRow
import com.openequalizer.app.ui.theme.OpenEqualizerTheme
import com.openequalizer.app.ui.theme.StudioColors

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
    val state by EqualizerController.state.collectAsState()

    val routeIcon = when (state.currentRoute) {
        OutputRoute.BLUETOOTH -> Icons.Default.BluetoothAudio
        OutputRoute.HEADPHONES -> Icons.Default.Headphones
        OutputRoute.SPEAKER -> Icons.Default.Speaker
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Minimal Header: Title + Output + Reset + Power
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OpenEqualizer",
                        color = StudioColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = routeIcon,
                            contentDescription = null,
                            tint = if (state.enabled) StudioColors.Cyan else StudioColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = state.currentDeviceName,
                            color = StudioColors.TextMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reset button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StudioColors.Surface)
                            .border(1.dp, StudioColors.Border, CircleShape)
                            .clickable {
                                EqualizerController.updateState {
                                    it.copy(
                                        bandsDb = List(EqMath.BAND_COUNT) { 0f },
                                        preampDb = 0f
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Resetear a 0 dB",
                            tint = StudioColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Power toggle
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.enabled) StudioColors.Cyan.copy(alpha = 0.16f)
                                else StudioColors.Surface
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
                            contentDescription = "Activar o pausar",
                            tint = if (state.enabled) StudioColors.Cyan else StudioColors.TextMuted,
                            modifier = Modifier.size(20.dp)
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

            // Live EQ Curve
            FrequencyCurveCanvas(
                bandsDb = state.bandsDb,
                enabled = state.enabled
            )

            // 10 Clean Horizontal Bands (31 Hz -> 16 kHz)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                EqMath.BAND_LABELS.forEachIndexed { index, label ->
                    HorizontalBandRow(
                        label = label,
                        valueDb = state.bandsDb.getOrElse(index) { 0f },
                        enabled = state.enabled,
                        onValueChange = { newDb ->
                            EqualizerController.updateState { current ->
                                val updated = current.bandsDb.toMutableList()
                                updated[index] = newDb
                                current.copy(bandsDb = updated)
                            }
                        },
                        onReset = {
                            EqualizerController.updateState { current ->
                                val updated = current.bandsDb.toMutableList()
                                updated[index] = 0f
                                current.copy(bandsDb = updated)
                            }
                        }
                    )
                }
            }

            // Minimal Master Controls: Preamp + Anti-Distortion Headroom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalBandRow(
                    label = "Gain",
                    valueDb = state.preampDb,
                    minDb = EqMath.MIN_PREAMP_DB,
                    maxDb = EqMath.MAX_PREAMP_DB,
                    enabled = state.enabled,
                    accentColor = StudioColors.Amber,
                    onValueChange = { newDb ->
                        EqualizerController.updateState { it.copy(preampDb = newDb) }
                    },
                    onReset = {
                        EqualizerController.updateState { it.copy(preampDb = 0f) }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-distorsión automático",
                            color = StudioColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Compensa ganancia al subir bandas para evitar saturación",
                            color = StudioColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.autoHeadroom,
                        onCheckedChange = { checked ->
                            EqualizerController.updateState { it.copy(autoHeadroom = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioColors.Background,
                            checkedTrackColor = StudioColors.Cyan
                        )
                    )
                }
            }
        }
    }
}
