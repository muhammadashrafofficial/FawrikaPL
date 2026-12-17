package com.fawrika.app.core.overlay

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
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
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import com.fawrika.app.R
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.model.isFinished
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
import kotlin.time.Duration.Companion.milliseconds

class LiveMatchOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: FrameLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var homeCrestView: TextView? = null
    private var awayCrestView: TextView? = null
    private var homeScoreView: TextView? = null
    private var awayScoreView: TextView? = null
    private var statusPillView: LinearLayout? = null
    private var statusTextView: TextView? = null
    private var statusDotView: View? = null
    private var closeButtonView: TextView? = null
    private var pulseAnimator: ObjectAnimator? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pollingJob: Job? = null

    private var fixtureId: Int = -1
    private var eventId: Int = -1
    private var homeShort: String = "HOM"
    private var awayShort: String = "AWY"
    private var lastTrackedFixtureId: Int = -1
    private var lastHomeScore: Int? = null
    private var lastAwayScore: Int? = null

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

        if (fixtureId != lastTrackedFixtureId) {
            lastTrackedFixtureId = fixtureId
            lastHomeScore = null
            lastAwayScore = null
        }

        startAsForeground()

        if (overlayView == null) {
            showFloatingWidget(initialHomeScore, initialAwayScore, initialStatus)
        } else {
            updateWidgetUi(initialHomeScore, initialAwayScore, initialStatus)
        }

        if (isFingerDragging) {
            moveToFingerCoordinates(pendingDragX, pendingDragY)
        }

        startLiveScorePolling()
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val manager = ContextCompat.getSystemService(this, NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live Match Floating Widget",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
        }
        manager?.createNotificationChannel(channel)

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, com.fawrika.app.MainActivity::class.java)
        val pendingLaunch = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, LiveMatchOverlayService::class.java).setAction(ACTION_STOP)
        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fawrika)
            .setContentTitle("$homeShort  •  $awayShort")
            .setContentText("تتبع مباشر للمباراة على الشاشة الرئيسية")
            .setOngoing(true)
            .setContentIntent(pendingLaunch)
            .addAction(0, "إيقاف التتبع", pendingStop)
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

        val layoutType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY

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
        applyBlurBehind(params)

        // هالة خارجية شفافة تسمح بظهور الظل (Elevation) حول الكبسولة
        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(10), dp(10), dp(10), dp(10))
            clipToOutline = false
        }

        // التصميم B: كبسولة زجاجية داكنة بحواف دائرية كاملة
        val capsule = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            minimumHeight = dp(50)
            setPadding(dp(9), 0, dp(8), 0)
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf("#CC161E2C".toColorInt(), "#DB090D15".toColorInt())
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpF(25f)
                setStroke(dp(1), "#29FFFFFF".toColorInt())
            }
            elevation = dpF(16f)
        }

        fun capsuleChildParams(width: Int, height: Int, endMargin: Int = 0): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(width, height).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginEnd = dp(endMargin)
            }

        // شعارات الفريقين الدائرية
        val homeCrest = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.04f
            includeFontPadding = false
            layoutParams = capsuleChildParams(dp(32), dp(32), endMargin = 8)
        }
        homeCrestView = homeCrest

        // النتيجة في المنتصف (رقم - رقم)
        val scoreGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = capsuleChildParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                endMargin = 8
            )
        }
        val homeScoreTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        homeScoreView = homeScoreTv

        val dashTv = TextView(this).apply {
            text = "–"
            gravity = Gravity.CENTER
            setTextColor("#64748B".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(7)
                marginEnd = dp(7)
            }
        }
        val awayScoreTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        awayScoreView = awayScoreTv
        scoreGroup.addView(homeScoreTv)
        scoreGroup.addView(dashTv)
        scoreGroup.addView(awayScoreTv)

        val awayCrest = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.04f
            includeFontPadding = false
            layoutParams = capsuleChildParams(dp(32), dp(32), endMargin = 9)
        }
        awayCrestView = awayCrest

        val divider = View(this).apply {
            setBackgroundColor("#26FFFFFF".toColorInt())
            layoutParams = LinearLayout.LayoutParams(dp(1), dp(22)).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginEnd = dp(9)
            }
        }

        // شارة الدقيقة / الحالة مع نقطة مباشر نابضة
        val statusPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = capsuleChildParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(30),
                endMargin = 4
            )
        }
        statusPillView = statusPill

        val statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor("#00E676".toColorInt())
            }
        }
        statusDotView = statusDot

        val statusTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.03f
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        statusTextView = statusTv
        statusPill.addView(statusDot)
        statusPill.addView(statusTv)

        val closeBtn = TextView(this).apply {
            text = "✕"
            contentDescription = "إغلاق التتبع"
            setTextColor("#94A3B8".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            setOnClickListener { stopSelf() }
        }
        closeButtonView = closeBtn

        capsule.addView(homeCrest)
        capsule.addView(scoreGroup)
        capsule.addView(awayCrest)
        capsule.addView(divider)
        capsule.addView(statusPill)
        capsule.addView(closeBtn)

        root.addView(capsule, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ))

        updateWidgetUi(homeScore, awayScore, statusText)

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        root.setOnTouchListener { _, event ->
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
                        val (clampedX, clampedY) = clampToScreen(
                            root,
                            initialX + dx,
                            initialY + dy
                        )
                        params.x = clampedX
                        params.y = clampedY
                        windowManager?.updateViewLayout(root, params)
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

        overlayView = root
        overlayParams = params

        if (isFingerDragging) {
            root.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val (clampedX, clampedY) = clampToScreen(
                root,
                (pendingDragX - root.measuredWidth / 2f).toInt(),
                (pendingDragY - root.measuredHeight - dp(14)).toInt(),
                widthOverride = root.measuredWidth,
                heightOverride = root.measuredHeight
            )
            params.x = clampedX
            params.y = clampedY
            root.scaleX = 1.05f
            root.scaleY = 1.05f
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        try {
            windowManager?.addView(root, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun applyBlurBehind(params: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.setBlurBehindRadius(dp(18))
            }
        }
    }

    private fun moveToFingerCoordinates(screenX: Float, screenY: Float) {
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

        val (clampedX, clampedY) = clampToScreen(
            view,
            (screenX - width / 2f).toInt(),
            (screenY - height - dp(14)).toInt(),
            widthOverride = width,
            heightOverride = height
        )
        params.x = clampedX
        params.y = clampedY

        val targetScale = 1.05f
        if (view.scaleX != targetScale) {
            view.animate().scaleX(targetScale).scaleY(targetScale).setDuration(90).start()
        }

        windowManager?.updateViewLayout(view, params)
    }

    private fun clampToScreen(
        view: View,
        x: Int,
        y: Int,
        widthOverride: Int? = null,
        heightOverride: Int? = null
    ): Pair<Int, Int> {
        val width = (widthOverride ?: view.width).takeIf { it > 0 } ?: view.measuredWidth
        val height = (heightOverride ?: view.height).takeIf { it > 0 } ?: view.measuredHeight
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - height).coerceAtLeast(0)
        return x.coerceIn(0, maxX) to y.coerceIn(0, maxY)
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
                delay(30_000L.milliseconds)
                try {
                    val fixtures = withContext(Dispatchers.IO) {
                        FixturesRepository.getGameweek(eventId, force = true)
                    }
                    val match = fixtures.firstOrNull { it.id == fixtureId } ?: continue
                    val hScore = match.teamHScore ?: 0
                    val aScore = match.teamAScore ?: 0
                    val statusLabel = when {
                        match.isFinished -> "FT"
                        match.started == true -> if (match.minutes > 0) "${match.minutes}' LIVE" else "LIVE"
                        else -> "SOON"
                    }
                    updateWidgetUi(hScore, aScore, statusLabel)
                    if (match.isFinished) break
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun updateWidgetUi(homeScore: Int, awayScore: Int, statusText: String) {
        val normalizedHome = homeShort.trim().uppercase().ifEmpty { "HOM" }
        val normalizedAway = awayShort.trim().uppercase().ifEmpty { "AWY" }

        val homeColor = resolveClubBroadcastColor(normalizedHome)
        val awayColor = resolveClubBroadcastColor(normalizedAway)

        homeCrestView?.apply {
            text = normalizedHome
            background = crestDrawable(homeColor)
            setTextColor(contrastTextColor(homeColor))
        }
        awayCrestView?.apply {
            text = normalizedAway
            background = crestDrawable(awayColor)
            setTextColor(contrastTextColor(awayColor))
        }
        homeScoreView?.text = homeScore.toString()
        awayScoreView?.text = awayScore.toString()

        val previousHome = lastHomeScore
        val previousAway = lastAwayScore
        val isGoal = previousHome != null && previousAway != null &&
                (homeScore > previousHome || awayScore > previousAway)
        lastHomeScore = homeScore
        lastAwayScore = awayScore

        val style = resolveStatusStyle(statusText)
        statusTextView?.apply {
            text = style.label
            setTextColor(style.textColor)
        }
        statusPillView?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(15f)
            setColor(style.backgroundColor)
            setStroke(dp(1), style.strokeColor)
        }
        updateLivePulse(style.isLive)

        if (isGoal) {
            flashGoal()
        }
    }

    private fun crestDrawable(baseColor: Int): GradientDrawable {
        val lightColor = ColorUtils.blendARGB(baseColor, Color.WHITE, 0.22f)
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(lightColor, baseColor)
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(dpF(1.5f).toInt().coerceAtLeast(1), Color.argb(64, 255, 255, 255))
        }
    }

    private fun updateLivePulse(isLive: Boolean) {
        val dot = statusDotView ?: return
        if (isLive) {
            dot.visibility = View.VISIBLE
            if (pulseAnimator == null) {
                pulseAnimator = ObjectAnimator.ofFloat(dot, View.ALPHA, 1f, 0.2f).apply {
                    duration = 800L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = LinearInterpolator()
                }
            }
            if (pulseAnimator?.isStarted != true) {
                pulseAnimator?.start()
            }
        } else {
            pulseAnimator?.cancel()
            dot.alpha = 1f
            dot.visibility = View.GONE
        }
    }

    private fun flashGoal() {
        serviceScope.launch {
            val glow = "#7CF2B8".toColorInt()
            homeScoreView?.setTextColor(glow)
            awayScoreView?.setTextColor(glow)
            delay(1_200L.milliseconds)
            homeScoreView?.setTextColor(Color.WHITE)
            awayScoreView?.setTextColor(Color.WHITE)
        }
        if (!isFingerDragging) {
            val view = overlayView ?: return
            view.animate().cancel()
            view.animate().scaleX(1.05f).scaleY(1.05f).setDuration(150L).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(240L).start()
            }.start()
        }
    }

    private data class StatusStyle(
        val label: String,
        val backgroundColor: Int,
        val strokeColor: Int,
        val textColor: Int,
        val isLive: Boolean
    )

    private fun resolveStatusStyle(rawStatus: String): StatusStyle {
        val trimmed = rawStatus.trim()
        return when {
            trimmed.contains("LIVE", ignoreCase = true) -> {
                val minutePart = trimmed.substringBefore("LIVE", "")
                    .trim()
                    .takeIf { it.isNotEmpty() && it != "0'" }
                StatusStyle(
                    label = minutePart ?: "LIVE",
                    backgroundColor = "#2100E676".toColorInt(),
                    strokeColor = "#5200E676".toColorInt(),
                    textColor = "#8CF5C4".toColorInt(),
                    isLive = true
                )
            }
            trimmed.equals("FT", ignoreCase = true) -> StatusStyle(
                label = "FT",
                backgroundColor = "#2494A3B8".toColorInt(),
                strokeColor = "#4D94A3B8".toColorInt(),
                textColor = "#CBD5E1".toColorInt(),
                isLive = false
            )
            else -> StatusStyle(
                label = trimmed.ifEmpty { "SOON" },
                backgroundColor = "#1F38BDF8".toColorInt(),
                strokeColor = "#5738BDF8".toColorInt(),
                textColor = "#9DD9F7".toColorInt(),
                isLive = false
            )
        }
    }

    private fun resolveClubBroadcastColor(teamShort: String): Int =
        CLUB_BROADCAST_COLORS[teamShort] ?: DEFAULT_CLUB_BROADCAST_COLOR

    private fun contrastTextColor(bgColor: Int): Int =
        if (ColorUtils.calculateLuminance(bgColor) > 0.35) {
            "#0F172A".toColorInt()
        } else {
            Color.WHITE
        }

    private fun dp(value: Number): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun dpF(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        resources.displayMetrics
    )

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        isFingerDragging = false
        pollingJob?.cancel()
        pulseAnimator?.cancel()
        pulseAnimator = null
        serviceScope.cancel()
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager?.removeView(view)
            }
        }
        overlayView = null
        overlayParams = null
        homeCrestView = null
        awayCrestView = null
        homeScoreView = null
        awayScoreView = null
        statusPillView = null
        statusTextView = null
        statusDotView = null
        closeButtonView = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "live_match_overlay_channel"
        private const val NOTIFICATION_ID = 9042

        const val ACTION_STOP = "com.fawrika.app.ACTION_STOP_OVERLAY"
        const val EXTRA_FIXTURE_ID = "extra_fixture_id"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_HOME_SHORT = "extra_home_short"
        const val EXTRA_AWAY_SHORT = "extra_away_short"
        const val EXTRA_HOME_SCORE = "extra_home_score"
        const val EXTRA_AWAY_SCORE = "extra_away_score"
        const val EXTRA_STATUS_TEXT = "extra_status_text"

        private val DEFAULT_CLUB_BROADCAST_COLOR = "#37003C".toColorInt()

        private val CLUB_BROADCAST_COLORS = mapOf(
            "ARS" to "#EF0107".toColorInt(),
            "AVL" to "#670E36".toColorInt(),
            "BOU" to "#DA291C".toColorInt(),
            "BRE" to "#E30613".toColorInt(),
            "BHA" to "#0057B8".toColorInt(),
            "BUR" to "#6C1D45".toColorInt(),
            "CHE" to "#034694".toColorInt(),
            "CRY" to "#1B458F".toColorInt(),
            "EVE" to "#003399".toColorInt(),
            "FUL" to "#F8FAFC".toColorInt(),
            "IPS" to "#0044A9".toColorInt(),
            "LEE" to "#FFCD00".toColorInt(),
            "LEI" to "#003090".toColorInt(),
            "LIV" to "#C8102E".toColorInt(),
            "MCI" to "#6CABDD".toColorInt(),
            "MUN" to "#DA291C".toColorInt(),
            "NEW" to "#1E293B".toColorInt(),
            "NFO" to "#DD0000".toColorInt(),
            "SOU" to "#D71920".toColorInt(),
            "SUN" to "#EB172B".toColorInt(),
            "TOT" to "#132257".toColorInt(),
            "WHU" to "#7A263A".toColorInt(),
            "WOL" to "#FDB913".toColorInt(),
            "COV" to "#77BBFF".toColorInt(),
            "HUL" to "#F59E0B".toColorInt(),
        )

        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var activeInstance: LiveMatchOverlayService? = null

        @Volatile
        private var isFingerDragging: Boolean = false

        @Volatile
        private var pendingDragX: Float = 0f

        @Volatile
        private var pendingDragY: Float = 0f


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
                    "package:${context.packageName}".toUri()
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
                instance.fixtureId = fixtureId
                instance.eventId = eventId
                instance.homeShort = homeShort
                instance.awayShort = awayShort
                instance.lastTrackedFixtureId = fixtureId
                instance.lastHomeScore = null
                instance.lastAwayScore = null
                instance.updateWidgetUi(homeScore, awayScore, statusText)
                instance.moveToFingerCoordinates(startScreenX, startScreenY)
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

        fun updateDragPosition(screenX: Float, screenY: Float) {
            if (!isFingerDragging) return
            pendingDragX = screenX
            pendingDragY = screenY
            activeInstance?.moveToFingerCoordinates(screenX, screenY)
        }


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
