package com.andrerinas.openheadunit.utils

import android.content.Context

/**
 * Lightweight no-op stubs replacing the old playstore/github flavor-specific VPN & nav-share shims.
 */
object VpnControl {
    fun isVpnAvailable(): Boolean = false
    fun isPrepared(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false
    fun startVpn(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") excludeSelf: Boolean = false) {}
    fun stopVpn(@Suppress("UNUSED_PARAMETER") context: Context) {}
}

object NavigationShareControl {
    fun isAvailable(): Boolean = false
}
