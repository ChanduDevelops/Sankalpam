package com.personal.sankalpam

import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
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
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TimerOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    private var windowManager: WindowManager? = null
    private var pillView: LinearLayout? = null
    private var isDismissing = false
    private var timeTextView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
        attachOrUpdateOverlay()
        observeTimers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!canShowOverlay(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val preview = Prefs.isLivePillPreview(this)
        val hasRunning = TimerManager.get(this).timers.value.any { it.isRunning }
        if (!preview && (!Prefs.isLivePillEnabled(this) || !hasRunning)) {
            dismissWithAnimation()
            return START_NOT_STICKY
        }
        attachOrUpdateOverlay()
        updatePillText(TimerManager.get(this).timers.value)
        return START_STICKY
    }

    override fun onDestroy() {
        collectorJob?.cancel()
        scope.cancel()
        pillView?.let { runCatching { windowManager?.removeView(it) } }
        pillView = null
        timeTextView = null
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "Live Pill Overlay", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(ch)
        }
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Live timer pill active")
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun observeTimers() {
        collectorJob?.cancel()
        collectorJob = scope.launch {
            TimerManager.get(this@TimerOverlayService).timers.collect { list ->
                val preview = Prefs.isLivePillPreview(this@TimerOverlayService)
                val hasRunning = list.any { it.isRunning }
                if (!preview && (!Prefs.isLivePillEnabled(this@TimerOverlayService) || !hasRunning)) {
                    dismissWithAnimation()
                } else {
                    updatePillText(list)
                }
            }
        }
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics).toInt()

    private fun attachOrUpdateOverlay() {
        val widthPx = dpToPx(Prefs.getPillWidthDp(this))
        val heightPx = dpToPx(Prefs.getPillHeightDp(this))
        val xPx = dpToPx(Prefs.getPillOffsetX(this))
        val yPx = dpToPx(Prefs.getPillOffsetY(this))

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = heightPx / 2f
            setColor(Color.BLACK)
            setStroke(dpToPx(1f), Color.argb(60, 255, 255, 255))
        }

        if (pillView == null) {
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = bg
                val padH = dpToPx(12f)
                setPadding(padH, 0, padH, 0)
                setOnClickListener {
                    val open = Intent(this@TimerOverlayService, MainActivity::class.java).apply {
                        putExtra("tab", 2)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    PendingIntent.getActivity(
                        this@TimerOverlayService,
                        9100,
                        open,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    ).send()
                }
            }

            val icon = ImageView(this).apply {
                setImageResource(R.drawable.ic_launcher_foreground)
                val iconSize = (heightPx * 0.62f).toInt().coerceAtLeast(dpToPx(16f))
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
            }

            val spacer = android.widget.Space(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            }

            val tv = TextView(this).apply {
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                text = "05:00"
            }

            container.addView(icon)
            container.addView(spacer)
            container.addView(tv)

            val lp = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = xPx
                y = yPx
            }

            windowManager?.addView(container, lp)
            container.pivotX = widthPx / 2f
            container.pivotY = heightPx / 2f
            container.scaleX = 0.25f
            container.scaleY = 0.6f
            container.alpha = 0f
            container.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(320L)
                .setInterpolator(OvershootInterpolator(1.3f))
                .start()
            pillView = container
            timeTextView = tv
            layoutParams = lp
        } else {
            pillView?.background = bg
            layoutParams?.let { lp ->
                lp.width = widthPx
                lp.height = heightPx
                lp.x = xPx
                lp.y = yPx
                runCatching { windowManager?.updateViewLayout(pillView, lp) }
            }
        }
    }

    private fun dismissWithAnimation() {
        val view = pillView
        if (view == null) {
            stopSelf()
            return
        }
        if (isDismissing) return
        isDismissing = true
        view.animate().cancel()
        view.animate()
            .scaleX(0.25f)
            .scaleY(0.6f)
            .alpha(0f)
            .setDuration(200L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction { stopSelf() }
            .start()
    }

    private fun updatePillText(timers: List<TimerItem>) {
        val active = timers.filter { it.isRunning }.minByOrNull { it.endTimestamp }
        timeTextView?.text = if (active != null) {
            formatDurationSeconds(active.remainingSeconds)
        } else {
            "05:00"
        }
    }

    companion object {
        private const val CHANNEL_ID = "sankalpam_live_pill"
        private const val NOTIF_ID = 9009

        fun canShowOverlay(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

        fun sync(ctx: Context, hasRunning: Boolean = TimerManager.get(ctx).timers.value.any { it.isRunning }) {
            val preview = Prefs.isLivePillPreview(ctx)
            val enabled = Prefs.isLivePillEnabled(ctx)

            val shouldRun = canShowOverlay(ctx) && (preview || (enabled && hasRunning))
            val intent = Intent(ctx, TimerOverlayService::class.java)
            if (shouldRun) {
                runCatching { ctx.startForegroundService(intent) }
            } else {
                ctx.stopService(intent)
            }
        }
    }
}