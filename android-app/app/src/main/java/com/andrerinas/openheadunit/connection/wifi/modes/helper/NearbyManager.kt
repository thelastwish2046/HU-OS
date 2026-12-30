package com.andrerinas.openheadunit.connection.wifi.modes.helper

import android.content.Context
import com.andrerinas.openheadunit.connection.ConnectionAdmission
import kotlinx.coroutines.CoroutineScope
import java.net.Socket

/**
 * Lightweight stub: Google Play Services Nearby was removed in Headunit Lite.
 * Native Wireless Android Auto (Wi-Fi Direct / Hotspot) and USB are used instead.
 */
class NearbyManager(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") scope: CoroutineScope,
    @Suppress("UNUSED_PARAMETER") onConnected: suspend (Socket, ConnectionAdmission) -> Unit,
) {
    fun start() {}
    fun stop() {}
    fun resumeDiscoveryIfIdle() {}
    fun connectToEndpoint(@Suppress("UNUSED_PARAMETER") endpointId: String) {}
    fun restartForSettings(@Suppress("UNUSED_PARAMETER") deadlineMs: Long) {}
}
