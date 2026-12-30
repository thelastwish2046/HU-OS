package com.andrerinas.openheadunit

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.UserManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.andrerinas.openheadunit.aap.AapNavigation
import com.andrerinas.openheadunit.connection.usb.UsbPermissionAsks
import com.andrerinas.openheadunit.main.BackgroundNotification
import com.andrerinas.openheadunit.ssl.ConscryptInitializer
import com.andrerinas.openheadunit.utils.AppLog
import com.andrerinas.openheadunit.utils.AppThemeManager
import com.andrerinas.openheadunit.utils.Settings

/**
 * Lean application bootstrap for Headunit Lite.
 * Drops MultiDex, AppDrawer package polling, Shizuku/root, and floating overlay bloat.
 */
class App : Application(), Application.ActivityLifecycleCallbacks {

    private var startedActivityCount = 0

    private val component: AppComponent by lazy {
        AppComponent(this)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        registerActivityLifecycleCallbacks(this)

        // Force sleek dark automotive aesthetic globally
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)

        try {
            UsbPermissionAsks.observeDetaches(this)
        } catch (e: Exception) {
            AppLog.w("App", "Failed to register the USB detach observer", e)
        }

        if (ConscryptInitializer.isNeededForTls12()) {
            ConscryptInitializer.initialize()
        }

        if (isUserUnlocked()) {
            initUnlockedOnce()
        } else {
            AppLog.init(null, this)
            ContextCompat.registerReceiver(
                this,
                userUnlockedReceiver,
                IntentFilter(Intent.ACTION_USER_UNLOCKED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val serviceChannel = NotificationChannel(defaultChannel, "HU OS Service", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Android Auto & Apple CarPlay background service"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(serviceChannel)

            val mediaChannel = NotificationChannel(BackgroundNotification.mediaChannel, "Media Playback", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(mediaChannel)

            AapNavigation.createNotificationChannel(this)

            val bootChannel = NotificationChannel(bootStartChannel, "Boot Auto-Start", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Headunit boot launch"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(bootChannel)
        }

        ContextCompat.registerReceiver(
            this,
            AapBroadcastReceiver(),
            AapBroadcastReceiver.filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun initUnlockedOnce() {
        if (unlockedInitDone) return
        unlockedInitDone = true

        val settings = Settings(this)
        AppLog.init(settings, this)

        Settings.syncAutoStartOnBootToDeviceStorage(this, settings.autoStartOnBoot)
        Settings.syncAutoStartOnUsbToDeviceStorage(this, settings.autoStartOnUsb)
        Settings.syncUsbConnectOnPlugInToDeviceStorage(this, settings.usbConnectOnPlugIn)
        Settings.syncUsbSelectedToDeviceStorage(this, settings.showsUsb())
        Settings.syncAutoStartOnWifiToDeviceStorage(this, settings.autoStartOnWifi)
        Settings.syncAutoStartWifiSsidToDeviceStorage(this, settings.autoStartWifiSsid)
        Settings.syncAutoStartBtMacsToDeviceStorage(this, settings.autoStartBluetoothDeviceMacs)
        Settings.syncUsbBlacklistToDeviceStorage(this, settings.usbBlacklist)

        AppThemeManager.reapply(this, settings)
    }

    private var unlockedInitDone = false

    private val userUnlockedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            initUnlockedOnce()
            try {
                unregisterReceiver(this)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    private fun isUserUnlocked(): Boolean {
        val userManager = getSystemService(Context.USER_SERVICE) as UserManager
        return userManager.isUserUnlocked
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {
        startedActivityCount++
        if (startedActivityCount == 1) hasStartedActivity = true
    }
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {
        startedActivityCount--
        if (startedActivityCount <= 0) {
            startedActivityCount = 0
            hasStartedActivity = false
        }
    }
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    companion object {
        const val defaultChannel = "headunit_service_v2"
        const val bootStartChannel = "headunit_boot_start"
        val appStartTime = SystemClock.elapsedRealtime()
        var appThemeManager: AppThemeManager? = null
        var isPiPActive = false

        @Volatile
        var hasStartedActivity = false
            private set

        @Volatile
        var instance: App? = null
            private set

        fun get(context: Context): App = context.applicationContext as App
        fun provide(context: Context): AppComponent = get(context).component
    }
}
