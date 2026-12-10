package com.openequalizer.app.model

enum class OutputRoute(val label: String) {
    BLUETOOTH("Bluetooth"),
    HEADPHONES("Auriculares"),
    SPEAKER("Altavoz")
}

data class EqState(
    val enabled: Boolean = true,
    val bandsDb: List<Float> = List(10) { 0f },
    val preampDb: Float = 0f,
    val autoHeadroom: Boolean = true,
    val currentRoute: OutputRoute = OutputRoute.SPEAKER,
    val currentDeviceName: String = "Altavoz",
    val attachedSessionsCount: Int = 0,
    val dspError: String? = null
)
