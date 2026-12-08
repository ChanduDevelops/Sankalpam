package com.personal.sankalpam

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TimerOverlayService : Service() {

    private var barView: ProgressBarOverlayView? = null
    private var activeStyle: LiveIndicatorStyle? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    private var windowManager: WindowManager? = null
    private var ringView: CameraRingView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isDismissing = false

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
        isDismissing = false
        attachOrUpdateOverlay()
        updateRingProgress(TimerManager.get(this).timers.value)
        return START_STICKY
    }

    override fun onDestroy() {
        collectorJob?.cancel()
        scope.cancel()
        ringView?.let { runCatching { windowManager?.removeView(it) } }
        ringView = null
        barView?.let { runCatching { windowManager?.removeView(it) } }
        barView = null
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "Timer Progress Ring Overlay", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(ch)
        }
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sankalpam)
            .setContentTitle("Timer progress ring active")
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
                    isDismissing = false
                    updateRingProgress(list)
                }
            }
        }
    }

    private fun dpToPx(dp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)

    private fun resolveRingColor(): Int = when (Prefs.getRingColorMode(this)) {
        RingColorMode.BLACK -> Color.BLACK
        RingColorMode.WHITE -> Color.WHITE
        RingColorMode.ACCENT -> Prefs.getAccent(this).colorValue.toInt()
        RingColorMode.AUTO -> {
            val isDark = when (Prefs.getTheme(this)) {
                AppTheme.LIGHT -> false
                AppTheme.DARK, AppTheme.AMOLED -> true
                AppTheme.SYSTEM -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                        Configuration.UI_MODE_NIGHT_YES
            }
            if (isDark) Color.WHITE else Color.BLACK
        }
    }

    private fun attachOrUpdateOverlay() {
        val style = Prefs.getLiveIndicatorStyle(this)
        val color = resolveRingColor()

        // Remove old view if user switched between Ring and Bar
        if (activeStyle != null && activeStyle != style) {
            ringView?.let { runCatching { windowManager?.removeView(it) } }
            ringView = null
            barView?.let { runCatching { windowManager?.removeView(it) } }
            barView = null
            layoutParams = null
        }
        activeStyle = style

        if (style == LiveIndicatorStyle.RING) {
            val sizePx = dpToPx(Prefs.getRingSizeDp(this)).toInt()
            val strokePx = dpToPx(Prefs.getRingStrokeDp(this))
            val xPx = dpToPx(Prefs.getPillOffsetX(this)).toInt()
            val yPx = dpToPx(Prefs.getPillOffsetY(this)).toInt()

            if (ringView == null) {
                val view = CameraRingView(this).apply {
                    ringColor = color
                    strokeWidthPx = strokePx
                    setOnClickListener {
                        val open = Intent(this@TimerOverlayService, MainActivity::class.java).apply {
                            putExtra("tab", 2)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(open)
                    }
                }
                val lp = WindowManager.LayoutParams(
                    sizePx,
                    sizePx,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    x = xPx
                    y = yPx
                }
                windowManager?.addView(view, lp)
                ringView = view
                layoutParams = lp
            } else {
                ringView?.apply {
                    ringColor = color
                    strokeWidthPx = strokePx
                    invalidate()
                }
                layoutParams?.let { lp ->
                    lp.width = sizePx
                    lp.height = sizePx
                    lp.x = xPx
                    lp.y = yPx
                    runCatching { windowManager?.updateViewLayout(ringView, lp) }
                }
            }
        } else {
            val widthPx = (resources.displayMetrics.widthPixels * (Prefs.getBarWidthPercent(this) / 100f)).toInt().coerceAtLeast(20)
            val heightPx = dpToPx(Prefs.getBarHeightDp(this)).toInt().coerceAtLeast(2)

            if (barView == null) {
                val view = ProgressBarOverlayView(this).apply {
                    barColor = color
                }
                val lp = WindowManager.LayoutParams(
                    widthPx,
                    heightPx,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    x = 0
                    y = 0
                }
                windowManager?.addView(view, lp)
                barView = view
                layoutParams = lp
            } else {
                barView?.apply {
                    barColor = color
                    invalidate()
                }
                layoutParams?.let { lp ->
                    lp.width = widthPx
                    lp.height = heightPx
                    lp.x = 0
                    lp.y = 0
                    runCatching { windowManager?.updateViewLayout(barView, lp) }
                }
            }
        }
    }
    private fun updateRingProgress(timers: List<TimerItem>) {
        val active = timers.filter { it.isRunning }.minByOrNull { it.endTimestamp }
        val progress = when {
            active != null && active.totalDurationSeconds > 0 ->
                (active.remainingSeconds.toFloat() / active.totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
            Prefs.isLivePillPreview(this) -> 0.75f
            else -> 0f
        }
        val color = resolveRingColor()
        ringView?.apply {
            this.progress = progress
            ringColor = color
            invalidate()
        }
        barView?.apply {
            this.progress = progress
            barColor = color
            invalidate()
        }
    }
    private fun dismissWithAnimation() {
        val view: View? = ringView ?: barView

        if (view == null) {
            stopSelf()
            return
        }
        if (isDismissing) return
        isDismissing = true
        view.animate().cancel()
        view.animate()
            .scaleX(0.4f)
            .scaleY(0.4f)
            .alpha(0f)
            .setDuration(180L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction { stopSelf() }
            .start()
    }

    private class CameraRingView(context: Context) : View(context) {
        var progress: Float = 1f
        var ringColor: Int = Color.WHITE
        var strokeWidthPx: Float = 8f

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val oval = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val pad = strokeWidthPx / 2f + 2f
            val side = minOf(width, height).toFloat()
            val left = (width - side) / 2f + pad
            val top = (height - side) / 2f + pad
            oval.set(left, top, left + side - pad * 2f, top + side - pad * 2f)

            trackPaint.strokeWidth = strokeWidthPx
            trackPaint.color = Color.argb(50, Color.red(ringColor), Color.green(ringColor), Color.blue(ringColor))
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)

            arcPaint.strokeWidth = strokeWidthPx
            arcPaint.color = ringColor
            canvas.drawArc(oval, -90f, -(progress * 360f), false, arcPaint)
        }
    }

    private class ProgressBarOverlayView(context: Context) : View(context) {
        var progress: Float = 1f
        var barColor: Int = Color.WHITE

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val radius = h / 2f

            trackPaint.color = Color.argb(50, Color.red(barColor), Color.green(barColor), Color.blue(barColor))
            canvas.drawRoundRect(0f, 0f, w, h, radius, radius, trackPaint)

            val fillW = (w * progress.coerceIn(0f, 1f))
            if (fillW > 0f) {
                fillPaint.color = barColor
                canvas.drawRoundRect(0f, 0f, fillW, h, radius, radius, fillPaint)
            }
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