package com.andrerinas.openheadunit.utils

/**
 * Lightweight no-op SUExecutor (Shizuku and libsu removed in Headunit Lite).
 */
class SUExecutor {
    fun register() {}
    fun unregister() {}
    fun checkPermissionOnBoot() {}
    fun checkPermission(): Boolean = false
    fun setProp(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") value: String): Boolean = false
    fun execShell(@Suppress("UNUSED_PARAMETER") cmd: String, @Suppress("UNUSED_PARAMETER") asRootUser: Boolean = false): Int = -1
}
