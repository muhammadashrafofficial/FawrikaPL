package com.example.fawrikapl.core.overlay

import android.annotation.SuppressLint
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
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.fawrikapl.R
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.isFinished
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class LiveMatchOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: LinearLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var scoreTextView: TextView? = null
    private var statusTextView: TextView? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pollingJob: Job? = null

    private var fixtureId: Int = -1
    private var eventId: Int = -1
    private var homeShort: String = "HOM"
    private var awayShort: String = "AWY"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        fixtureId = intent?.getIntExtra(EXTRA_FIXTURE_ID, -1) ?: -1
        eventId = intent?.getIntExtra(EXTRA_EVENT_ID, -1) ?: -1
        homeShort = intent?.getStringExtra(EXTRA_HOME_SHORT) ?: "HOM"
        awayShort = intent?.getStringExtra(EXTRA_AWAY_SHORT) ?: "AWY"
        val initialHomeScore = intent?.getIntExtra(EXTRA_HOME_SCORE, 0) ?: 0
        val initialAwayScore = intent?.getIntExtra(EXTRA_AWAY_SCORE, 0) ?: 0
        val initialStatus = intent?.getStringExtra(EXTRA_STATUS_TEXT) ?: "LIVE"

        startAsForeground()

        if (overlayView == null) {
            showFloatingWidget(initialHomeScore, initialAwayScore, initialStatus)
        } else {
            updateWidgetUi(initialHomeScore, initialAwayScore, initialStatus)
        }

        if (isFingerDragging) {
            moveToFingerCoordinates(pendingDragX, pendingDragY, elevated = true)
        }

        startLiveScorePolling()
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val manager = ContextCompat.getSystemService(this, NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Live Match Floating Widget",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingLaunch = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fawrika)
            .setContentTitle("$homeShort vs $awayShort")
            .setContentText("تتبع مباشر للمباراة على الشاشة الرئيسية")
            .setOngoing(true)
            .setContentIntent(pendingLaunch)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingWidget(homeScore: Int, awayScore: Int, statusText: String) {
        windowManager = ContextCompat.getSystemService(this, WindowManager::class.java)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(140)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(50).toFloat()
                setColor(Color.parseColor("#E60F171A"))
                setStroke(dp(1.5f), Color.parseColor("#00FF87"))
            }
            elevation = dp(10).toFloat()
        }

        val statusBadge = TextView(this).apply {
            text = statusText
            setTextColor(Color.parseColor("#0B1416"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(7), dp(2), dp(7), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#00FF87"))
            }
        }
        statusTextView = statusBadge

        val scoreTv = TextView(this).apply {
            text = "$homeShort  $homeScore - $awayScore  $awayShort"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, dp(10), 0)
        }
        scoreTextView = scoreTv

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#B0BEC5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val size = dp(24)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#26FFFFFF"))
            }
            setOnClickListener { stopSelf() }
        }

        container.addView(statusBadge)
        container.addView(scoreTv)
        container.addView(closeBtn)

        // تحريك الويدجت لاحقاً على الشاشة الرئيسية أو الفتح عند الضغط
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager?.updateViewLayout(container, params)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            startActivity(launch)
                        }
                    }
                    true
                }

                else -> false
            }
        }

        overlayView = container
        overlayParams = params

        if (isFingerDragging) {
            container.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            params.x = (pendingDragX - container.measuredWidth / 2f).toInt()
            params.y = (pendingDragY - container.measuredHeight - dp(14)).toInt()
            container.scaleX = 1.08f
            container.scaleY = 1.08f
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        try {
            windowManager?.addView(container, params)
        } catch (_: Exception) {
            stopSelf()
        }

    }

    private fun moveToFingerCoordinates(screenX: Float, screenY: Float, elevated: Boolean) {
        val view = overlayView ?: return
        val params = overlayParams ?: return
        if (!view.isAttachedToWindow) return

        val width = if (view.width > 0) view.width else {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            view.measuredWidth
        }
        val height = if (view.height > 0) view.height else view.measuredHeight

        // توسيط الكبسولة أفقياً ورفعها قليلاً فوق طرف الإصبع حتى تظل النتيجة واضحة أثناء السحب
        params.x = (screenX - width / 2f).toInt()
        params.y = (screenY - height - dp(14)).toInt()

        val targetScale = if (elevated) 1.08f else 1.0f
        if (view.scaleX != targetScale) {
            view.animate().scaleX(targetScale).scaleY(targetScale).setDuration(90).start()
        }

        windowManager?.updateViewLayout(view, params)
    }

    private fun settleAfterDrop() {
        val view = overlayView ?: return
        if (!view.isAttachedToWindow) return
        view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(120).start()
    }

    private fun startLiveScorePolling() {
        pollingJob?.cancel()
        if (fixtureId <= 0 || eventId <= 0) return

        pollingJob = serviceScope.launch {
            while (isActive) {
                delay(30_000L)
                try {
                    val fixtures = withContext(Dispatchers.IO) {
                        FixturesRepository.getGameweek(eventId, force = true)
                    }
                    val match = fixtures.firstOrNull { it.id == fixtureId } ?: continue
                    val hScore = match.teamHScore ?: 0
                    val aScore = match.teamAScore ?: 0
                    val statusLabel = when {
                        match.isFinished -> "FT"
                        match.started == true -> "LIVE"
                        else -> "SOON"
                    }
                    updateWidgetUi(hScore, aScore, statusLabel)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun updateWidgetUi(homeScore: Int, awayScore: Int, statusText: String) {
        scoreTextView?.text = "$homeShort  $homeScore - $awayScore  $awayShort"
        statusTextView?.text = statusText
    }

    private fun dp(value: Number): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        isFingerDragging = false
        pollingJob?.cancel()
        serviceScope.cancel()
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager?.removeView(view)
            }
        }
        overlayView = null
        overlayParams = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "live_match_overlay_channel"
        private const val NOTIFICATION_ID = 9042

        const val ACTION_STOP = "com.example.fawrikapl.ACTION_STOP_OVERLAY"
        const val EXTRA_FIXTURE_ID = "extra_fixture_id"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_HOME_SHORT = "extra_home_short"
        const val EXTRA_AWAY_SHORT = "extra_away_short"
        const val EXTRA_HOME_SCORE = "extra_home_score"
        const val EXTRA_AWAY_SCORE = "extra_away_score"
        const val EXTRA_STATUS_TEXT = "extra_status_text"

        @Volatile
        private var activeInstance: LiveMatchOverlayService? = null

        @Volatile
        private var isFingerDragging: Boolean = false

        @Volatile
        private var pendingDragX: Float = 0f

        @Volatile
        private var pendingDragY: Float = 0f

        /** يبدأ السحب الفوري عند الضغط المطول ويظهر الويدجت تحت الإصبع مباشرة */
        fun startDraggingMatch(
            context: Context,
            fixtureId: Int,
            eventId: Int,
            homeShort: String,
            awayShort: String,
            homeScore: Int,
            awayScore: Int,
            statusText: String,
            startScreenX: Float,
            startScreenY: Float
        ): Boolean {
            if (!Settings.canDrawOverlays(context)) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return false
            }

            isFingerDragging = true
            pendingDragX = startScreenX
            pendingDragY = startScreenY

            activeInstance?.let { instance ->
                instance.homeShort = homeShort
                instance.awayShort = awayShort
                instance.updateWidgetUi(homeScore, awayScore, statusText)
                instance.moveToFingerCoordinates(startScreenX, startScreenY, elevated = true)
            }

            val serviceIntent = Intent(context, LiveMatchOverlayService::class.java).apply {
                putExtra(EXTRA_FIXTURE_ID, fixtureId)
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_HOME_SHORT, homeShort)
                putExtra(EXTRA_AWAY_SHORT, awayShort)
                putExtra(EXTRA_HOME_SCORE, homeScore)
                putExtra(EXTRA_AWAY_SCORE, awayScore)
                putExtra(EXTRA_STATUS_TEXT, statusText)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
            return true
        }

        /** يحدّث موقع الويدجت لحظياً مع حركة الإصبع */
        fun updateDragPosition(screenX: Float, screenY: Float) {
            if (!isFingerDragging) return
            pendingDragX = screenX
            pendingDragY = screenY
            activeInstance?.moveToFingerCoordinates(screenX, screenY, elevated = true)
        }

        /** يثبّت الويدجت عند رفع الإصبع ويصغّر التطبيق للشاشة الرئيسية */
        fun finishDraggingMatch(context: Context, minimizeAppToHome: Boolean = true) {
            if (!isFingerDragging) return
            isFingerDragging = false
            activeInstance?.settleAfterDrop()

            if (minimizeAppToHome) {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(homeIntent)
            }
        }
    }
}