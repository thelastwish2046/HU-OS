package com.andrerinas.openheadunit.connection.wifi.scan

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Lightweight no-op scan control (Shizuku/root background scan throttling removed in Headunit Lite).
 */
object WifiScanControl {
    enum class State { IDLE, WORKING, ACTIVE, RECOVERY }

    private val _state = MutableStateFlow(State.IDLE)
    val state: StateFlow<State> = _state

    fun initialize(@Suppress("UNUSED_PARAMETER") context: Context) {}
    fun reloadSettings() {}
    fun session(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") session: Any?,
        @Suppress("UNUSED_PARAMETER") isHotspot: Boolean,
    ) {}
    fun end(@Suppress("UNUSED_PARAMETER") context: Context) {}
}

object ScanControlPolicy {
    fun wirelessTransport(live: Boolean, isWireless: Boolean, isLoopback: Boolean): Boolean =
        live && isWireless && !isLoopback
}

object ScanSourceProbe {
    data class Observed(
        val networkLocationEnabled: Boolean? = null,
        val wifiScanAlwaysAvailable: Boolean? = null,
    )

    fun read(@Suppress("UNUSED_PARAMETER") context: Context): Observed = Observed()
}
