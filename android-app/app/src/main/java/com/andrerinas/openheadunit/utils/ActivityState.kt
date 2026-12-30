package com.andrerinas.openheadunit.utils

import android.app.Activity
import android.os.Build
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner

object ActivityState {

    @Volatile
    internal var hasIsDestroyed = true

    fun isGone(activity: Activity): Boolean = isGone(
        activity.isFinishing,
        Build.VERSION.SDK_INT,
        { activity.isDestroyed },
        { (activity as? LifecycleOwner)?.lifecycle?.currentState },
    )

    fun release(@Suppress("UNUSED_PARAMETER") activity: Activity, @Suppress("UNUSED_PARAMETER") view: View?) {
        // No-op in Headunit Lite (Glide removed)
    }

    internal fun isGone(
        finishing: Boolean,
        sdkInt: Int,
        isDestroyed: () -> Boolean,
        lifecycleState: () -> Lifecycle.State?,
    ): Boolean {
        if (finishing) return true
        val fromLifecycle = { lifecycleState() == Lifecycle.State.DESTROYED }
        if (sdkInt < Build.VERSION_CODES.JELLY_BEAN_MR1) return fromLifecycle()
        return orFallback(isDestroyed, fromLifecycle)
    }

    internal fun <T> orFallback(call: () -> T, fallback: () -> T): T {
        if (hasIsDestroyed) {
            try {
                return call()
            } catch (_: NoSuchMethodError) {
                hasIsDestroyed = false
            }
        }
        return fallback()
    }
}
