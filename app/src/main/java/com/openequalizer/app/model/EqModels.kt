package com.openequalizer.app.model

enum class OutputRoute(val label: String) {
    BLUETOOTH("Bluetooth"),
    HEADPHONES("Auriculares"),
    SPEAKER("Altavoz")
}

data class EqPreset(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val bandsDb: List<Float>,
    val bassBoost: Float,
    val clarity: Float,
    val dynamicBoost: Float,
    val preampDb: Float = 0f
)

data class EqState(
    val enabled: Boolean = true,
    val bandsDb: List<Float> = List(10) { 0f },
    val bassBoost: Float = 0.35f,
    val clarity: Float = 0.30f,
    val dynamicBoost: Float = 0.40f,
    val preampDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val activePresetId: String = "fxsound_classic",
    val autoSwitchByDevice: Boolean = true,
    val routePresets: Map<OutputRoute, String> = mapOf(
        OutputRoute.BLUETOOTH to "auto_bluetooth",
        OutputRoute.HEADPHONES to "headphones_studio",
        OutputRoute.SPEAKER to "fxsound_classic"
    ),
    val currentRoute: OutputRoute = OutputRoute.SPEAKER,
    val currentDeviceName: String = "Altavoz del teléfono",
    val attachedSessionsCount: Int = 0,
    val dspError: String? = null
)
