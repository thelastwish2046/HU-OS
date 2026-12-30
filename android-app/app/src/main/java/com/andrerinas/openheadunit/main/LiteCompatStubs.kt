package com.andrerinas.openheadunit.main

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.andrerinas.openheadunit.utils.Settings

/**
 * Lightweight compatibility stubs for features stripped out in Headunit Lite
 * (FloatingButtonService, multi-tab SettingsActivity, AppLauncher, notices).
 */
object FloatingButtonManager {
    fun update(@Suppress("UNUSED_PARAMETER") context: Context) {}
    fun removeOverlay(@Suppress("UNUSED_PARAMETER") context: Context) {}
    fun onAppForegroundChanged(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") isForeground: Boolean) {}
}

class SettingsActivity {
    companion object {
        @Volatile var isForeground: Boolean = false
        @Volatile var isVisible: Boolean = false
        const val EXTRA_SEARCH_QUERY = "search_query"
        fun onMainScreenResumed() {
            isForeground = false
            isVisible = false
        }
    }
}

object AppLauncher {
    fun launch(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") target: FavoriteTarget): Boolean = false
}

object RenameNotice {
    fun dismiss() {}
    fun maybeShow(@Suppress("UNUSED_PARAMETER") activity: Activity, @Suppress("UNUSED_PARAMETER") settings: Settings) {}
    fun isShowing(): Boolean = false
}

object Aa174Notice {
    fun dismiss() {}
    fun maybeShow(@Suppress("UNUSED_PARAMETER") activity: Activity, @Suppress("UNUSED_PARAMETER") settings: Settings) {}
    fun isShowing(): Boolean = false
}

object AutoStartOfferPolicy {
    const val OFFER_TIMEOUT_MS = 15_000L
    fun offers(
        @Suppress("UNUSED_PARAMETER") phonesPaired: Int,
        @Suppress("UNUSED_PARAMETER") connectedMac: String,
        @Suppress("UNUSED_PARAMETER") answeredMacs: Set<String>,
        @Suppress("UNUSED_PARAMETER") autoStartConfigured: Boolean,
    ): Boolean = false
}

class QuickSettingsFragment : DialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        dismissAllowingStateLoss()
        return null
    }

    companion object {
        const val ACTION_SETTINGS_CHANGED = "com.andrerinas.openheadunit.ACTION_QUICK_SETTINGS_CHANGED"
        const val EXTRA_NEEDS_VIEW_RECREATE = "needs_view_recreate"
        const val EXTRA_NEEDS_AUDIO_RESTART = "needs_audio_restart"
        const val EXTRA_SENSOR_REFRESH = "sensor_refresh"
        const val EXTRA_APPLY_FULLSCREEN = "apply_fullscreen"
    }
}
