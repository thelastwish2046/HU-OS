package com.andrerinas.openheadunit.main

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.RingtoneManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings as AndroidSettings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.andrerinas.openheadunit.App
import com.andrerinas.openheadunit.R
import com.andrerinas.openheadunit.aap.AapProjectionActivity
import com.andrerinas.openheadunit.aap.AapService
import com.andrerinas.openheadunit.app.BaseActivity
import com.andrerinas.openheadunit.app.ProjectionRaiseGate
import com.andrerinas.openheadunit.connection.CommManager
import com.andrerinas.openheadunit.connection.ConnectionStage
import com.andrerinas.openheadunit.connection.ConnectionStageTracker
import com.andrerinas.openheadunit.connection.carplaybox.CarPlayBoxActivity
import com.andrerinas.openheadunit.connection.carplaynative.CarPlayNativeActivity
import com.andrerinas.openheadunit.connection.carplaynative.CarPlayNativeWiring
import com.andrerinas.openheadunit.connection.usb.UsbAccessoryMode
import com.andrerinas.openheadunit.connection.usb.UsbDeviceCompat
import com.andrerinas.openheadunit.connection.usb.UsbPermissionAsks
import com.andrerinas.openheadunit.connection.wifi.WifiLauncherMode
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.ExternalBtTransportPolicy
import com.andrerinas.openheadunit.connection.wifi.modes.nativeaa.NativeAaHandshakeManager
import com.andrerinas.openheadunit.utils.AppLog
import com.andrerinas.openheadunit.utils.BluetoothHelper
import com.andrerinas.openheadunit.utils.CarLauncherManager
import com.andrerinas.openheadunit.utils.PrayerTimesEngine
import com.andrerinas.openheadunit.utils.Settings
import com.andrerinas.openheadunit.utils.ToastUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Headunit Lite — optimized, distraction-free dark automotive OS screen.
 *  - Minimal top bar (single Settings gear holding all system & display controls)
 *  - Zero-allocation tabular clock + Iraqi Sunni Endowment (الوقف السني العراقي) Next Athan clock
 *  - Direct Android Auto & Apple CarPlay dock with built-in (!) setup guides
 *  - Hardware-composited animations, high refresh rate support, and zero main-thread I/O
 */
class MainActivity : BaseActivity() {

    enum class ConnectionUiMode { PILL, OVERLAY, PILL_THEN_OVERLAY }
    enum class AutoConnectProtocol { ANDROID_AUTO, CARPLAY }

    interface KeyListener {
        fun onKeyEvent(event: KeyEvent?): Boolean
    }

    var keyListener: KeyListener? = null

    private val viewModel: MainViewModel by viewModels()
    private val commManager: CommManager get() = App.provide(this).commManager
    private val appSettings: Settings get() = App.provide(this).settings

    // Reusable instances to prevent GC churn in the clock loop
    private val sharedCal: Calendar = Calendar.getInstance()
    private val dateFormatter: SimpleDateFormat by lazy { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
    private val smoothInterpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    // Core UI views
    private lateinit var clockHours: TextView
    private lateinit var clockColon: TextView
    private lateinit var clockMinutes: TextView
    private lateinit var clockAmPm: TextView
    private lateinit var clockDate: TextView
    private lateinit var athanPrayerName: TextView
    private lateinit var athanPrayerTime: TextView
    private lateinit var athanCountdown: TextView
    private lateinit var athanCityMeta: TextView
    private lateinit var statusDot: View
    private lateinit var statusSpinner: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var statusCancel: TextView
    private lateinit var aaSubtitle: TextView
    private lateinit var aaBadge: TextView
    private lateinit var cpSubtitle: TextView
    private lateinit var cpBadge: TextView

    // Settings & modal views
    private lateinit var chipUsb: TextView
    private lateinit var chipWifi: TextView
    private lateinit var chipBt: TextView
    private lateinit var btnSetDefaultOs: TextView
    private lateinit var btnLogoutOs: TextView
    private lateinit var btnRailWifi: View
    private lateinit var btnRailBt: View
    private lateinit var btnRailTv: View
    private lateinit var btOverlay: View
    private lateinit var btSheetStatus: TextView
    private lateinit var btDeviceList: LinearLayout
    private lateinit var btnBtScan: TextView
    private lateinit var tvOverlay: View
    private lateinit var tvSheetTitle: TextView
    private lateinit var tvSheetSubtitle: TextView
    private lateinit var tvQualityPanel: View
    private lateinit var btnTvSd: View
    private lateinit var btnTvHd: View
    private lateinit var tvBoundAppLabel: TextView
    private lateinit var btnTvPlay: TextView
    private lateinit var tvAppPickerScroll: View
    private lateinit var tvAppPickerList: LinearLayout
    private lateinit var settingsOverlay: View
    private lateinit var athanOverlay: View
    private lateinit var athanSheetTitle: TextView
    private lateinit var athanSheetSource: TextView
    private lateinit var athanListContainer: LinearLayout
    private lateinit var btnAthanChangeCity: TextView
    private lateinit var guideOverlay: View
    private lateinit var guideTitle: TextView
    private lateinit var guideBody: TextView
    private lateinit var btnGuidePrimary: TextView
    private lateinit var btnGuideSecondary: TextView
    private lateinit var pickerOverlay: View
    private lateinit var pickerSubtitle: TextView
    private lateinit var pickerDeviceList: LinearLayout
    private lateinit var dimmerScrim: View

    // Settings value labels
    private lateinit var valClockFormat: TextView
    private lateinit var valWirelessMode: TextView
    private lateinit var valUsbAutoConnect: TextView
    private lateinit var valVideoCodec: TextView
    private lateinit var valDimmer: TextView
    private lateinit var valAthanCity: TextView
    private lateinit var valAthanOffset: TextView
    private lateinit var valAthanChime: TextView

    // Cached hardware & diff state (avoids main-thread IPC & redundant layout passes)
    private var wifiOnCached = false
    private var btOnCached = false
    private var isDefaultOsCached = false
    private var lastRenderedMinuteKey = -1L
    private var lastRenderedStatusText: String? = null
    private var lastChimedPrayerKey: String? = null
    private var currentSchedule: PrayerTimesEngine.DaySchedule? = null
    private var showingCityPickerInAthan = false
    private val discoveredBtDevices = LinkedHashMap<String, BluetoothDevice>()
    private var btScanning = false
    private var resolvedTvAppLabel: String? = null
    private var resolvedTvPackage: String? = null

    private var colonAnimator: ObjectAnimator? = null
    private var clockJob: Job? = null
    private var autoConnectWatchdog: Job? = null
    private var isReceiversRegistered = false
    private var lastBackPressTime = 0L
    private var diagnosticNotice: String? = null
    private var currentGuideProtocol: AutoConnectProtocol = AutoConnectProtocol.ANDROID_AUTO

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        CarLauncherManager.onRoleRequestResult(this)
        refreshDefaultOsStateAsync()
    }

    private val systemStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                "com.andrerinas.openheadunit.ACTION_FINISH_ACTIVITIES" -> finishAndRemoveTask()
                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
                    wifiOnCached = state == WifiManager.WIFI_STATE_ENABLED
                    renderHardwareChips()
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    btOnCached = state == BluetoothAdapter.STATE_ON
                    renderHardwareChips()
                }
                BluetoothDevice.ACTION_FOUND -> {
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (dev != null) {
                        discoveredBtDevices[dev.address.uppercase(Locale.US)] = dev
                        if (btOverlay.visibility == View.VISIBLE) populateBluetoothSheet()
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    btScanning = false
                    if (btOverlay.visibility == View.VISIBLE) {
                        btnBtScan.text = "Scan Nearby"
                        btSheetStatus.text = "Scan complete · tap any device to pair or connect"
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    if (btOverlay.visibility == View.VISIBLE) populateBluetoothSheet()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ProjectionRaiseGate.noteOurScreenInFront()
        applyTurnScreenOn(intent)
        requestHighestRefreshRate()

        if (commManager.isConnected && !App.isPiPActive) {
            openAndroidAutoProjection()
        } else if (isCarPlayLive()) {
            openCarPlayProjection()
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        enableImmersiveFullscreen()

        bindViews()
        setupColonPulseAnimator()
        setupListeners()
        applyDimmer(animate = false)

        // Ensure both Android Auto and Apple CarPlay stay enabled out of the box
        if (!appSettings.carPlayNativeEnabled) appSettings.carPlayNativeEnabled = true
        if (!appSettings.carPlayBoxEnabled) appSettings.carPlayBoxEnabled = true
        if (appSettings.projectionPlatform != Settings.ProjectionPlatform.BOTH) {
            appSettings.projectionPlatform = Settings.ProjectionPlatform.BOTH
        }

        startHeadunitService()
        viewModel.register()

        val filter = IntentFilter().apply {
            addAction("com.andrerinas.openheadunit.ACTION_FINISH_ACTIVITIES")
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(this, systemStateReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        isReceiversRegistered = true

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    tvOverlay.visibility == View.VISIBLE -> toggleOverlay(tvOverlay, false)
                    btOverlay.visibility == View.VISIBLE -> closeBluetoothSheet()
                    athanOverlay.visibility == View.VISIBLE -> toggleOverlay(athanOverlay, false)
                    guideOverlay.visibility == View.VISIBLE -> toggleOverlay(guideOverlay, false)
                    pickerOverlay.visibility == View.VISIBLE -> toggleOverlay(pickerOverlay, false)
                    settingsOverlay.visibility == View.VISIBLE -> toggleOverlay(settingsOverlay, false)
                    autoConnectInProgress -> cancelActiveConnection()
                    else -> {
                        val now = System.currentTimeMillis()
                        if (now - lastBackPressTime < 2000L) {
                            finish()
                        } else {
                            lastBackPressTime = now
                            ToastUtils.showToast(this@MainActivity, "Press back again to exit", Toast.LENGTH_SHORT, force = true)
                        }
                    }
                }
            }
        })

        observeState()
        loadAthanScheduleAsync(forceNetwork = false)
        handleLaunchIntent(intent)
    }

    private fun requestHighestRefreshRate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val modes = display?.supportedModes ?: return
                val best = modes.maxByOrNull { it.refreshRate } ?: return
                if (best.refreshRate > 60f) {
                    val attrs = window.attributes
                    attrs.preferredDisplayModeId = best.modeId
                    window.attributes = attrs
                }
            } catch (_: Exception) {
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun bindViews() {
        clockHours = findViewById(R.id.clock_hours)
        clockColon = findViewById(R.id.clock_colon)
        clockMinutes = findViewById(R.id.clock_minutes)
        clockAmPm = findViewById(R.id.clock_ampm)
        clockDate = findViewById(R.id.clock_date)
        athanPrayerName = findViewById(R.id.athan_prayer_name)
        athanPrayerTime = findViewById(R.id.athan_prayer_time)
        athanCountdown = findViewById(R.id.athan_countdown)
        athanCityMeta = findViewById(R.id.athan_city_meta)
        statusDot = findViewById(R.id.status_dot)
        statusSpinner = findViewById(R.id.status_spinner)
        statusText = findViewById(R.id.status_text)
        statusCancel = findViewById(R.id.status_cancel)
        aaSubtitle = findViewById(R.id.aa_subtitle)
        aaBadge = findViewById(R.id.aa_badge)
        cpSubtitle = findViewById(R.id.cp_subtitle)
        cpBadge = findViewById(R.id.cp_badge)

        chipUsb = findViewById(R.id.chip_usb)
        chipWifi = findViewById(R.id.chip_wifi)
        chipBt = findViewById(R.id.chip_bt)
        btnSetDefaultOs = findViewById(R.id.btn_set_default_os)
        btnLogoutOs = findViewById(R.id.btn_logout_os)
        btnRailWifi = findViewById(R.id.btn_rail_wifi)
        btnRailBt = findViewById(R.id.btn_rail_bt)
        btnRailTv = findViewById(R.id.btn_rail_tv)
        btOverlay = findViewById(R.id.bt_overlay)
        btSheetStatus = findViewById(R.id.bt_sheet_status)
        btDeviceList = findViewById(R.id.bt_device_list)
        btnBtScan = findViewById(R.id.btn_bt_scan)
        tvOverlay = findViewById(R.id.tv_overlay)
        tvSheetTitle = findViewById(R.id.tv_sheet_title)
        tvSheetSubtitle = findViewById(R.id.tv_sheet_subtitle)
        tvQualityPanel = findViewById(R.id.tv_quality_panel)
        btnTvSd = findViewById(R.id.btn_tv_sd)
        btnTvHd = findViewById(R.id.btn_tv_hd)
        tvBoundAppLabel = findViewById(R.id.tv_bound_app_label)
        btnTvPlay = findViewById(R.id.btn_tv_play)
        tvAppPickerScroll = findViewById(R.id.tv_app_picker_scroll)
        tvAppPickerList = findViewById(R.id.tv_app_picker_list)
        settingsOverlay = findViewById(R.id.settings_overlay)
        athanOverlay = findViewById(R.id.athan_overlay)
        athanSheetTitle = findViewById(R.id.athan_sheet_title)
        athanSheetSource = findViewById(R.id.athan_sheet_source)
        athanListContainer = findViewById(R.id.athan_list_container)
        btnAthanChangeCity = findViewById(R.id.btn_athan_change_city)
        guideOverlay = findViewById(R.id.guide_overlay)
        guideTitle = findViewById(R.id.guide_title)
        guideBody = findViewById(R.id.guide_body)
        btnGuidePrimary = findViewById(R.id.btn_guide_primary)
        btnGuideSecondary = findViewById(R.id.btn_guide_secondary)
        pickerOverlay = findViewById(R.id.picker_overlay)
        pickerSubtitle = findViewById(R.id.picker_subtitle)
        pickerDeviceList = findViewById(R.id.picker_device_list)
        dimmerScrim = findViewById(R.id.dimmer_scrim)

        valClockFormat = findViewById(R.id.val_clock_format)
        valWirelessMode = findViewById(R.id.val_wireless_mode)
        valUsbAutoConnect = findViewById(R.id.val_usb_autoconnect)
        valVideoCodec = findViewById(R.id.val_video_codec)
        valDimmer = findViewById(R.id.val_dimmer)
        valAthanCity = findViewById(R.id.val_athan_city)
        valAthanOffset = findViewById(R.id.val_athan_offset)
        valAthanChime = findViewById(R.id.val_athan_chime)
    }

    /** GPU-composited infinite breathing colon (zero per-second main-thread allocations). */
    private fun setupColonPulseAnimator() {
        clockColon.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        colonAnimator = ObjectAnimator.ofFloat(clockColon, View.ALPHA, 0.92f, 0.28f).apply {
            duration = 1000L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = smoothInterpolator
        }
    }

    private fun setupListeners() {
        findViewById<View>(R.id.btn_android_auto).setOnClickListener {
            animateTap(it)
            onAndroidAutoClicked()
        }
        findViewById<View>(R.id.btn_carplay).setOnClickListener {
            animateTap(it)
            onCarPlayClicked()
        }

        // (!) Info circle buttons on Android Auto and Apple CarPlay cards
        findViewById<View>(R.id.btn_aa_info).setOnClickListener {
            animateTap(it)
            showConnectGuide(AutoConnectProtocol.ANDROID_AUTO)
        }
        findViewById<View>(R.id.btn_cp_info).setOnClickListener {
            animateTap(it)
            showConnectGuide(AutoConnectProtocol.CARPLAY)
        }

        // Next Athan card beside clock
        findViewById<View>(R.id.btn_athan_card).setOnClickListener {
            animateTap(it)
            openAthanSheet(cityPicker = false)
        }
        findViewById<View>(R.id.btn_close_athan).setOnClickListener { toggleOverlay(athanOverlay, false) }
        athanOverlay.setOnClickListener { toggleOverlay(athanOverlay, false) }
        findViewById<View>(R.id.athan_sheet).setOnClickListener {}
        btnAthanChangeCity.setOnClickListener {
            showingCityPickerInAthan = !showingCityPickerInAthan
            populateAthanSheet()
        }
        findViewById<View>(R.id.btn_athan_refresh).setOnClickListener {
            ToastUtils.showToast(this, "Syncing Iraqi Sunni Endowment schedule…", Toast.LENGTH_SHORT, force = true)
            loadAthanScheduleAsync(forceNetwork = true)
        }

        // Guide modal actions
        findViewById<View>(R.id.btn_close_guide).setOnClickListener { toggleOverlay(guideOverlay, false) }
        guideOverlay.setOnClickListener { toggleOverlay(guideOverlay, false) }
        findViewById<View>(R.id.guide_sheet).setOnClickListener {}
        btnGuidePrimary.setOnClickListener {
            toggleOverlay(guideOverlay, false)
            openBluetoothSettings()
        }
        btnGuideSecondary.setOnClickListener {
            toggleOverlay(guideOverlay, false)
            if (currentGuideProtocol == AutoConnectProtocol.ANDROID_AUTO) {
                val target = if (appSettings.wifiConnectionMode == WifiLauncherMode.AUTO) {
                    WifiLauncherMode.NATIVE
                } else {
                    WifiLauncherMode.AUTO
                }
                switchWirelessMode(target, triggerConnect = true)
            } else {
                requestRuntimePermissions()
            }
        }

        // Paired Bluetooth phone picker actions
        findViewById<View>(R.id.btn_close_picker).setOnClickListener { toggleOverlay(pickerOverlay, false) }
        pickerOverlay.setOnClickListener { toggleOverlay(pickerOverlay, false) }
        findViewById<View>(R.id.picker_sheet).setOnClickListener {}
        findViewById<View>(R.id.btn_picker_bt_settings).setOnClickListener {
            toggleOverlay(pickerOverlay, false)
            openBluetoothSettings()
        }
        findViewById<View>(R.id.btn_picker_use_server).setOnClickListener {
            toggleOverlay(pickerOverlay, false)
            switchWirelessMode(WifiLauncherMode.AUTO, triggerConnect = true)
        }

        // Clock & Right vertical rail (Settings, Wi-Fi, Bluetooth, IraqTV)
        findViewById<View>(R.id.clock_tap_area).setOnClickListener { toggleClockFormat() }
        findViewById<View>(R.id.btn_settings).setOnClickListener {
            animateTap(it)
            refreshSettingsLabels()
            renderHardwareChips()
            toggleOverlay(settingsOverlay, true)
        }
        btnRailWifi.setOnClickListener {
            animateTap(it)
            openWifiPanel()
        }
        btnRailBt.setOnClickListener {
            animateTap(it)
            openBluetoothSheet()
        }
        btnRailTv.setOnClickListener {
            animateTap(it)
            openTvSheet()
        }

        // Bluetooth modal actions
        findViewById<View>(R.id.btn_close_bt).setOnClickListener { closeBluetoothSheet() }
        btOverlay.setOnClickListener { closeBluetoothSheet() }
        findViewById<View>(R.id.bt_sheet).setOnClickListener {}
        btnBtScan.setOnClickListener { startBluetoothNearbyScan() }
        findViewById<View>(R.id.btn_bt_system).setOnClickListener {
            closeBluetoothSheet()
            openBluetoothSettings()
        }

        // IraqTV modal actions (SD / HD + App Picker)
        findViewById<View>(R.id.btn_close_tv).setOnClickListener { toggleOverlay(tvOverlay, false) }
        tvOverlay.setOnClickListener { toggleOverlay(tvOverlay, false) }
        findViewById<View>(R.id.tv_sheet).setOnClickListener {}
        btnTvSd.setOnClickListener {
            animateTap(it)
            appSettings.tvStreamQuality = "SD"
            updateTvQualitySelection()
        }
        btnTvHd.setOnClickListener {
            animateTap(it)
            appSettings.tvStreamQuality = "HD"
            updateTvQualitySelection()
        }
        btnTvPlay.setOnClickListener {
            animateTap(it)
            launchTvApp()
        }
        findViewById<View>(R.id.btn_tv_pick_app).setOnClickListener {
            showTvAppPickerList()
        }
        findViewById<View>(R.id.btn_close_settings).setOnClickListener { toggleOverlay(settingsOverlay, false) }
        settingsOverlay.setOnClickListener { toggleOverlay(settingsOverlay, false) }
        findViewById<View>(R.id.settings_sheet).setOnClickListener {}
        statusCancel.setOnClickListener { cancelActiveConnection() }

        // Unified Settings modal controls (all top buttons now live here)
        findViewById<View>(R.id.row_clock_format).setOnClickListener { toggleClockFormat() }
        findViewById<View>(R.id.row_dimmer).setOnClickListener {
            appSettings.ambientDimmer = !appSettings.ambientDimmer
            applyDimmer(animate = true)
            refreshSettingsLabels()
        }
        findViewById<View>(R.id.row_athan_city).setOnClickListener {
            toggleOverlay(settingsOverlay, false)
            openAthanSheet(cityPicker = true)
        }
        findViewById<View>(R.id.row_athan_offset).setOnClickListener {
            val next = when (val cur = appSettings.athanOffsetMinutes) {
                in -5..4 -> cur + 1
                else -> -5
            }
            appSettings.athanOffsetMinutes = next
            refreshSettingsLabels()
            loadAthanScheduleAsync(forceNetwork = false)
        }
        findViewById<View>(R.id.row_athan_chime).setOnClickListener {
            appSettings.athanChimeEnabled = !appSettings.athanChimeEnabled
            refreshSettingsLabels()
        }
        findViewById<View>(R.id.row_wireless_mode).setOnClickListener {
            val next = if (appSettings.wifiConnectionMode == WifiLauncherMode.NATIVE) {
                WifiLauncherMode.AUTO
            } else {
                WifiLauncherMode.NATIVE
            }
            switchWirelessMode(next, triggerConnect = false)
        }
        findViewById<View>(R.id.row_usb_autoconnect).setOnClickListener {
            val next = !appSettings.autoConnectSingleUsbDevice
            appSettings.autoConnectSingleUsbDevice = next
            appSettings.usbConnectOnPlugIn = next
            Settings.syncUsbConnectOnPlugInToDeviceStorage(this, next)
            refreshSettingsLabels()
        }
        findViewById<View>(R.id.row_video_codec).setOnClickListener {
            val next = if (appSettings.videoCodec == "H.265") "H.264" else "H.265"
            appSettings.videoCodec = next
            refreshSettingsLabels()
        }
        findViewById<View>(R.id.btn_permissions).setOnClickListener { requestRuntimePermissions() }
        btnSetDefaultOs.setOnClickListener {
            animateTap(it)
            onSetDefaultOsClicked()
        }
        btnLogoutOs.setOnClickListener {
            animateTap(it)
            onLogoutOsClicked()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    commManager.connectionState.collect { state ->
                        if (state is CommManager.ConnectionState.Connected ||
                            state is CommManager.ConnectionState.HandshakeComplete ||
                            state is CommManager.ConnectionState.TransportStarted
                        ) {
                            diagnosticNotice = null
                            hasAdvancedToActiveState = true
                            endAutoConnect()
                        } else if (state is CommManager.ConnectionState.Connecting) {
                            diagnosticNotice = null
                            hasAdvancedToActiveState = true
                        } else if (state is CommManager.ConnectionState.Disconnected && hasAdvancedToActiveState) {
                            hasAdvancedToActiveState = false
                            endAutoConnect()
                        }
                        renderStatus()
                    }
                }
                launch { AapService.scanningState.collect { renderStatus() } }
                launch { ConnectionStageTracker.stage.collect { renderStatus() } }
            }
        }

        viewModel.usbDevices.observe(this) {
            renderHardwareChips()
            renderStatus()
        }
    }

    // =========================================================================
    // IRAQI SUNNI ENDOWMENT (الوقف السني العراقي) ATHAN ENGINE INTEGRATION
    // =========================================================================

    private fun loadAthanScheduleAsync(forceNetwork: Boolean) {
        val cityId = appSettings.athanCityId
        val offset = appSettings.athanOffsetMinutes
        lifecycleScope.launch {
            // Instant cached or offline astronomical schedule (<1ms on IO thread)
            val immediate = withContext(Dispatchers.IO) {
                PrayerTimesEngine.getScheduleForToday(applicationContext, cityId, offset)
            }
            currentSchedule = immediate
            updateAthanDisplay(force = true)
            if (athanOverlay.visibility == View.VISIBLE) populateAthanSheet()

            // Silently sync the full month from AlAdhan (method=3) if not cached yet or forced
            val refreshed = PrayerTimesEngine.refreshMonthIfNeeded(applicationContext, cityId, offset, force = forceNetwork)
            if (refreshed != null) {
                currentSchedule = refreshed
                updateAthanDisplay(force = true)
                if (athanOverlay.visibility == View.VISIBLE) populateAthanSheet()
            }
        }
    }

    private fun updateAthanDisplay(force: Boolean = false) {
        val schedule = currentSchedule ?: return
        sharedCal.timeInMillis = System.currentTimeMillis()
        val nowMinutes = sharedCal.get(Calendar.HOUR_OF_DAY) * 60 + sharedCal.get(Calendar.MINUTE)
        val next = PrayerTimesEngine.findNextPrayer(schedule, nowMinutes)

        val nameText = "${next.entry.nameAr} · ${next.entry.nameEn}"
        val timeText = PrayerTimesEngine.formatMinutes(next.entry.minutesOfDay, appSettings.clock24Hour)
        val countdownText = PrayerTimesEngine.formatCountdown(next.minutesRemaining)
        val metaText = "${schedule.city.nameEn} · ${schedule.city.nameAr}"

        if (force || athanPrayerName.text != nameText) athanPrayerName.text = nameText
        if (force || athanPrayerTime.text != timeText) athanPrayerTime.text = timeText
        if (force || athanCountdown.text != countdownText) athanCountdown.text = countdownText
        if (force || athanCityMeta.text != metaText) athanCityMeta.text = metaText

        // Optional gentle chime right when an Athan minute arrives
        if (appSettings.athanChimeEnabled) {
            val activeNow = schedule.entries.firstOrNull { it.isAthan && it.minutesOfDay == nowMinutes }
            val chimeKey = activeNow?.let { "${sharedCal.get(Calendar.DAY_OF_YEAR)}_${it.key}" }
            if (activeNow != null && chimeKey != null && chimeKey != lastChimedPrayerKey) {
                lastChimedPrayerKey = chimeKey
                playGentleAthanChime(activeNow)
            }
        }
    }

    private fun playGentleAthanChime(prayer: PrayerTimesEngine.PrayerEntry) {
        ToastUtils.showToast(this, "حان الآن وقت أذان ${prayer.nameAr} (${prayer.nameEn})", Toast.LENGTH_LONG, force = true)
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(applicationContext, uri)?.play()
        } catch (_: Exception) {
        }
    }

    private fun openAthanSheet(cityPicker: Boolean) {
        showingCityPickerInAthan = cityPicker
        populateAthanSheet()
        toggleOverlay(athanOverlay, true)
    }

    private fun populateAthanSheet() {
        val schedule = currentSchedule ?: return
        athanListContainer.removeAllViews()
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        if (showingCityPickerInAthan) {
            athanSheetTitle.text = "Select Iraqi City"
            athanSheetSource.text = "الوقف السني العراقي · Fajr 18° · Isha 17°"
            btnAthanChangeCity.text = "View Prayer Times"

            val selectedId = appSettings.athanCityId
            PrayerTimesEngine.IRAQI_CITIES.forEach { city ->
                val isSelected = city.id.equals(selectedId, ignoreCase = true)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_lite_pill)
                    setPadding(dp(16), dp(11), dp(16), dp(11))
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(6) }
                    setOnClickListener {
                        appSettings.athanCityId = city.id
                        showingCityPickerInAthan = false
                        refreshSettingsLabels()
                        loadAthanScheduleAsync(forceNetwork = false)
                    }
                }
                row.addView(TextView(this).apply {
                    text = "${city.nameEn} · ${city.nameAr}"
                    setTextColor(if (isSelected) Color.parseColor("#FBBF24") else Color.parseColor("#E2E8F0"))
                    textSize = 14.5f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                if (isSelected) {
                    row.addView(TextView(this).apply {
                        text = "ACTIVE"
                        setTextColor(Color.parseColor("#FBBF24"))
                        textSize = 11f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                }
                athanListContainer.addView(row)
            }
            return
        }

        athanSheetTitle.text = "${schedule.city.nameEn} · ${schedule.city.nameAr}"
        val modeTag = if (schedule.fromOnlineCache) "Online Cached" else "Offline Precision"
        val offsetTag = appSettings.athanOffsetMinutes.let { if (it == 0) "" else " · ${if (it > 0) "+" else ""}${it}m" }
        athanSheetSource.text = "الوقف السني العراقي · $modeTag$offsetTag"
        btnAthanChangeCity.text = "Change City"

        sharedCal.timeInMillis = System.currentTimeMillis()
        val nowMinutes = sharedCal.get(Calendar.HOUR_OF_DAY) * 60 + sharedCal.get(Calendar.MINUTE)
        val nextKey = PrayerTimesEngine.findNextPrayer(schedule, nowMinutes).entry.key

        schedule.entries.forEach { entry ->
            val isNext = entry.key == nextKey
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(
                    this@MainActivity,
                    if (isNext) R.drawable.bg_lite_athan_card else R.drawable.bg_lite_pill,
                )
                setPadding(dp(16), dp(11), dp(16), dp(11))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(7) }
            }
            row.addView(TextView(this).apply {
                text = "${entry.nameAr}  ·  ${entry.nameEn}"
                setTextColor(if (isNext) Color.parseColor("#FBBF24") else Color.parseColor("#E2E8F0"))
                textSize = 14.5f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = PrayerTimesEngine.formatMinutes(entry.minutesOfDay, appSettings.clock24Hour)
                setTextColor(if (isNext) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8"))
                textSize = 15f
                fontFeatureSettings = "tnum"
                setTypeface(typeface, if (isNext) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            })
            athanListContainer.addView(row)
        }
    }

    // =========================================================================
    // RIGHT RAIL: FLOATING WI-FI PANEL, LIVE BLUETOOTH SHEET & IRAQTV (SD/HD)
    // =========================================================================

    private fun openWifiPanel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                startActivity(Intent(AndroidSettings.Panel.ACTION_WIFI))
                return
            } catch (_: Exception) {
                try {
                    startActivity(Intent(AndroidSettings.Panel.ACTION_INTERNET_CONNECTIVITY))
                    return
                } catch (_: Exception) {
                }
            }
        }
        try {
            startActivity(Intent(AndroidSettings.ACTION_WIFI_SETTINGS))
        } catch (_: Exception) {
            ToastUtils.showToast(this, "Could not open Wi-Fi settings", Toast.LENGTH_SHORT, force = true)
        }
    }

    private fun openBluetoothSheet() {
        val missing = missingWirelessPermissions(includeBluetooth = true)
        if (missing.isNotEmpty()) {
            requestRuntimePermissions()
        }
        btSheetStatus.text = if (btOnCached) "Paired & nearby devices" else "Bluetooth is OFF — tap System / Car BT"
        populateBluetoothSheet()
        toggleOverlay(btOverlay, true)
    }

    private fun closeBluetoothSheet() {
        stopBluetoothNearbyScan()
        toggleOverlay(btOverlay, false)
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothNearbyScan() {
        val missing = missingWirelessPermissions(includeBluetooth = true)
        if (missing.isNotEmpty()) {
            requestRuntimePermissions()
            return
        }
        val adapter = BluetoothHelper.getBluetoothAdapter(this)
        if (adapter == null || !adapter.isEnabled) {
            btSheetStatus.text = "Turn ON Bluetooth or use System / Car BT"
            openBluetoothSettings()
            return
        }
        try {
            discoveredBtDevices.clear()
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            val started = adapter.startDiscovery()
            btScanning = started
            btnBtScan.text = if (started) "Scanning…" else "Scan Nearby"
            btSheetStatus.text = if (started) "Scanning for nearby Bluetooth devices…" else "Scan unavailable — try System / Car BT"
            populateBluetoothSheet()
        } catch (e: Exception) {
            AppLog.w("MainActivity: BT discovery failed: ${e.message}")
            btSheetStatus.text = "Could not scan — use System / Car BT"
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBluetoothNearbyScan() {
        if (!btScanning) return
        btScanning = false
        try {
            val adapter = BluetoothHelper.getBluetoothAdapter(this)
            if (adapter?.isDiscovering == true) adapter.cancelDiscovery()
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun populateBluetoothSheet() {
        lifecycleScope.launch {
            val (paired, connectedMacs) = withContext(Dispatchers.IO) { collectAllPairedBluetoothDevices() }
            btDeviceList.removeAllViews()
            val density = resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()

            val pairedMacs = paired.map { it.address.uppercase(Locale.US) }.toSet()
            val nearby = discoveredBtDevices.values.filter { !pairedMacs.contains(it.address.uppercase(Locale.US)) }

            if (paired.isEmpty() && nearby.isEmpty()) {
                btDeviceList.addView(TextView(this@MainActivity).apply {
                    text = "No devices listed yet. Tap 'Scan Nearby' or 'System / Car BT' to pair your phone."
                    setTextColor(Color.parseColor("#94A3B8"))
                    textSize = 13f
                    setPadding(dp(8), dp(14), dp(8), dp(14))
                })
                return@launch
            }

            fun addDeviceRow(dev: BluetoothDevice, isPaired: Boolean, isConnected: Boolean) {
                val name = safeDeviceName(dev)
                val mac = dev.address
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_lite_pill)
                    setPadding(dp(16), dp(11), dp(16), dp(11))
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(7) }
                    setOnClickListener {
                        if (isPaired) {
                            closeBluetoothSheet()
                            wakeNativeAndroidAuto(mac, name)
                        } else {
                            stopBluetoothNearbyScan()
                            try {
                                dev.createBond()
                                ToastUtils.showToast(this@MainActivity, "Pairing with $name…", Toast.LENGTH_SHORT, force = true)
                            } catch (_: Exception) {
                                openBluetoothSettings()
                            }
                        }
                    }
                }
                val col = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                col.addView(TextView(this@MainActivity).apply {
                    text = name
                    setTextColor(Color.parseColor("#F8FAFC"))
                    textSize = 14.5f
                })
                col.addView(TextView(this@MainActivity).apply {
                    text = when {
                        isConnected -> "Connected · $mac"
                        isPaired -> "Paired · $mac"
                        else -> "Nearby · $mac"
                    }
                    setTextColor(if (isConnected) Color.parseColor("#34D399") else Color.parseColor("#94A3B8"))
                    textSize = 11.5f
                })
                row.addView(col)
                row.addView(TextView(this@MainActivity).apply {
                    text = if (isPaired) "CONNECT" else "PAIR"
                    setTextColor(if (isPaired) Color.parseColor("#34D399") else Color.parseColor("#60A5FA"))
                    textSize = 11f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })
                btDeviceList.addView(row)
            }

            paired.forEach { dev ->
                addDeviceRow(dev, isPaired = true, isConnected = connectedMacs.contains(dev.address.uppercase(Locale.US)))
            }
            nearby.forEach { dev ->
                addDeviceRow(dev, isPaired = false, isConnected = false)
            }
        }
    }

    private fun openTvSheet() {
        tvQualityPanel.visibility = View.VISIBLE
        tvAppPickerScroll.visibility = View.GONE
        tvSheetTitle.text = "IraqTV"
        tvSheetSubtitle.text = "Choose stream quality before playing (parked use)"
        updateTvQualitySelection()
        toggleOverlay(tvOverlay, true)

        lifecycleScope.launch {
            val found = withContext(Dispatchers.IO) { resolveTvApp() }
            resolvedTvPackage = found?.first
            resolvedTvAppLabel = found?.second
            tvBoundAppLabel.text = if (found != null) {
                "App: ${found.second}"
            } else {
                "IraqTV not auto-detected — tap 'Choose TV App' to select"
            }
        }
    }

    private fun updateTvQualitySelection() {
        val isHd = appSettings.tvStreamQuality.equals("HD", ignoreCase = true)
        btnTvSd.alpha = if (isHd) 0.5f else 1f
        btnTvHd.alpha = if (isHd) 1f else 0.5f
        btnTvPlay.text = if (isHd) "PLAY (HD)" else "PLAY (SD)"
        btnTvPlay.setTextColor(if (isHd) Color.parseColor("#38BDF8") else Color.parseColor("#34D399"))
    }

    private fun resolveTvApp(): Pair<String, String>? {
        val savedPkg = appSettings.tvAppPackage
        if (savedPkg.isNotEmpty()) {
            try {
                val appInfo = packageManager.getApplicationInfo(savedPkg, 0)
                val label = packageManager.getApplicationLabel(appInfo).toString()
                if (packageManager.getLaunchIntentForPackage(savedPkg) != null) {
                    return savedPkg to label
                }
            } catch (_: Exception) {
            }
        }
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = try { packageManager.queryIntentActivities(mainIntent, 0) } catch (_: Exception) { emptyList() }
        val match = apps.firstOrNull { ri ->
            val pkg = ri.activityInfo.packageName.lowercase(Locale.US)
            val lbl = ri.loadLabel(packageManager).toString().lowercase(Locale.US)
            pkg.contains("iraqtv") || pkg.contains("iraq.tv") || lbl.contains("iraqtv") || lbl.contains("iraq tv")
        } ?: return null
        return match.activityInfo.packageName to match.loadLabel(packageManager).toString()
    }

    private fun launchTvApp() {
        val pkg = resolvedTvPackage
        if (pkg.isNullOrEmpty()) {
            ToastUtils.showToast(this, "Select your installed IraqTV app first", Toast.LENGTH_SHORT, force = true)
            showTvAppPickerList()
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            ToastUtils.showToast(this, "App not found — please pick another TV app", Toast.LENGTH_SHORT, force = true)
            showTvAppPickerList()
            return
        }
        val quality = appSettings.tvStreamQuality
        val isHd = quality.equals("HD", ignoreCase = true)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launch.putExtra("quality", if (isHd) "hd" else "sd")
        launch.putExtra("preferred_resolution", if (isHd) 1080 else 480)
        toggleOverlay(tvOverlay, false)
        val appName = resolvedTvAppLabel ?: "IraqTV"
        val hint = if (isHd) "Opening $appName · HD (~2 GB/hr)" else "Opening $appName · SD 480p (~500 MB/hr)"
        ToastUtils.showToast(this, hint, Toast.LENGTH_LONG, force = true)
        try {
            startActivity(launch)
        } catch (_: Exception) {
            ToastUtils.showToast(this, "Could not launch $appName", Toast.LENGTH_SHORT, force = true)
        }
    }

    private fun showTvAppPickerList() {
        tvQualityPanel.visibility = View.GONE
        tvAppPickerScroll.visibility = View.VISIBLE
        tvSheetTitle.text = "Select TV App"
        tvSheetSubtitle.text = "Pick IraqTV (or any installed TV app) to bind to this button"
        tvAppPickerList.removeAllViews()

        lifecycleScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                packageManager.queryIntentActivities(mainIntent, 0)
                    .filter { it.activityInfo.packageName != packageName }
                    .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
                    .distinctBy { it.first }
                    .sortedBy { it.second.lowercase(Locale.US) }
            }
            val density = resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()

            if (apps.isEmpty()) {
                tvAppPickerList.addView(TextView(this@MainActivity).apply {
                    text = "No installed apps found."
                    setTextColor(Color.parseColor("#94A3B8"))
                    setPadding(dp(8), dp(12), dp(8), dp(12))
                })
                return@launch
            }
            apps.forEach { (pkg, label) ->
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_lite_pill)
                    setPadding(dp(16), dp(11), dp(16), dp(11))
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(6) }
                    setOnClickListener {
                        appSettings.tvAppPackage = pkg
                        resolvedTvPackage = pkg
                        resolvedTvAppLabel = label
                        openTvSheet()
                    }
                }
                row.addView(TextView(this@MainActivity).apply {
                    text = label
                    setTextColor(Color.parseColor("#F8FAFC"))
                    textSize = 14.5f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                if (pkg == appSettings.tvAppPackage) {
                    row.addView(TextView(this@MainActivity).apply {
                        text = "SELECTED"
                        setTextColor(Color.parseColor("#34D399"))
                        textSize = 10.5f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                }
                tvAppPickerList.addView(row)
            }
        }
    }

    // =========================================================================
    // DEFAULT OS / LOG OUT OS CONTROLS
    // =========================================================================

    private fun onSetDefaultOsClicked() {
        CarLauncherManager.setLauncherEnabled(this, true)
        appSettings.enableCarLauncher = true
        if (CarLauncherManager.isDefaultLauncher(this)) {
            isDefaultOsCached = true
            updateDefaultOsButton()
            ToastUtils.showToast(this, "HU OS is already your Default OS", Toast.LENGTH_SHORT, force = true)
            return
        }
        CarLauncherManager.promptSetDefaultLauncher(this, homeRoleLauncher)
        refreshDefaultOsStateAsync()
    }

    private fun onLogoutOsClicked() {
        AppLog.i("MainActivity: User tapped Log Out OS — restoring stock car OS launcher")
        appSettings.enableCarLauncher = false
        CarLauncherManager.setLauncherEnabled(this, false)

        try {
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply { action = AapService.ACTION_STOP_SERVICE },
            )
        } catch (_: Exception) {
        }

        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            val otherHome = packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .firstOrNull { it.activityInfo?.packageName != null && it.activityInfo.packageName != packageName }
                ?: packageManager.queryIntentActivities(homeIntent, 0)
                    .firstOrNull { it.activityInfo?.packageName != null && it.activityInfo.packageName != packageName }

            if (otherHome != null) {
                val stockIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    setClassName(otherHome.activityInfo.packageName, otherHome.activityInfo.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                startActivity(stockIntent)
            } else {
                startActivity(homeIntent)
            }
        } catch (e: Exception) {
            AppLog.w("MainActivity: fallback home launch failed: ${e.message}")
        }

        finishAndRemoveTask()
    }

    private fun refreshDefaultOsStateAsync() {
        lifecycleScope.launch {
            val isDef = withContext(Dispatchers.IO) { CarLauncherManager.isDefaultLauncher(applicationContext) }
            isDefaultOsCached = isDef
            updateDefaultOsButton()
        }
    }

    private fun updateDefaultOsButton() {
        if (isDefaultOsCached) {
            btnSetDefaultOs.text = "DEFAULT OS ✓"
            btnSetDefaultOs.setTextColor(Color.parseColor("#34D399"))
        } else {
            btnSetDefaultOs.text = "SET DEFAULT OS"
            btnSetDefaultOs.setTextColor(Color.parseColor("#38BDF8"))
        }
    }

    // =========================================================================
    // ANDROID AUTO & APPLE CARPLAY CONNECTION LOGIC + (!) GUIDES
    // =========================================================================

    private fun showConnectGuide(protocol: AutoConnectProtocol) {
        currentGuideProtocol = protocol
        if (protocol == AutoConnectProtocol.ANDROID_AUTO) {
            guideTitle.text = "How to Link Android Auto"
            guideBody.text = buildString {
                appendLine("Only install HU OS on this screen device — your phone uses its built-in Android Auto.")
                appendLine()
                appendLine("1. Wired USB (Fastest & Most Reliable)")
                appendLine("• Connect your Android phone to this device with a USB data cable.")
                appendLine("• Tap Allow on the USB popup, then tap Android Auto.")
                appendLine()
                appendLine("2. Wireless — Native Wi-Fi (Car Headunit)")
                appendLine("• Turn ON Wi-Fi & Bluetooth on both devices and pair them in Bluetooth Settings.")
                appendLine("• On your phone, ensure Wireless Android Auto is enabled.")
                appendLine("• Tap Android Auto here and pick your paired phone.")
                appendLine()
                appendLine("3. Wireless — Headunit Server (Phone / Tablet Testing)")
                appendLine("• Connect both devices to the same Wi-Fi or your phone's hotspot.")
                appendLine("• On your phone: Settings → Android Auto → tap Version 10× → menu (⋮) → Start head unit server.")
                append("• Switch mode to Headunit Server below and tap Android Auto.")
            }
            btnGuidePrimary.text = "Bluetooth Settings"
            btnGuideSecondary.text = if (appSettings.wifiConnectionMode == WifiLauncherMode.AUTO) {
                "Switch to Native Wi-Fi"
            } else {
                "Use Headunit Server"
            }
        } else {
            guideTitle.text = "How to Link Apple CarPlay"
            guideBody.text = buildString {
                appendLine("No app is needed on your iPhone — CarPlay connects directly to HU OS.")
                appendLine()
                appendLine("1. Wired USB (Direct iPhone or USB Dongle)")
                appendLine("• Unlock your iPhone and plug it in using a short USB data cable (or plug in a Carlinkit / CCPA USB dongle).")
                appendLine("• Tap Trust on your iPhone and Allow on the USB permission prompt.")
                appendLine("• Tap Apple CarPlay to launch projection.")
                appendLine()
                appendLine("2. Wireless Apple CarPlay (5 GHz Wi-Fi)")
                appendLine("• Turn ON Bluetooth and 5 GHz Wi-Fi on both devices.")
                appendLine("• Pair your iPhone to this unit in Bluetooth Settings.")
                appendLine("• Tap Grant Permissions below, then tap Apple CarPlay to start listening.")
                appendLine()
                append("Tip: If switching from USB to Wireless CarPlay, forget the old entry under iPhone Settings → General → CarPlay first.")
            }
            btnGuidePrimary.text = "Bluetooth Settings"
            btnGuideSecondary.text = "Grant Permissions"
        }
        toggleOverlay(guideOverlay, true)
    }

    private fun switchWirelessMode(mode: WifiLauncherMode, triggerConnect: Boolean) {
        appSettings.wifiConnectionMode = mode
        refreshSettingsLabels()
        diagnosticNotice = null

        try {
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply { action = AapService.ACTION_STOP_WIRELESS },
            )
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply { action = AapService.ACTION_START_WIRELESS },
            )
        } catch (e: Exception) {
            AppLog.w("MainActivity: failed to re-arm wireless service: ${e.message}")
        }

        val label = if (mode == WifiLauncherMode.NATIVE) "Native Wi-Fi" else "Headunit Server"
        ToastUtils.showToast(this, "Wireless mode switched to $label", Toast.LENGTH_SHORT, force = true)
        renderStatus()

        if (triggerConnect) {
            lifecycleScope.launch {
                delay(250L)
                onAndroidAutoClicked()
            }
        }
    }

    private fun onAndroidAutoClicked() {
        diagnosticNotice = null
        if (commManager.isConnected) {
            openAndroidAutoProjection()
            return
        }

        AapService.instance?.liftUsbCancel("Android Auto button pressed")

        val usbManager = UsbDeviceCompat.usbManager(this)
        val androidDevices = usbManager?.deviceList?.values
            ?.filter { UsbDeviceCompat.isConnectable(this, it) }
            .orEmpty()

        if (usbManager != null && androidDevices.isNotEmpty()) {
            val device = UsbDeviceCompat(androidDevices.first())
            beginAutoConnect("USB Android Auto", ConnectionUiMode.PILL, "Connecting Android Auto via USB…", AutoConnectProtocol.ANDROID_AUTO)

            if (device.isInAccessoryMode) {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, AapService::class.java).apply {
                        action = AapService.ACTION_CHECK_USB
                        putExtra(AapService.EXTRA_USER_REQUESTED, true)
                    },
                )
            } else if (usbManager.hasPermission(device.wrappedDevice)) {
                val usbMode = UsbAccessoryMode(usbManager)
                val useLibusb = appSettings.useLibusb
                lifecycleScope.launch(Dispatchers.IO) {
                    val ok = usbMode.connectAndSwitch(device.wrappedDevice, useLibusb)
                    withContext(Dispatchers.Main) {
                        if (!ok) {
                            endAutoConnect()
                            setDiagnostic("USB handshake failed — check data cable or tap (!)")
                        }
                    }
                }
            } else {
                startHeadunitService()
                UsbPermissionAsks.askFromUi(this, device.wrappedDevice)
            }
            return
        }

        if (!wifiOnCached && !queryWifiEnabled()) {
            setDiagnostic("Turn ON Wi-Fi for wireless Android Auto (or plug in USB)")
            return
        }

        if (appSettings.wifiConnectionMode == WifiLauncherMode.NATIVE) {
            val btRoute = NativeAaHandshakeManager.wifiButtonRoute(this)
            if (btRoute == ExternalBtTransportPolicy.WifiButton.MODULE) {
                beginAutoConnect(
                    "External car BT module",
                    ConnectionUiMode.PILL,
                    "Arming car Bluetooth module — waiting for phone…",
                    AutoConnectProtocol.ANDROID_AUTO,
                )
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, AapService::class.java).apply { action = AapService.ACTION_NATIVE_AA_POKE },
                )
                return
            }

            val missing = missingWirelessPermissions(includeBluetooth = true)
            if (missing.isNotEmpty()) {
                setDiagnostic("Grant Bluetooth & Wi-Fi permissions to connect wirelessly")
                requestRuntimePermissions()
                return
            }

            lifecycleScope.launch {
                val (allDevices, connectedMacs) = withContext(Dispatchers.IO) { collectAllPairedBluetoothDevices() }
                if (!btOnCached && allDevices.isEmpty()) {
                    setDiagnostic("Bluetooth is off or managed by car MCU — pair in car BT app or try Headunit Server")
                    showBluetoothPhonePicker(emptyList(), emptySet())
                    return@launch
                }
                when {
                    allDevices.isEmpty() -> {
                        val hint = if (BluetoothHelper.externalBtEvidence != null) {
                            "Car screen uses an external BT chip — use Wired USB or Headunit Server"
                        } else {
                            "No paired Bluetooth phone found — pair first or try Headunit Server"
                        }
                        setDiagnostic(hint)
                        showBluetoothPhonePicker(emptyList(), emptySet())
                    }
                    allDevices.size == 1 -> {
                        val phone = allDevices.first()
                        wakeNativeAndroidAuto(phone.address, safeDeviceName(phone))
                    }
                    else -> showBluetoothPhonePicker(allDevices, connectedMacs)
                }
            }
        } else {
            beginAutoConnect(
                "Headunit Server scan",
                ConnectionUiMode.PILL,
                "Scanning Wi-Fi for Headunit Server… (start it on phone)",
                AutoConnectProtocol.ANDROID_AUTO,
            )
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply { action = AapService.ACTION_START_WIRELESS_SCAN },
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun collectAllPairedBluetoothDevices(): Pair<List<BluetoothDevice>, Set<String>> {
        val byMac = LinkedHashMap<String, BluetoothDevice>()
        val connected = HashSet<String>()

        try {
            val cands = BluetoothHelper.driverCandidates(this, appSettings.nativePhonesList, appSettings.nativeProvenPhones)
            cands.offered.forEach { byMac.putIfAbsent(it.address.uppercase(Locale.US), it) }
            cands.hidden.forEach { byMac.putIfAbsent(it.device.address.uppercase(Locale.US), it.device) }
            cands.connectedAll.forEach { connected.add(it.address.uppercase(Locale.US)) }
        } catch (e: Exception) {
            AppLog.w("MainActivity: driverCandidates lookup failed: ${e.message}")
        }

        try {
            BluetoothHelper.getAllBluetoothAdapterHandles(this).forEach { handle ->
                try {
                    handle.adapter.bondedDevices?.forEach { dev ->
                        val key = dev.address.uppercase(Locale.US)
                        byMac.putIfAbsent(key, dev)
                        if (BluetoothHelper.isDeviceConnected(dev)) connected.add(key)
                    }
                } catch (_: SecurityException) {
                } catch (_: Exception) {
                }
            }
        } catch (e: Exception) {
            AppLog.w("MainActivity: secondary BT adapter sweep failed: ${e.message}")
        }

        val sorted = byMac.values.sortedWith(
            compareByDescending<BluetoothDevice> { connected.contains(it.address.uppercase(Locale.US)) }
                .thenByDescending { it.address.equals(appSettings.lastConnectedNativeMac, ignoreCase = true) }
                .thenBy { safeDeviceName(it).lowercase(Locale.US) },
        )
        return sorted to connected
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String =
        try { device.name?.takeIf { it.isNotBlank() } ?: device.address } catch (_: SecurityException) { device.address }

    private fun showBluetoothPhonePicker(devices: List<BluetoothDevice>, connectedMacs: Set<String>) {
        pickerDeviceList.removeAllViews()
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        if (devices.isEmpty()) {
            pickerSubtitle.text = "No paired phone found over Bluetooth. Pair your phone in Bluetooth Settings, or tap 'Try Headunit Server' (best between two regular Android devices)."
            pickerDeviceList.addView(TextView(this).apply {
                text = "Tip: Tap (!) on the Android Auto card for step-by-step Headunit Server instructions."
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 13f
                setPadding(dp(8), dp(14), dp(8), dp(14))
            })
        } else {
            pickerSubtitle.text = "Tap your paired Android phone to wake Wireless Android Auto:"
            val lastMac = appSettings.lastConnectedNativeMac.uppercase(Locale.US)
            devices.forEach { dev ->
                val name = safeDeviceName(dev)
                val mac = dev.address
                val isConnected = connectedMacs.contains(mac.uppercase(Locale.US))
                val isLast = lastMac.isNotEmpty() && lastMac == mac.uppercase(Locale.US)

                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_lite_pill)
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(8) }
                    setOnClickListener {
                        toggleOverlay(pickerOverlay, false)
                        wakeNativeAndroidAuto(mac, name)
                    }
                }

                val nameCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                nameCol.addView(TextView(this).apply {
                    text = name
                    setTextColor(Color.parseColor("#F8FAFC"))
                    textSize = 15f
                })
                val sub = when {
                    isConnected -> "Bluetooth Connected · $mac"
                    isLast -> "Last Connected · $mac"
                    else -> "Paired · $mac"
                }
                nameCol.addView(TextView(this).apply {
                    text = sub
                    setTextColor(if (isConnected) Color.parseColor("#34D399") else Color.parseColor("#94A3B8"))
                    textSize = 11.5f
                })
                row.addView(nameCol)
                row.addView(TextView(this).apply {
                    text = "WAKE"
                    setTextColor(Color.parseColor("#34D399"))
                    textSize = 11f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })
                pickerDeviceList.addView(row)
            }
        }
        toggleOverlay(pickerOverlay, true)
    }

    private fun wakeNativeAndroidAuto(mac: String, displayName: String) {
        diagnosticNotice = null
        beginAutoConnect(
            "Native AA wake ($displayName)",
            ConnectionUiMode.PILL,
            "Waking $displayName over Bluetooth → Wi-Fi…",
            AutoConnectProtocol.ANDROID_AUTO,
        )
        ContextCompat.startForegroundService(
            this,
            Intent(this, AapService::class.java).apply {
                action = AapService.ACTION_NATIVE_AA_POKE
                putExtra(AapService.EXTRA_MAC, mac)
                putExtra(AapService.EXTRA_EXPLICIT_PICK, true)
            },
        )
    }

    private fun onCarPlayClicked() {
        diagnosticNotice = null
        if (isCarPlayLive()) {
            openCarPlayProjection()
            return
        }

        appSettings.carPlayNativeEnabled = true
        appSettings.carPlayBoxEnabled = true
        startHeadunitService()

        val usbCount = viewModel.usbDevices.value?.size ?: 0
        if (usbCount == 0) {
            val missing = missingWirelessPermissions(includeBluetooth = true)
            if (missing.isNotEmpty()) {
                setDiagnostic("Grant Bluetooth & Wi-Fi permissions for Wireless CarPlay")
                requestRuntimePermissions()
                return
            }
            if (!wifiOnCached || !btOnCached) {
                setDiagnostic("Turn ON Wi-Fi & Bluetooth for Wireless CarPlay (or plug in USB)")
                return
            }
        }

        beginAutoConnect(
            "Apple CarPlay",
            ConnectionUiMode.PILL,
            if (usbCount > 0) "Checking USB for iPhone / CarPlay…" else "Listening for Wireless CarPlay (pair iPhone via BT)…",
            AutoConnectProtocol.CARPLAY,
        )

        val svc = AapService.instance
        if (svc != null) {
            svc.checkAlreadyConnectedUsb()
            if (CarPlayNativeWiring.enabled(this)) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val started = try {
                        svc.carPlayWirelessManager?.start() == true
                    } catch (e: Exception) {
                        AppLog.w("MainActivity: wireless CarPlay start failed: ${e.message}")
                        false
                    }
                    withContext(Dispatchers.Main) {
                        if (started) {
                            autoConnectStatusText = "Apple CarPlay ready — waiting for iPhone…"
                            renderStatus()
                        } else if (usbCount == 0) {
                            endAutoConnect()
                            setDiagnostic("Wireless CarPlay could not start — tap (!) for setup guide")
                        }
                    }
                }
            }
        } else {
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply {
                    action = AapService.ACTION_CHECK_USB
                    putExtra(AapService.EXTRA_USER_REQUESTED, true)
                },
            )
        }
    }

    // =========================================================================
    // ZERO-ALLOCATION CLOCK TICKER & DIFF-GUARDED RENDERING
    // =========================================================================

    private fun startClockTicker() {
        clockJob?.cancel()
        clockJob = lifecycleScope.launch {
            while (isActive) {
                updateClockIfChanged(force = false)
                // Sleep precisely until the next minute boundary + 50ms (zero wasted per-second wakeups!)
                val nowMs = System.currentTimeMillis()
                val sleepMs = (60_000L - (nowMs % 60_000L)) + 50L
                delay(sleepMs)
            }
        }
    }

    private fun updateClockIfChanged(force: Boolean) {
        val nowMs = System.currentTimeMillis()
        val minuteKey = (nowMs / 60_000L) * 2L + (if (appSettings.clock24Hour) 1L else 0L)
        if (!force && minuteKey == lastRenderedMinuteKey) return
        lastRenderedMinuteKey = minuteKey

        sharedCal.timeInMillis = nowMs
        val hour24 = sharedCal.get(Calendar.HOUR_OF_DAY)
        val minute = sharedCal.get(Calendar.MINUTE)
        val use24 = appSettings.clock24Hour

        val displayHour = if (use24) {
            hour24
        } else {
            when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
        }

        val hStr = if (displayHour < 10) "0$displayHour" else displayHour.toString()
        val mStr = if (minute < 10) "0$minute" else minute.toString()

        if (clockHours.text != hStr) clockHours.text = hStr
        if (clockMinutes.text != mStr) clockMinutes.text = mStr

        if (use24) {
            if (clockAmPm.visibility != View.GONE) clockAmPm.visibility = View.GONE
        } else {
            if (clockAmPm.visibility != View.VISIBLE) clockAmPm.visibility = View.VISIBLE
            val ampm = if (hour24 >= 12) "PM" else "AM"
            if (clockAmPm.text != ampm) clockAmPm.text = ampm
        }

        val dateText = dateFormatter.format(sharedCal.time)
        if (clockDate.text != dateText) clockDate.text = dateText

        updateAthanDisplay(force = force)
    }

    private fun refreshHardwareStatesAsync() {
        lifecycleScope.launch {
            val (w, b) = withContext(Dispatchers.IO) { queryWifiEnabled() to queryBluetoothEnabled() }
            wifiOnCached = w
            btOnCached = b
            renderHardwareChips()
        }
    }

    private fun queryWifiEnabled(): Boolean = try {
        (applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled == true
    } catch (_: Exception) { false }

    private fun queryBluetoothEnabled(): Boolean = try {
        BluetoothHelper.getBluetoothAdapter(this)?.isEnabled == true ||
            (applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled == true
    } catch (_: Exception) { false }

    private fun renderHardwareChips() {
        val usbCount = viewModel.usbDevices.value?.size ?: 0
        styleChip(chipUsb, usbCount > 0, "#34D399")
        styleChip(chipWifi, wifiOnCached, "#38BDF8")
        styleChip(chipBt, btOnCached, "#60A5FA")
        btnRailWifi.alpha = if (wifiOnCached) 1f else 0.45f
        btnRailBt.alpha = if (btOnCached) 1f else 0.45f
    }

    private fun renderStatus() {
        val aaConnected = commManager.isConnected
        val cpLive = isCarPlayLive()
        val usbCount = viewModel.usbDevices.value?.size ?: 0
        val stage = ConnectionStageTracker.stage.value
        val scanning = AapService.scanningState.value
        val connecting = autoConnectInProgress || scanning || stage != null ||
            commManager.connectionState.value is CommManager.ConnectionState.Connecting

        val aaModeLabel = if (appSettings.wifiConnectionMode == WifiLauncherMode.NATIVE) "USB · Native Wi-Fi" else "USB · Headunit Server"
        val nextAaSub = when {
            aaConnected -> "Session Active · Tap to Resume"
            usbCount > 0 -> "USB Device Ready"
            else -> aaModeLabel
        }
        val nextAaBadge = when {
            aaConnected -> "RESUME"
            usbCount > 0 -> "LAUNCH"
            else -> "CONNECT"
        }
        if (aaSubtitle.text != nextAaSub) aaSubtitle.text = nextAaSub
        if (aaBadge.text != nextAaBadge) aaBadge.text = nextAaBadge

        val nextCpSub = when {
            cpLive -> "Session Active · Tap to Resume"
            usbCount > 0 -> "USB Ready · Wireless Standby"
            else -> "USB · Wireless"
        }
        val nextCpBadge = when {
            cpLive -> "RESUME"
            usbCount > 0 -> "LAUNCH"
            else -> "CONNECT"
        }
        if (cpSubtitle.text != nextCpSub) cpSubtitle.text = nextCpSub
        if (cpBadge.text != nextCpBadge) cpBadge.text = nextCpBadge

        val nextText: String
        val nextColor: Int
        val showSpinner: Boolean
        val dotAlpha: Float

        when {
            aaConnected -> {
                nextText = "Android Auto Connected"
                nextColor = Color.parseColor("#34D399")
                showSpinner = false
                dotAlpha = 1f
            }
            cpLive -> {
                nextText = "Apple CarPlay Connected"
                nextColor = Color.parseColor("#38BDF8")
                showSpinner = false
                dotAlpha = 1f
            }
            connecting -> {
                nextText = autoConnectStatusText ?: stageLabel(stage)
                nextColor = Color.parseColor("#E2E8F0")
                showSpinner = true
                dotAlpha = 0.9f
            }
            diagnosticNotice != null -> {
                nextText = diagnosticNotice!!
                nextColor = Color.parseColor("#FBBF24")
                showSpinner = false
                dotAlpha = 0.8f
            }
            else -> {
                nextText = if (usbCount > 0) {
                    "USB device detected — tap to connect"
                } else {
                    "Ready · Tap (!) on either card for setup steps"
                }
                nextColor = Color.parseColor("#94A3B8")
                showSpinner = false
                dotAlpha = 0.6f
            }
        }

        val spinVis = if (showSpinner) View.VISIBLE else View.GONE
        if (statusSpinner.visibility != spinVis) statusSpinner.visibility = spinVis
        if (statusCancel.visibility != spinVis) statusCancel.visibility = spinVis
        if (lastRenderedStatusText != nextText) {
            lastRenderedStatusText = nextText
            statusText.text = nextText
        }
        statusText.setTextColor(nextColor)
        statusDot.alpha = dotAlpha
    }

    private fun stageLabel(stage: ConnectionStage?): String = when (stage) {
        ConnectionStage.WAKING_PHONE -> "Waking phone over Bluetooth…"
        ConnectionStage.CREATING_NETWORK, ConnectionStage.PREPARING_NETWORK -> "Preparing wireless link…"
        ConnectionStage.WAITING_FOR_PHONE -> "Waiting for phone to join…"
        ConnectionStage.SEARCHING -> "Searching for device…"
        ConnectionStage.CONNECTING -> "Establishing projection…"
        else -> "Connecting…"
    }

    private fun styleChip(view: TextView, active: Boolean, activeHex: String) {
        view.setTextColor(if (active) Color.parseColor(activeHex) else Color.parseColor("#64748B"))
        view.alpha = if (active) 1f else 0.65f
    }

    private fun toggleClockFormat() {
        appSettings.clock24Hour = !appSettings.clock24Hour
        refreshSettingsLabels()
        updateClockIfChanged(force = true)
    }

    private fun refreshSettingsLabels() {
        val city = PrayerTimesEngine.cityById(appSettings.athanCityId)
        val offset = appSettings.athanOffsetMinutes
        valClockFormat.text = if (appSettings.clock24Hour) "24-Hour" else "12-Hour"
        valDimmer.text = if (appSettings.ambientDimmer) "On" else "Off"
        valAthanCity.text = "${city.nameEn} · ${city.nameAr}"
        valAthanOffset.text = if (offset == 0) "0 min" else "${if (offset > 0) "+" else ""}$offset min"
        valAthanChime.text = if (appSettings.athanChimeEnabled) "On" else "Off"
        valWirelessMode.text = if (appSettings.wifiConnectionMode == WifiLauncherMode.NATIVE) "Native Wi-Fi" else "Headunit Server"
        valUsbAutoConnect.text = if (appSettings.autoConnectSingleUsbDevice) "Enabled" else "Manual"
        valVideoCodec.text = if (appSettings.videoCodec == "H.265") "H.265 (HEVC)" else "H.264 (Fastest)"
        updateDefaultOsButton()
    }

    private fun applyDimmer(animate: Boolean) {
        if (appSettings.ambientDimmer) {
            dimmerScrim.visibility = View.VISIBLE
            if (animate) {
                dimmerScrim.alpha = 0f
                dimmerScrim.animate().alpha(1f).setDuration(200L).setInterpolator(smoothInterpolator).withLayer().start()
            } else {
                dimmerScrim.alpha = 1f
            }
        } else {
            if (animate) {
                dimmerScrim.animate().alpha(0f).setDuration(160L).setInterpolator(smoothInterpolator).withLayer()
                    .withEndAction { dimmerScrim.visibility = View.GONE }.start()
            } else {
                dimmerScrim.visibility = View.GONE
            }
        }
    }

    private fun toggleOverlay(overlay: View, show: Boolean) {
        overlay.animate().cancel()
        if (show) {
            overlay.visibility = View.VISIBLE
            overlay.alpha = 0f
            overlay.animate().alpha(1f).setDuration(150L).setInterpolator(smoothInterpolator).withLayer().start()
        } else {
            overlay.animate().alpha(0f).setDuration(120L).setInterpolator(smoothInterpolator).withLayer()
                .withEndAction { overlay.visibility = View.GONE }.start()
        }
    }

    private fun animateTap(view: View) {
        view.animate().cancel()
        view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(65L).setInterpolator(smoothInterpolator).withLayer()
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(100L).setInterpolator(smoothInterpolator).withLayer().start()
            }.start()
    }

    private fun setDiagnostic(message: String) {
        diagnosticNotice = message
        renderStatus()
        ToastUtils.showToast(this, message, Toast.LENGTH_LONG, force = true)
    }

    private fun openBluetoothSettings() {
        try {
            startActivity(Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS))
        } catch (_: Exception) {
            ToastUtils.showToast(this, "Open Android Bluetooth Settings to pair your phone", Toast.LENGTH_SHORT, force = true)
        }
    }

    private fun missingWirelessPermissions(includeBluetooth: Boolean): List<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (includeBluetooth && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
    }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

    private fun cancelActiveConnection() {
        diagnosticNotice = null
        endAutoConnect()
        ConnectionStageTracker.clear()
        try {
            ContextCompat.startForegroundService(
                this,
                Intent(this, AapService::class.java).apply { action = AapService.ACTION_CANCEL_WIRELESS },
            )
        } catch (_: Exception) {
        }
        renderStatus()
    }

    private fun isCarPlayLive(): Boolean {
        val svc = AapService.instance ?: return false
        return svc.carPlayBoxManagerIfMade?.isLive == true ||
            svc.carPlayNativeManagerIfMade?.isLive == true ||
            svc.carPlayWirelessManagerIfMade?.isLive == true
    }

    private fun openAndroidAutoProjection() {
        startActivity(Intent(this, AapProjectionActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT) })
    }

    private fun openCarPlayProjection() {
        val intent = if (AapService.instance?.carPlayBoxManagerIfMade?.isLive == true) {
            CarPlayBoxActivity.intent(this)
        } else {
            CarPlayNativeActivity.intent(this)
        }
        startActivity(intent)
    }

    private fun startHeadunitService() {
        try {
            ContextCompat.startForegroundService(this, Intent(this, AapService::class.java))
        } catch (e: Exception) {
            AppLog.w("MainActivity: failed to start AapService: ${e.message}")
        }
    }

    private fun requestRuntimePermissions() {
        val needed = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

        if (needed.isNotEmpty()) {
            hasRequestedPermissionsThisSession = true
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 97)
        } else {
            ToastUtils.showToast(this, "All wireless & audio permissions granted", Toast.LENGTH_SHORT, force = true)
        }
    }

    @JvmOverloads
    fun beginAutoConnect(
        reason: String,
        mode: ConnectionUiMode,
        customStatusText: String? = null,
        protocol: AutoConnectProtocol = AutoConnectProtocol.ANDROID_AUTO,
        statusTextIsWakeClaim: Boolean = false,
    ) {
        AppLog.i("MainActivity: beginAutoConnect($reason, protocol=$protocol)")
        diagnosticNotice = null
        autoConnectInProgress = true
        autoConnectMode = mode
        autoConnectProtocol = protocol
        autoConnectStatusText = customStatusText
        autoConnectStatusIsWakeClaim = statusTextIsWakeClaim
        autoConnectDeadlineElapsed = SystemClock.elapsedRealtime() + 25_000L

        autoConnectWatchdog?.cancel()
        autoConnectWatchdog = lifecycleScope.launch {
            delay(25_000L)
            if (autoConnectInProgress && !commManager.isConnected && !isCarPlayLive()) {
                endAutoConnect()
                diagnosticNotice = "No phone responded — tap (!) on the card for wireless steps"
                renderStatus()
            }
        }
        renderStatus()
    }

    fun endAutoConnect() {
        autoConnectWatchdog?.cancel()
        autoConnectWatchdog = null
        autoConnectInProgress = false
        autoConnectStatusText = null
        autoConnectStatusIsWakeClaim = false
        autoConnectDeadlineElapsed = 0L
        renderStatus()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val source = intent?.getStringExtra(EXTRA_LAUNCH_SOURCE) ?: return
        if (source == LAUNCH_SOURCE_USB) {
            beginAutoConnect("USB attach", ConnectionUiMode.PILL, "Connecting USB device…")
            AapService.instance?.checkAlreadyConnectedUsb()
        } else if (source == LAUNCH_SOURCE_BLUETOOTH) {
            beginAutoConnect("Bluetooth auto-start", ConnectionUiMode.PILL, "Waking wireless projection…")
        }
    }

    private fun applyTurnScreenOn(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_TURN_SCREEN_ON, false) == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setTurnScreenOn(true)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
            }
        }
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyTurnScreenOn(intent)
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
        SettingsActivity.onMainScreenResumed()
        enableImmersiveFullscreen()
        colonAnimator?.start()
        updateClockIfChanged(force = true)
        startClockTicker()
        refreshHardwareStatesAsync()
        refreshDefaultOsStateAsync()
        renderStatus()
    }

    override fun onPause() {
        super.onPause()
        isForeground = false
        stopBluetoothNearbyScan()
        clockJob?.cancel()
        colonAnimator?.pause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (keyListener?.onKeyEvent(event) == true) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        super.onDestroy()
        colonAnimator?.cancel()
        if (isFinishing) ProjectionRaiseGate.noteGone("MainActivity")
        if (isReceiversRegistered) {
            unregisterReceiver(systemStateReceiver)
            isReceiversRegistered = false
        }
    }

    companion object {
        @Volatile var hasRequestedPermissionsThisSession: Boolean = false
        const val EXTRA_LAUNCH_SOURCE = "launch_source"
        const val EXTRA_TURN_SCREEN_ON = "turn_screen_on"
        const val LAUNCH_SOURCE_BLUETOOTH = "Bluetooth auto-start"
        const val LAUNCH_SOURCE_USB = "USB auto-start"
        const val EXTRA_SHOW_DRIVER_SELECTOR = "show_driver_selector"
        const val ACTION_RECREATE_MAIN = "com.andrerinas.openheadunit.ACTION_RECREATE_MAIN"

        @Volatile var autoConnectInProgress: Boolean = false
        @Volatile var autoConnectProtocol: AutoConnectProtocol = AutoConnectProtocol.ANDROID_AUTO
        @Volatile var autoConnectMode: ConnectionUiMode = ConnectionUiMode.PILL
        @Volatile var autoConnectDeadlineElapsed: Long = 0L
        @Volatile var autoConnectStatusText: String? = null
        @Volatile var autoConnectStatusIsWakeClaim: Boolean = false
        @Volatile var hasAdvancedToActiveState: Boolean = false
        @Volatile var isForeground: Boolean = false

        @JvmStatic
        fun overlayOwnsScreen(): Boolean =
            autoConnectInProgress && autoConnectMode == ConnectionUiMode.OVERLAY
    }
}
