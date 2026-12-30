package com.andrerinas.openheadunit.utils

import android.content.Context
import android.content.pm.PackageManager

/**
 * Lightweight OEM package inspector without root/libsu dependencies.
 */
object OemAppManager {

    enum class ExecutionBackend { ROOT, ADB, NONE }

    suspend fun checkAvailableBackend(): ExecutionBackend = ExecutionBackend.NONE

    fun isPackageEnabled(context: Context, packageName: String): Boolean {
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            info.enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun runAutoKillIfEnabled(@Suppress("UNUSED_PARAMETER") context: Context) {
        // Disabled in Headunit Lite (no root shell overhead)
    }

    suspend fun executeCommand(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") command: String,
    ): Pair<Int, String> = -1 to "disabled"
}
