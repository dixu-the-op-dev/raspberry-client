package com.raspberry.client.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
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
import com.raspberry.client.data.ModuleConfig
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
import kotlin.math.roundToInt

class HudOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var windowManager: WindowManager? = null
    private val attachedViews = mutableListOf<View>()

    private var fpsTextView: TextView? = null
    private var timerTextView: TextView? = null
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
                // Lightweight UI-thread estimate clamped to display refresh rate
                currentFps = measured.coerceIn(1, displayRefresh)
                fpsTextView?.text = "$currentFps FPS"
                frameCount = 0
                lastFpsSampleNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            val view = timerTextView ?: return
            val elapsedSec = ((SystemClock.elapsedRealtime() - sessionStartElapsed) / 1000L).coerceAtLeast(0L)
            val mins = elapsedSec / 60L
            val secs = elapsedSec % 60L
            val hrs = mins / 60L
            view.text = if (hrs > 0) {
                String.format("%d:%02d:%02d", hrs, mins % 60L, secs)
            } else {
                String.format("%02d:%02d", mins, secs)
            }
            mainHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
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

        val enabledModules = state.modules.filter { it.enabled }
        val fpsMod = enabledModules.firstOrNull { it.id == "fps_counter" }
        val timerMod = enabledModules.firstOrNull { it.id == "session_timer" }
        val keystrokesMod = enabledModules.firstOrNull { it.id == "keystrokes" }
        val crosshairMod = enabledModules.firstOrNull { it.id == "reach_display" }

        // Group corner pills cleanly so multiple pills at the same corner never overlap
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

        if (fpsMod != null) {
            val pill = createTextPill(
                initialText = "${getDisplayRefreshRate().roundToInt()} FPS",
                scale = fpsMod.scale,
                alpha = (fpsMod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#E11D62")
            )
            fpsTextView = pill.findViewWithTag("label")
            val container = cornerContainer(fpsMod.position)
            container.addView(pill, pillMarginParams())
            startFpsCallback()
        }

        if (timerMod != null) {
            val pill = createTextPill(
                initialText = "00:00",
                scale = timerMod.scale,
                alpha = (timerMod.opacity * globalOpacity).coerceIn(0.2f, 1.0f),
                accentDotColor = Color.parseColor("#38BDF8")
            )
            timerTextView = pill.findViewWithTag("label")
            val container = cornerContainer(timerMod.position)
            container.addView(pill, pillMarginParams())
            mainHandler.post(timerRunnable)
        }

        if (keystrokesMod != null) {
            val widget = createKeystrokesView(
                scale = keystrokesMod.scale,
                alpha = (keystrokesMod.opacity * globalOpacity).coerceIn(0.2f, 1.0f)
            )
            val container = cornerContainer(keystrokesMod.position)
            container.addView(widget, pillMarginParams())
        }

        for ((position, container) in cornerGroups) {
            val lp = createPassiveLayoutParams(
                gravity = toGravity(position),
                xMarginDp = 12,
                yMarginDp = 12
            )
            try {
                wm.addView(container, lp)
                attachedViews.add(container)
            } catch (_: Exception) {
                // Ignore if permission revoked mid-run
            }
        }

        if (crosshairMod != null) {
            val dot = createCrosshairDot(
                scale = crosshairMod.scale,
                alpha = (crosshairMod.opacity * globalOpacity).coerceIn(0.2f, 1.0f)
            )
            val lp = createPassiveLayoutParams(
                gravity = Gravity.CENTER,
                xMarginDp = 0,
                yMarginDp = 0
            )
            try {
                wm.addView(dot, lp)
                attachedViews.add(dot)
            } catch (_: Exception) {
                // Ignore if permission revoked mid-run
            }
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

            val wRow = keyCell("W")
            addView(wRow, LinearLayout.LayoutParams(cellSize, cellSize).apply {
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

    private fun createPassiveLayoutParams(
        gravity: Int,
        xMarginDp: Int,
        yMarginDp: Int
    ): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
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
        mainHandler.removeCallbacks(timerRunnable)
        fpsTextView = null
        timerTextView = null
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
