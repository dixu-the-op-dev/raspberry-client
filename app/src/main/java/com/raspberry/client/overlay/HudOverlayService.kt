package com.raspberry.client.overlay

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.raspberry.client.MainActivity
import com.raspberry.client.R
import com.raspberry.client.RaspberryApp
import com.raspberry.client.data.HudPosition
import com.raspberry.client.data.LauncherState
import com.raspberry.client.util.PackageUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class HudOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var windowManager: WindowManager? = null
    private var activityManager: ActivityManager? = null
    private var connectivityManager: ConnectivityManager? = null
    private val attachedViews = mutableListOf<View>()

    private var fpsTextView: TextView? = null
    private var timerTextView: TextView? = null
    private var ramTextView: TextView? = null
    private var batteryTextView: TextView? = null
    private var clockTextView: TextView? = null
    private var networkTextView: TextView? = null
    private var storageTextView: TextView? = null

    private var sessionStartElapsed = 0L
    private var frameCount = 0
    private var lastFpsSampleNs = 0L
    private var currentFps = 60
    private var choreographerActive = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!choreographerActive) return
            if (lastFpsSampleNs == 0L) {
                lastFpsSampleNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - lastFpsSampleNs
            if (elapsedNs >= 1_000_000_000L) {
                val measured = ((frameCount * 1_000_000_000.0) / elapsedNs).roundToInt()
                val displayRefresh = getDisplayRefreshRate().roundToInt().coerceAtLeast(30)
                currentFps = measured.coerceIn(1, displayRefresh)
                fpsTextView?.text = "$currentFps FPS"
                frameCount = 0
                lastFpsSampleNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val secondTickRunnable = object : Runnable {
        override fun run() {
            timerTextView?.let { view ->
                val elapsedSec = ((SystemClock.elapsedRealtime() - sessionStartElapsed) / 1000L).coerceAtLeast(0L)
                val mins = elapsedSec / 60L
                val secs = elapsedSec % 60L
                val hrs = mins / 60L
                view.text = if (hrs > 0) {
                    String.format(Locale.US, "%d:%02d:%02d", hrs, mins % 60L, secs)
                } else {
                    String.format(Locale.US, "%02d:%02d", mins, secs)
                }
            }
            clockTextView?.let { view ->
                view.text = clockFormat.format(Date())
            }
            if (timerTextView != null || clockTextView != null) {
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val systemStatsRunnable = object : Runnable {
        override fun run() {
            ramTextView?.text = readFreeRamLabel()
            batteryTextView?.text = readBatteryTempLabel()
            networkTextView?.text = readNetworkLabel()
            storageTextView?.text = readFreeStorageLabel()
            if (ramTextView != null || batteryTextView != null || networkTextView != null || storageTextView != null) {
                mainHandler.postDelayed(this, 3000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        sessionStartElapsed = SystemClock.elapsedRealtime()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!PackageUtils.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()
        _isRunning.value = true

        serviceScope.launch {
            val repo = (application as RaspberryApp).repository
            repo.stateFlow.collectLatest { state ->
                renderOverlays(state)
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        stopCallbacks()
        clearOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.hud_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.hud_notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, HudOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.hud_notification_title))
            .setContentText(getString(R.string.hud_notification_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.hud_action_stop), stopPending)
            .build()
    }

    private fun renderOverlays(state: LauncherState) {
        stopCallbacks()
        clearOverlays()

        val wm = windowManager ?: return
        val globalOpacity = state.settings.overlayOpacity.coerceIn(0.2f, 1.0f)
        val enabled = state.modules.filter { it.enabled }.associateBy { it.id }

        val keepAwake = enabled.containsKey("keep_awake")
        var keepAwakeApplied = false

        val cornerGroups = mutableMapOf<HudPosition, LinearLayout>()
        fun cornerContainer(position: HudPosition): LinearLayout {
            return cornerGroups.getOrPut(position) {
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = when (position) {
                        HudPosition.TOP_LEFT, HudPosition.BOTTOM_LEFT -> Gravity.START
                        HudPosition.TOP_RIGHT, HudPosition.BOTTOM_RIGHT -> Gravity.END
                    }
                }
            }
        }

        enabled["fps_counter"]?.let { mod ->
            val pill = createTextPill(
                initialText = "${getDisplayRefreshRate().roundToInt()} FPS",
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#E11D62")
            )
            fpsTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
            startFpsCallback()
        }

        enabled["session_timer"]?.let { mod ->
            val pill = createTextPill(
                initialText = "00:00",
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#38BDF8")
            )
            timerTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["ram_monitor"]?.let { mod ->
            val pill = createTextPill(
                initialText = readFreeRamLabel(),
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#34D399")
            )
            ramTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["battery_temp"]?.let { mod ->
            val pill = createTextPill(
                initialText = readBatteryTempLabel(),
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#FBBF24")
            )
            batteryTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["clock_pill"]?.let { mod ->
            val pill = createTextPill(
                initialText = clockFormat.format(Date()),
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#A78BFA")
            )
            clockTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["network_status"]?.let { mod ->
            val pill = createTextPill(
                initialText = readNetworkLabel(),
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#2DD4BF")
            )
            networkTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["free_storage"]?.let { mod ->
            val pill = createTextPill(
                initialText = readFreeStorageLabel(),
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#FB923C")
            )
            storageTextView = pill.findViewWithTag("label")
            cornerContainer(mod.position).addView(pill, pillMarginParams())
        }

        enabled["keystrokes"]?.let { mod ->
            val widget = createKeystrokesView(
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f)
            )
            cornerContainer(mod.position).addView(widget, pillMarginParams())
        }

        if (timerTextView != null || clockTextView != null) {
            mainHandler.post(secondTickRunnable)
        }
        if (ramTextView != null || batteryTextView != null || networkTextView != null || storageTextView != null) {
            mainHandler.post(systemStatsRunnable)
        }

        for ((position, container) in cornerGroups) {
            val lp = createPassiveLayoutParams(
                gravity = toGravity(position),
                xMarginDp = 12,
                yMarginDp = 12,
                keepScreenOn = keepAwake && !keepAwakeApplied
            )
            if (keepAwake) keepAwakeApplied = true
            safeAddView(wm, container, lp)
        }

        enabled["reach_display"]?.let { mod ->
            val dot = createCrosshairDot(
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f)
            )
            val lp = createPassiveLayoutParams(
                gravity = Gravity.CENTER,
                xMarginDp = 0,
                yMarginDp = 0,
                keepScreenOn = keepAwake && !keepAwakeApplied
            )
            if (keepAwake) keepAwakeApplied = true
            safeAddView(wm, dot, lp)
        }

        enabled["crosshair_plus"]?.let { mod ->
            val plus = createCrosshairPlus(
                scale = mod.scale,
                alpha = (mod.opacity * globalOpacity).coerceIn(0.2f, 1.0f)
            )
            val lp = createPassiveLayoutParams(
                gravity = Gravity.CENTER,
                xMarginDp = 0,
                yMarginDp = 0,
                keepScreenOn = keepAwake && !keepAwakeApplied
            )
            if (keepAwake) keepAwakeApplied = true
            safeAddView(wm, plus, lp)
        }

        if (keepAwake && !keepAwakeApplied) {
            val anchor = View(this)
            val lp = createPassiveLayoutParams(
                gravity = Gravity.TOP or Gravity.START,
                xMarginDp = 0,
                yMarginDp = 0,
                keepScreenOn = true
            ).apply {
                width = 1
                height = 1
            }
            safeAddView(wm, anchor, lp)
        }
    }

    private fun safeAddView(wm: WindowManager, view: View, lp: WindowManager.LayoutParams) {
        try {
            wm.addView(view, lp)
            attachedViews.add(view)
        } catch (_: Exception) {
            // Permission may have been revoked mid-run
        }
    }

    private fun readFreeRamLabel(): String {
        val am = activityManager ?: return "RAM --"
        return try {
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val freeMb = info.availMem / (1024L * 1024L)
            "${freeMb} MB Free"
        } catch (_: Exception) {
            "RAM --"
        }
    }

    private fun readBatteryTempLabel(): String {
        return try {
            val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else -1
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = (tempTenths / 10f).roundToInt()
            if (pct >= 0 && tempTenths > 0) "$pct% • ${tempC}°C" else if (pct >= 0) "$pct%" else "BAT --"
        } catch (_: Exception) {
            "BAT --"
        }
    }

    private fun readNetworkLabel(): String {
        val cm = connectivityManager ?: return "Net --"
        return try {
            val network = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cell"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Online"
            }
        } catch (_: Exception) {
            "Net --"
        }
    }

    private fun readFreeStorageLabel(): String {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            String.format(Locale.US, "%.1f GB Free", freeGb)
        } catch (_: Exception) {
            "Disk --"
        }
    }

    private fun createTextPill(
        initialText: String,
        scale: Float,
        alpha: Float,
        accentDotColor: Int
    ): LinearLayout {
        val clampedScale = scale.coerceIn(0.6f, 1.4f)
        val padH = dp((10 * clampedScale).roundToInt())
        val padV = dp((5 * clampedScale).roundToInt())
        val radius = dp((14 * clampedScale).roundToInt()).toFloat()

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            this.alpha = alpha
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.parseColor("#C7181C26"))
                setStroke(dp(1), Color.parseColor("#1FFFFFFF"))
            }

            val dotSize = dp((6 * clampedScale).roundToInt()).coerceAtLeast(dp(4))
            val dot = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(accentDotColor)
                }
            }
            addView(dot, LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = dp((6 * clampedScale).roundToInt())
            })

            val text = TextView(context).apply {
                tag = "label"
                text = initialText
                setTextColor(Color.parseColor("#F8FAFC"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f * clampedScale)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                fontFeatureSettings = "tnum"
            }
            addView(text)
        }
    }

    private fun createKeystrokesView(scale: Float, alpha: Float): LinearLayout {
        val clampedScale = scale.coerceIn(0.6f, 1.4f)
        val cellSize = dp((26 * clampedScale).roundToInt())
        val gap = dp((3 * clampedScale).roundToInt())

        fun keyCell(label: String): TextView {
            return TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#F8FAFC"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * clampedScale)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp((6 * clampedScale).roundToInt()).toFloat()
                    setColor(Color.parseColor("#B8181C26"))
                    setStroke(dp(1), Color.parseColor("#22FFFFFF"))
                }
            }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            this.alpha = alpha

            addView(keyCell("W"), LinearLayout.LayoutParams(cellSize, cellSize).apply {
                bottomMargin = gap
            })

            val bottomRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(keyCell("A"), LinearLayout.LayoutParams(cellSize, cellSize).apply {
                    marginEnd = gap
                })
                addView(keyCell("S"), LinearLayout.LayoutParams(cellSize, cellSize).apply {
                    marginEnd = gap
                })
                addView(keyCell("D"), LinearLayout.LayoutParams(cellSize, cellSize))
            }
            addView(bottomRow)
        }
    }

    private fun createCrosshairDot(scale: Float, alpha: Float): FrameLayout {
        val clampedScale = scale.coerceIn(0.6f, 1.4f)
        val outerSize = dp((8 * clampedScale).roundToInt()).coerceAtLeast(dp(5))
        val innerSize = dp((4 * clampedScale).roundToInt()).coerceAtLeast(dp(3))

        return FrameLayout(this).apply {
            this.alpha = alpha
            val ring = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#E11D62"))
                    setStroke(dp(1), Color.parseColor("#CCF8FAFC"))
                }
            }
            addView(ring, FrameLayout.LayoutParams(outerSize, outerSize, Gravity.CENTER))
            val core = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#F8FAFC"))
                }
            }
            addView(core, FrameLayout.LayoutParams(innerSize, innerSize, Gravity.CENTER))
        }
    }

    private fun createCrosshairPlus(scale: Float, alpha: Float): FrameLayout {
        val clampedScale = scale.coerceIn(0.6f, 1.4f)
        val armLength = dp((14 * clampedScale).roundToInt()).coerceAtLeast(dp(8))
        val thickness = dp(2).coerceAtLeast(2)

        return FrameLayout(this).apply {
            this.alpha = alpha
            val hBar = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = thickness.toFloat()
                    setColor(Color.parseColor("#F8FAFC"))
                    setStroke(1, Color.parseColor("#99000000"))
                }
            }
            val vBar = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = thickness.toFloat()
                    setColor(Color.parseColor("#F8FAFC"))
                    setStroke(1, Color.parseColor("#99000000"))
                }
            }
            addView(hBar, FrameLayout.LayoutParams(armLength, thickness, Gravity.CENTER))
            addView(vBar, FrameLayout.LayoutParams(thickness, armLength, Gravity.CENTER))
        }
    }

    private fun createPassiveLayoutParams(
        gravity: Int,
        xMarginDp: Int,
        yMarginDp: Int,
        keepScreenOn: Boolean = false
    ): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (keepScreenOn) {
            flags = flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = dp(xMarginDp)
            y = dp(yMarginDp)
        }
    }

    private fun toGravity(position: HudPosition): Int = when (position) {
        HudPosition.TOP_LEFT -> Gravity.TOP or Gravity.START
        HudPosition.TOP_RIGHT -> Gravity.TOP or Gravity.END
        HudPosition.BOTTOM_LEFT -> Gravity.BOTTOM or Gravity.START
        HudPosition.BOTTOM_RIGHT -> Gravity.BOTTOM or Gravity.END
    }

    private fun pillMarginParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(6)
        }
    }

    private fun startFpsCallback() {
        choreographerActive = true
        frameCount = 0
        lastFpsSampleNs = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopCallbacks() {
        choreographerActive = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        mainHandler.removeCallbacks(secondTickRunnable)
        mainHandler.removeCallbacks(systemStatsRunnable)
        fpsTextView = null
        timerTextView = null
        ramTextView = null
        batteryTextView = null
        clockTextView = null
        networkTextView = null
        storageTextView = null
    }

    private fun clearOverlays() {
        val wm = windowManager ?: return
        for (view in attachedViews) {
            try {
                wm.removeViewImmediate(view)
            } catch (_: Exception) {
                // Already detached
            }
        }
        attachedViews.clear()
    }

    private fun getDisplayRefreshRate(): Float {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.refreshRate ?: 60f
            } else {
                @Suppress("DEPRECATION")
                windowManager?.defaultDisplay?.refreshRate ?: 60f
            }
        } catch (_: Exception) {
            60f
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).roundToInt()
    }

    companion object {
        private const val CHANNEL_ID = "raspberry_hud_channel"
        private const val NOTIFICATION_ID = 1042
        private const val ACTION_STOP = "com.raspberry.client.action.STOP_HUD"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!PackageUtils.canDrawOverlays(context)) return false
            val intent = Intent(context, HudOverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            val intent = Intent(context, HudOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
            _isRunning.value = false
        }
    }
}
