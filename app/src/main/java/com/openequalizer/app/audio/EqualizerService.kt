package com.openequalizer.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.openequalizer.app.MainActivity
import com.openequalizer.app.R
import com.openequalizer.app.data.PresetRepository
import com.openequalizer.app.dsp.DynamicsDspEngine
import com.openequalizer.app.model.EqPreset
import com.openequalizer.app.model.EqState
import com.openequalizer.app.model.OutputRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object EqualizerController {
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private val _presets = MutableStateFlow<List<EqPreset>>(emptyList())
    val presets: StateFlow<List<EqPreset>> = _presets.asStateFlow()

    private var repo: PresetRepository? = null
    private var engine: DynamicsDspEngine? = null
    private var onStateChanged: ((EqState) -> Unit)? = null

    fun attachService(
        context: Context,
        dspEngine: DynamicsDspEngine,
        notificationCallback: (EqState) -> Unit
    ) {
        val repository = repo ?: PresetRepository(context.applicationContext).also { repo = it }
        engine = dspEngine
        onStateChanged = notificationCallback
        _presets.value = repository.getAllPresets()
        val loaded = repository.loadState()
        _state.value = loaded
        dspEngine.applyState(loaded)
        syncMeta()
    }

    fun initIfNeeded(context: Context) {
        if (repo == null) {
            val repository = PresetRepository(context.applicationContext)
            repo = repository
            _presets.value = repository.getAllPresets()
            _state.value = repository.loadState()
        }
    }

    fun updateState(transform: (EqState) -> EqState) {
        val next = transform(_state.value)
        _state.value = next
        repo?.saveState(next)
        engine?.applyState(next)
        syncMeta()
        onStateChanged?.invoke(_state.value)
    }

    fun applyPreset(preset: EqPreset) {
        updateState { current ->
            current.copy(
                bandsDb = preset.bandsDb,
                bassBoost = preset.bassBoost,
                clarity = preset.clarity,
                dynamicBoost = preset.dynamicBoost,
                preampDb = preset.preampDb,
                activePresetId = preset.id
            )
        }
    }

    fun saveCustomPreset(name: String) {
        val repository = repo ?: return
        val current = _state.value
        val id = "custom_${System.currentTimeMillis()}"
        val preset = EqPreset(
            id = id,
            name = name.trim(),
            isBuiltIn = false,
            bandsDb = current.bandsDb,
            bassBoost = current.bassBoost,
            clarity = current.clarity,
            dynamicBoost = current.dynamicBoost,
            preampDb = current.preampDb
        )
        repository.saveCustomPreset(preset)
        _presets.value = repository.getAllPresets()
        updateState { it.copy(activePresetId = id) }
    }

    fun deleteCustomPreset(id: String) {
        val repository = repo ?: return
        repository.deleteCustomPreset(id)
        _presets.value = repository.getAllPresets()
        if (_state.value.activePresetId == id) {
            _presets.value.firstOrNull()?.let { applyPreset(it) }
        }
    }

    fun onOutputDeviceChanged(route: OutputRoute, deviceName: String) {
        val current = _state.value
        if (current.currentRoute == route && current.currentDeviceName == deviceName) return

        var next = current.copy(
            currentRoute = route,
            currentDeviceName = deviceName
        )

        if (current.autoSwitchByDevice && current.currentRoute != route) {
            val targetPresetId = current.routePresets[route]
            val targetPreset = _presets.value.find { it.id == targetPresetId }
            if (targetPreset != null) {
                next = next.copy(
                    bandsDb = targetPreset.bandsDb,
                    bassBoost = targetPreset.bassBoost,
                    clarity = targetPreset.clarity,
                    dynamicBoost = targetPreset.dynamicBoost,
                    preampDb = targetPreset.preampDb,
                    activePresetId = targetPreset.id
                )
            }
        }

        _state.value = next
        repo?.saveState(next)
        engine?.applyState(next)
        syncMeta()
        onStateChanged?.invoke(_state.value)
    }

    fun onAudioSessionOpened(sessionId: Int) {
        engine?.addSession(sessionId, _state.value)
        syncMeta()
    }

    fun onAudioSessionClosed(sessionId: Int) {
        engine?.removeSession(sessionId)
        syncMeta()
    }

    fun detachService() {
        onStateChanged = null
        engine = null
    }

    private fun syncMeta() {
        val dsp = engine ?: return
        _state.value = _state.value.copy(
            attachedSessionsCount = dsp.attachedSessionCount(),
            dspError = dsp.lastError
        )
    }
}

class EqualizerService : Service() {

    private lateinit var dspEngine: DynamicsDspEngine
    private lateinit var audioManager: AudioManager

    private val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val sessionId = intent?.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1) ?: -1
            if (sessionId < 0) return
            when (intent?.action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    EqualizerController.onAudioSessionOpened(sessionId)
                }
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    EqualizerController.onAudioSessionClosed(sessionId)
                }
            }
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            detectCurrentOutput()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            detectCurrentOutput()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        dspEngine = DynamicsDspEngine()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        EqualizerController.attachService(this, dspEngine) { state ->
            updateNotification(state)
        }

        startForeground(NOTIFICATION_ID, buildNotification(EqualizerController.state.value))

        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(sessionReceiver, filter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(sessionReceiver, filter)
        }

        audioManager.registerAudioDeviceCallback(deviceCallback, null)
        detectCurrentOutput()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_EQ -> {
                EqualizerController.updateState { it.copy(enabled = !it.enabled) }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(sessionReceiver) }
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
        dspEngine.releaseAll()
        EqualizerController.detachService()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun detectCurrentOutput() {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val bt = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        if (bt != null) {
            val name = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            EqualizerController.onOutputDeviceChanged(OutputRoute.BLUETOOTH, name)
            return
        }

        val wired = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        if (wired != null) {
            val name = wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Auriculares"
            EqualizerController.onOutputDeviceChanged(OutputRoute.HEADPHONES, name)
            return
        }

        EqualizerController.onOutputDeviceChanged(OutputRoute.SPEAKER, "Altavoz del teléfono")
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "OpenEqualizer DSP",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantiene el ecualizador de 10 bandas activo en segundo plano"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification(state: EqState) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: EqState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, EqualizerService::class.java).apply { action = ACTION_TOGGLE_EQ },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val presetName = EqualizerController.presets.value
            .find { it.id == state.activePresetId }?.name ?: "Personalizado"
        val statusText = if (state.enabled) {
            "Activo • $presetName (${state.currentDeviceName})"
        } else {
            "En pausa • Toca para reactivar"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("OpenEqualizer")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(
                0,
                if (state.enabled) "Pausar" else "Activar",
                toggleIntent
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "open_equalizer_dsp"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE_EQ = "com.openequalizer.app.TOGGLE_EQ"

        fun start(context: Context) {
            val intent = Intent(context, EqualizerService::class.java)
            context.startForegroundService(intent)
        }
    }
}
