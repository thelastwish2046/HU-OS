package com.andrerinas.openheadunit.utils

import android.content.Context

/**
 * Lightweight no-op WiFi stack recovery (root/libsu removed in Headunit Lite).
 */
object WifiStackRecovery {
    suspend fun availableRoute(): OemAppManager.ExecutionBackend = OemAppManager.ExecutionBackend.NONE
    suspend fun requestRoot(): Boolean = false
    suspend fun verifyAdb(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false
    suspend fun restartWifi(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") reason: String,
        @Suppress("UNUSED_PARAMETER") automatic: Boolean = false,
    ): Pair<Boolean, String> = false to "disabled in lite build"
}
