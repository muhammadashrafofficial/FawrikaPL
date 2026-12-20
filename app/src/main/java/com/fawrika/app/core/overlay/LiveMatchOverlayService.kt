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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import com.fawrika.app.R
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.designsystem.teamsicon.Badge3DRenderer
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3D
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3DRegistry
import com.fawrika.app.core.localization.tr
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

class LiveMatchOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: FrameLayout? = null
    private var overlayParams: WindowManager.LayoutParams? = null

    // حالتا العرض: الفقاعة الجانبية المصغّرة + الدرج الأفقي الموسّع
    private var dockedBubbleContainer: LinearLayout? = null
    private var dockedGripContainer: LinearLayout? = null
    private var dockedContentContainer: LinearLayout? = null
    private var dockedLiveDotView: View? = null
    private var dockedHomeBadgeView: Badge3DCanvasView? = null
    private var dockedAwayBadgeView: Badge3DCanvasView? = null
    private var dockedScoreView: TextView? = null
    private var dockedMinuteView: TextView? = null
    private var dockedCountBadgeView: TextView? = null

    private var expandedDrawerContainer: LinearLayout? = null
    private var expandedLiveDotView: View? = null
    private var expandedStatusView: TextView? = null
    private var expandedNavContainer: LinearLayout? = null
    private var expandedNavLabelView: TextView? = null
    private var expandedHomeBadgeView: Badge3DCanvasView? = null
    private var expandedAwayBadgeView: Badge3DCanvasView? = null
    private var expandedHomeShortView: TextView? = null
    private var expandedAwayShortView: TextView? = null
    private var expandedScoreView: TextView? = null
    private var expandedTimelineView: MatchTimelineBarView? = null
    private var expandedCurrentMinView: TextView? = null
    private var expandedFantasyStripView: TextView? = null
    private var collapseBtnView: TextView? = null

    private var pulseAnimatorDocked: ObjectAnimator? = null
    private var pulseAnimatorExpanded: ObjectAnimator? = null
    private var snapAnimator: ValueAnimator? = null
    private var activeGoalFxView: GoalCelebrationFxView? = null
    private val CELEBRATION_GOLD = "#F59E0B".toColorInt()

    private var isExpanded: Boolean = false
    private var isDockedRight: Boolean = true

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pollingJob: Job? = null

    private val trackedMatches = mutableListOf<TrackedMatch>()
    private var activeMatchIndex: Int = 0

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

        val fixtureId = intent?.getIntExtra(EXTRA_FIXTURE_ID, -1) ?: -1
        val eventId = intent?.getIntExtra(EXTRA_EVENT_ID, -1) ?: -1
        val homeShort = intent?.getStringExtra(EXTRA_HOME_SHORT) ?: "HOM"
        val awayShort = intent?.getStringExtra(EXTRA_AWAY_SHORT) ?: "AWY"
        val initialHomeScore = intent?.getIntExtra(EXTRA_HOME_SCORE, 0) ?: 0
        val initialAwayScore = intent?.getIntExtra(EXTRA_AWAY_SCORE, 0) ?: 0
        val initialStatus = intent?.getStringExtra(EXTRA_STATUS_TEXT) ?: "LIVE"
        val myPlayerIds = intent?.getIntArrayExtra(EXTRA_MY_PLAYER_IDS) ?: IntArray(0)
        val myPlayerNames = intent?.getStringArrayExtra(EXTRA_MY_PLAYER_NAMES) ?: emptyArray()
        val myPlayerPoints = intent?.getIntArrayExtra(EXTRA_MY_PLAYER_POINTS) ?: IntArray(0)

        val playersList = buildTrackedPlayers(myPlayerIds, myPlayerNames, myPlayerPoints)
        upsertTrackedMatch(
            fixtureId = fixtureId,
            eventId = eventId,
            homeShort = homeShort,
            awayShort = awayShort,
            homeScore = initialHomeScore,
            awayScore = initialAwayScore,
            statusText = initialStatus,
            myPlayers = playersList
        )

        startAsForeground()

        if (overlayView == null) {
            showFloatingWidget()
        } else {
            renderActiveMatch()
        }

        if (isFingerDragging) {
            moveToFingerCoordinates(pendingDragX, pendingDragY)
        }

        startLiveScorePolling()
        return START_NOT_STICKY
    }

    private fun buildTrackedPlayers(
        ids: IntArray,
        names: Array<String>,
        points: IntArray
    ): MutableList<TrackedFantasyPlayer> {
        val count = minOf(ids.size, names.size)
        val list = mutableListOf<TrackedFantasyPlayer>()
        for (i in 0 until count) {
            val pts = if (i < points.size) points[i] else 0
            list.add(TrackedFantasyPlayer(ids[i], names[i], pts))
        }
        return list
    }

    private fun upsertTrackedMatch(
        fixtureId: Int,
        eventId: Int,
        homeShort: String,
        awayShort: String,
        homeScore: Int,
        awayScore: Int,
        statusText: String,
        myPlayers: MutableList<TrackedFantasyPlayer>
    ) {
        val kickoffLabel = if (
            !statusText.contains("LIVE", ignoreCase = true) &&
            !statusText.equals("FT", ignoreCase = true) &&
            statusText.isNotBlank()
        ) statusText.trim() else null

        val existingIdx = trackedMatches.indexOfFirst { it.fixtureId == fixtureId && fixtureId > 0 }
        if (existingIdx >= 0) {
            val existing = trackedMatches[existingIdx]
            existing.homeShort = homeShort
            existing.awayShort = awayShort
            existing.homeScore = homeScore
            existing.awayScore = awayScore
            existing.statusText = statusText
            if (kickoffLabel != null) existing.scheduledKickoffLabel = kickoffLabel
            if (myPlayers.isNotEmpty()) {
                existing.myPlayers = myPlayers
            }
            activeMatchIndex = existingIdx
        } else {
            if (trackedMatches.size >= MAX_TRACKED_MATCHES) {
                trackedMatches.removeAt(0)
            }
            trackedMatches.add(
                TrackedMatch(
                    fixtureId = fixtureId,
                    eventId = eventId,
                    homeShort = homeShort,
                    awayShort = awayShort,
                    homeScore = homeScore,
                    awayScore = awayScore,
                    statusText = statusText,
                    scheduledKickoffLabel = kickoffLabel,
                    myPlayers = myPlayers
                )
            )
            activeMatchIndex = trackedMatches.lastIndex
        }
    }

    private fun currentMatch(): TrackedMatch? {
        if (trackedMatches.isEmpty()) return null
        activeMatchIndex = activeMatchIndex.coerceIn(0, trackedMatches.lastIndex)
        return trackedMatches[activeMatchIndex]
    }

    private fun cycleMatch(delta: Int) {
        if (trackedMatches.size <= 1) return
        activeMatchIndex = (activeMatchIndex + delta + trackedMatches.size) % trackedMatches.size
        renderActiveMatch(checkGoalOrPoints = false)
        startAsForeground()
    }

    private fun removeCurrentMatchOrStop() {
        if (trackedMatches.size <= 1) {
            stopSelf()
            return
        }
        trackedMatches.removeAt(activeMatchIndex.coerceIn(0, trackedMatches.lastIndex))
        activeMatchIndex = activeMatchIndex.coerceIn(0, trackedMatches.lastIndex)
        renderActiveMatch(checkGoalOrPoints = false)
        startAsForeground()
    }

    private fun startAsForeground() {
        val manager = ContextCompat.getSystemService(this, NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            tr(this, "نافذة المباراة المباشرة العائمة", "Live Match Floating Widget"),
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

        val active = currentMatch()
        val title = if (active != null) {
            if (trackedMatches.size > 1) {
                "${active.homeShort} • ${active.awayShort} (+${trackedMatches.size - 1})"
            } else {
                "${active.homeShort}  •  ${active.awayShort}"
            }
        } else {
            tr(this, "تتبع المباريات المباشرة", "Live Match Tracker")
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fawrika)
            .setContentTitle(title)
            .setContentText(tr(this, "تتبع مباشر للمباراة على الشاشة الرئيسية", "Live match tracking on your home screen"))
            .setOngoing(true)
            .setContentIntent(pendingLaunch)
            .addAction(0, tr(this, "إيقاف التتبع", "Stop Tracking"), pendingStop)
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
    private fun showFloatingWidget() {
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
            x = resources.displayMetrics.widthPixels
            y = dp(180)
        }
        applyBlurBehind(params)

        val root = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            clipToPadding = false
            clipChildren = false
        }

        // ============================================================
        // الحالة 1: الفقاعة الجانبية الملتصقة بالحافة (Compact Docked Handle)
        // ============================================================
        val dockedBubble = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(9), dp(10), dp(11), dp(10))
            elevation = dpF(14f)
        }
        dockedBubbleContainer = dockedBubble

        // مقبض السحب العمودي الخفيف (||)
        val gripContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8)
            }
        }
        repeat(2) { idx ->
            gripContainer.addView(View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dpF(1f)
                    setColor("#52FFFFFF".toColorInt())
                }
                layoutParams = LinearLayout.LayoutParams(dp(2), dp(22)).apply {
                    if (idx == 0) marginEnd = dp(2)
                }
            })
        }
        dockedGripContainer = gripContainer

        val dockedContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        dockedContentContainer = dockedContent

        val dockedDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply {
                bottomMargin = dp(4)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(NEON_GREEN)
            }
        }
        dockedLiveDotView = dockedDot

        val dockedScoreRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val dockedHomeBadge = Badge3DCanvasView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                marginEnd = dp(4)
            }
        }
        dockedHomeBadgeView = dockedHomeBadge

        val dockedScoreTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
        }
        dockedScoreView = dockedScoreTv

        val dockedAwayBadge = Badge3DCanvasView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                marginStart = dp(4)
            }
        }
        dockedAwayBadgeView = dockedAwayBadge

        dockedScoreRow.addView(dockedHomeBadge)
        dockedScoreRow.addView(dockedScoreTv)
        dockedScoreRow.addView(dockedAwayBadge)

        val dockedFooterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(3)
            }
        }

        val dockedMinTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(NEON_GREEN)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
        }
        dockedMinuteView = dockedMinTv

        val dockedCountTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor("#04F5FF".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(5)
            }
        }
        dockedCountBadgeView = dockedCountTv

        dockedFooterRow.addView(dockedMinTv)
        dockedFooterRow.addView(dockedCountTv)

        dockedContent.addView(dockedDot)
        dockedContent.addView(dockedScoreRow)
        dockedContent.addView(dockedFooterRow)

        dockedBubble.addView(gripContainer)
        dockedBubble.addView(dockedContent)

        // ============================================================
        // الحالة 2: الدرج الأفقي الموسّع (Expanded Horizontal Drawer)
        // ============================================================
        val expandedDrawer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(14), dp(12), dp(10), dp(12))
            elevation = dpF(18f)
            visibility = View.GONE
        }
        expandedDrawerContainer = expandedDrawer

        // القسم الأيسر: بيانات المباراة + التنقل بين المباريات + الشعارات + شريط التقدم + شريط تأثير الفانتازي
        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(dp(220), LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // الصف العلوي: الحالة المباشرة + أزرار التنقل بين المباريات (عند وجود أكثر من مباراة)
        val topHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        }

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val expDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(7), dp(7)).apply {
                marginEnd = dp(6)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(NEON_GREEN)
            }
        }
        expandedLiveDotView = expDot

        val expStatusTv = TextView(this).apply {
            setTextColor(NEON_GREEN)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.04f
            includeFontPadding = false
        }
        expandedStatusView = expStatusTv
        statusRow.addView(expDot)
        statusRow.addView(expStatusTv)

        // شريط التنقل بين المباريات المتتبَّعة: ‹ 1/3 ›
        val navContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpF(10f)
                setColor("#1AFFFFFF".toColorInt())
                setStroke(dp(1), "#26FFFFFF".toColorInt())
            }
            setPadding(dp(2), dp(1), dp(2), dp(1))
        }
        expandedNavContainer = navContainer

        fun navArrowBtn(symbol: String, onClick: () -> Unit): TextView = TextView(this).apply {
            text = symbol
            gravity = Gravity.CENTER
            setTextColor("#E2E8F0".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
            setOnClickListener { onClick() }
        }

        val prevMatchBtn = navArrowBtn("‹") { cycleMatch(-1) }
        val navLabelTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor("#04F5FF".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setPadding(dp(3), 0, dp(3), 0)
        }
        expandedNavLabelView = navLabelTv
        val nextMatchBtn = navArrowBtn("›") { cycleMatch(1) }

        navContainer.addView(prevMatchBtn)
        navContainer.addView(navLabelTv)
        navContainer.addView(nextMatchBtn)

        topHeaderRow.addView(statusRow)
        topHeaderRow.addView(navContainer)

        // صف الشعارات والنتيجة (ARS  2 - 1  LIV)
        val matchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }

        fun buildTeamCol(): Triple<LinearLayout, Badge3DCanvasView, TextView> {
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(dp(50), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            val badgeView = Badge3DCanvasView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                    bottomMargin = dp(3)
                }
            }
            val shortTv = TextView(this).apply {
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.03f
                includeFontPadding = false
            }
            col.addView(badgeView)
            col.addView(shortTv)
            return Triple(col, badgeView, shortTv)
        }

        val (homeCol, homeBadgeV, homeShortTv) = buildTeamCol()
        expandedHomeBadgeView = homeBadgeV
        expandedHomeShortView = homeShortTv

        val expScoreTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        expandedScoreView = expScoreTv

        val (awayCol, awayBadgeV, awayShortTv) = buildTeamCol()
        expandedAwayBadgeView = awayBadgeV
        expandedAwayShortView = awayShortTv

        matchRow.addView(homeCol)
        matchRow.addView(expScoreTv)
        matchRow.addView(awayCol)

        // شريط التقدم الزمني (0' ----●---- 90')
        val timelineBar = MatchTimelineBarView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(12)
            )
        }
        expandedTimelineView = timelineBar

        val timelineLabels = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2)
            }
        }
        val min0Tv = TextView(this).apply {
            text = "0'"
            setTextColor("#94A3B8".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val curMinTv = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(FPL_PINK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        expandedCurrentMinView = curMinTv
        val min90Tv = TextView(this).apply {
            text = "90'"
            gravity = Gravity.END
            setTextColor("#94A3B8".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        timelineLabels.addView(min0Tv)
        timelineLabels.addView(curMinTv)
        timelineLabels.addView(min90Tv)

        // شريط تأثير الفانتازي للاعبي فريقك المشاركين في المباراة
        val fantasyStripTv = TextView(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setTextColor("#D9FFE8".toColorInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpF(9f)
                setColor("#1C00FF87".toColorInt())
                setStroke(dp(1), "#4D00FF87".toColorInt())
            }
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }
        expandedFantasyStripView = fantasyStripTv

        infoCol.addView(topHeaderRow)
        infoCol.addView(matchRow)
        infoCol.addView(timelineBar)
        infoCol.addView(timelineLabels)
        infoCol.addView(fantasyStripTv)

        // فاصل عمودي رفيع بين بيانات المباراة وأزرار التحكم السريع
        val vDivider = View(this).apply {
            setBackgroundColor("#24FFFFFF".toColorInt())
            layoutParams = LinearLayout.LayoutParams(dp(1), dp(96)).apply {
                marginStart = dp(10)
                marginEnd = dp(10)
            }
        }

        // عمود أزرار التحكم السريع: فتح التطبيق، تصغير للفقاعة، إزالة/إغلاق
        val actionsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        fun createActionButton(
            symbol: String,
            desc: String,
            textColor: Int = "#E2E8F0".toColorInt(),
            bottomMarginDp: Int = 6,
            onClick: () -> Unit
        ): TextView = TextView(this).apply {
            text = symbol
            contentDescription = desc
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpF(8f)
                setColor("#1FFFFFFF".toColorInt())
                setStroke(dp(1), "#26FFFFFF".toColorInt())
            }
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(28)).apply {
                bottomMargin = dp(bottomMarginDp)
            }
            setOnClickListener { onClick() }
        }

        val openAppBtn = createActionButton(
            symbol = "⤢",
            desc = tr(this, "فتح التطبيق", "Open App")
        ) {
            packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(launch)
            }
        }

        val collapseBtn = createActionButton(
            symbol = "›",
            desc = tr(this, "تصغير المتتبع", "Collapse Tracker")
        ) {
            setExpandedState(false)
        }
        collapseBtnView = collapseBtn

        val closeBtn = createActionButton(
            symbol = "✕",
            desc = tr(this, "إغلاق التتبع", "Close Overlay"),
            textColor = "#FCA5A5".toColorInt(),
            bottomMarginDp = 0
        ) {
            removeCurrentMatchOrStop()
        }.apply {
            setOnLongClickListener {
                stopSelf()
                true
            }
        }

        actionsCol.addView(openAppBtn)
        actionsCol.addView(collapseBtn)
        actionsCol.addView(closeBtn)

        expandedDrawer.addView(infoCol)
        expandedDrawer.addView(vDivider)
        expandedDrawer.addView(actionsCol)

        root.addView(
            dockedBubble,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            expandedDrawer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        applyDockedSideStyling()
        renderActiveMatch(checkGoalOrPoints = false)

        // دعم السحب الحر + الالتصاق بأقرب حافة عند الإفلات + الضغط للتوسيع/الطي
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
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
                        setExpandedState(!isExpanded)
                    } else {
                        snapToNearestEdge()
                    }
                    true
                }

                else -> false
            }
        }

        overlayView = root
        overlayParams = params

        val measuredW = measureRootWidth(root)
        val measuredH = root.measuredHeight
        if (isFingerDragging) {
            val (clampedX, clampedY) = clampToScreen(
                root,
                (pendingDragX - measuredW / 2f).toInt(),
                (pendingDragY - measuredH - dp(14)).toInt(),
                widthOverride = measuredW,
                heightOverride = measuredH
            )
            params.x = clampedX
            params.y = clampedY
            root.scaleX = 1.05f
            root.scaleY = 1.05f
        } else {
            isDockedRight = true
            params.x = (resources.displayMetrics.widthPixels - measuredW).coerceAtLeast(0)
            params.y = dp(180).coerceIn(dp(48), (resources.displayMetrics.heightPixels - measuredH).coerceAtLeast(dp(48)))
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

    private fun setExpandedState(expand: Boolean) {
        val root = overlayView ?: return
        val params = overlayParams ?: return
        if (isExpanded == expand) return
        isExpanded = expand

        dockedBubbleContainer?.visibility = if (expand) View.GONE else View.VISIBLE
        expandedDrawerContainer?.visibility = if (expand) View.VISIBLE else View.GONE
        applyDockedSideStyling()

        val newWidth = measureRootWidth(root)
        val newHeight = root.measuredHeight
        val screenW = resources.displayMetrics.widthPixels
        val targetX = if (isDockedRight) {
            (screenW - newWidth).coerceAtLeast(0)
        } else {
            0
        }
        val (_, clampedY) = clampToScreen(root, targetX, params.y, widthOverride = newWidth, heightOverride = newHeight)
        params.x = targetX
        params.y = clampedY

        if (root.isAttachedToWindow) {
            windowManager?.updateViewLayout(root, params)
            val activeChild: View? = if (expand) expandedDrawerContainer else dockedBubbleContainer
            activeChild?.apply {
                alpha = 0.75f
                translationX = if (isDockedRight) dpF(16f) else -dpF(16f)
                animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(180L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
        }
    }

    private fun applyDockedSideStyling(highlightGoal: Boolean = false) {
        val strokeColor = if (highlightGoal) CELEBRATION_GOLD else "#33FFFFFF".toColorInt()
        val strokeWidth = if (highlightGoal) dp(2f) else dp(1)

        val r = dpF(26f)
        val dockedRadii = if (isDockedRight) {
            floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        } else {
            floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
        }
        dockedBubbleContainer?.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf("#E6161E2C".toColorInt(), "#F00B1018".toColorInt())
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = dockedRadii
            setStroke(strokeWidth, strokeColor)
        }

        val bubble = dockedBubbleContainer
        val grip = dockedGripContainer
        val content = dockedContentContainer
        if (bubble != null && grip != null && content != null) {
            bubble.removeAllViews()
            val gripLp = (grip.layoutParams as? LinearLayout.LayoutParams) ?: LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (isDockedRight) {
                gripLp.marginStart = 0
                gripLp.marginEnd = dp(8)
                grip.layoutParams = gripLp
                bubble.setPadding(dp(9), dp(10), dp(11), dp(10))
                bubble.addView(grip)
                bubble.addView(content)
            } else {
                gripLp.marginStart = dp(8)
                gripLp.marginEnd = 0
                grip.layoutParams = gripLp
                bubble.setPadding(dp(11), dp(10), dp(9), dp(10))
                bubble.addView(content)
                bubble.addView(grip)
            }
        }

        val dr = dpF(18f)
        val drawerRadii = if (isDockedRight) {
            floatArrayOf(dr, dr, 0f, 0f, 0f, 0f, dr, dr)
        } else {
            floatArrayOf(0f, 0f, dr, dr, dr, dr, 0f, 0f)
        }
        expandedDrawerContainer?.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf("#EB141C2A".toColorInt(), "#F50A0E16".toColorInt())
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = drawerRadii
            setStroke(strokeWidth, if (highlightGoal) CELEBRATION_GOLD else "#4000FF87".toColorInt())
        }

        collapseBtnView?.text = if (isDockedRight) "›" else "‹"
    }

    private fun snapToNearestEdge() {
        val root = overlayView ?: return
        val params = overlayParams ?: return
        if (!root.isAttachedToWindow) return

        val screenW = resources.displayMetrics.widthPixels
        val viewW = root.width.takeIf { it > 0 } ?: measureRootWidth(root)
        val centerX = params.x + viewW / 2
        isDockedRight = centerX >= screenW / 2
        val targetX = if (isDockedRight) (screenW - viewW).coerceAtLeast(0) else 0
        applyDockedSideStyling()

        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                if (!root.isAttachedToWindow) return@addUpdateListener
                params.x = anim.animatedValue as Int
                windowManager?.updateViewLayout(root, params)
            }
            start()
        }
    }

    private fun measureRootWidth(root: View): Int {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        return root.measuredWidth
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

        val width = if (view.width > 0) view.width else measureRootWidth(view)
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
        snapToNearestEdge()
    }

    private fun startLiveScorePolling() {
        pollingJob?.cancel()
        if (trackedMatches.none { it.fixtureId > 0 && it.eventId > 0 }) return

        pollingJob = serviceScope.launch {
            while (isActive) {
                delay(30_000L.milliseconds)
                try {
                    val eventIds = trackedMatches.map { it.eventId }.filter { it > 0 }.distinct()
                    if (eventIds.isEmpty()) break

                    var anyUnfinished = false
                    var activeShouldFlash = false
                    var activePointsDelta = 0

                    for (ev in eventIds) {
                        val fixtures = withContext(Dispatchers.IO) {
                            FixturesRepository.getGameweek(ev, force = true)
                        }
                        val matchesInEvent = trackedMatches.filter { it.eventId == ev }
                        val needLivePoints = matchesInEvent.any { it.myPlayers.isNotEmpty() }
                        val livePointsByFixture = if (needLivePoints) {
                            fetchEventFixtureLivePoints(ev, matchesInEvent.map { it.fixtureId }.toSet())
                        } else emptyMap()

                        for (tracked in matchesInEvent) {
                            val match = fixtures.firstOrNull { it.id == tracked.fixtureId } ?: continue
                            val hScore = match.teamHScore ?: 0
                            val aScore = match.teamAScore ?: 0
                            val statusLabel = when {
                                match.isFinished -> "FT"
                                match.started == true -> if (match.minutes > 0) "${match.minutes}' LIVE" else "LIVE"
                                else -> formatOverlayKickoffTime12h(match.kickoffTime)
                                    ?: tracked.scheduledKickoffLabel
                                    ?: "TBD"
                            }

                            val prevH = tracked.lastHomeScore
                            val prevA = tracked.lastAwayScore
                            val scoredGoal = prevH != null && prevA != null && (hScore > prevH || aScore > prevA)

                            tracked.homeScore = hScore
                            tracked.awayScore = aScore
                            tracked.statusText = statusLabel
                            tracked.lastHomeScore = hScore
                            tracked.lastAwayScore = aScore

                            val fixturePtsMap = livePointsByFixture[tracked.fixtureId]
                            var myPtsIncreased = false
                            var ptsDelta = 0
                            if (fixturePtsMap != null && tracked.myPlayers.isNotEmpty()) {
                                tracked.myPlayers.forEach { mp ->
                                    fixturePtsMap[mp.playerId]?.let { mp.points = it }
                                }
                                val newTotal = tracked.myPlayers.sumOf { it.points }
                                val prevTotal = tracked.lastTotalMyPoints
                                if (prevTotal != null && newTotal > prevTotal) {
                                    myPtsIncreased = true
                                    ptsDelta = newTotal - prevTotal
                                }
                                tracked.lastTotalMyPoints = newTotal
                            }

                            if (!match.isFinished) anyUnfinished = true
                            if (tracked === currentMatch() && (scoredGoal || myPtsIncreased)) {
                                activeShouldFlash = true
                                if (ptsDelta > activePointsDelta) {
                                    activePointsDelta = ptsDelta
                                }
                            }
                        }
                    }

                    renderActiveMatch(checkGoalOrPoints = false)
                    if (activeShouldFlash) {
                        flashGoal(activePointsDelta)
                    }
                    if (!anyUnfinished) break
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    /** يجلب نقاط لاعبي كل مباراة من /event/{ev}/live/ مرة واحدة لكل جولة. */
    private suspend fun fetchEventFixtureLivePoints(
        eventId: Int,
        fixtureIds: Set<Int>
    ): Map<Int, Map<Int, Int>> = withContext(Dispatchers.IO) {
        if (fixtureIds.isEmpty()) return@withContext emptyMap()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("https://fantasy.premierleague.com/api/event/$eventId/live/")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext emptyMap()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = JSONObject(body).optJSONArray("elements") ?: return@withContext emptyMap()
            val out = HashMap<Int, HashMap<Int, Int>>()
            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val playerId = el.optInt("id", -1)
                if (playerId <= 0) continue
                val explain = el.optJSONArray("explain") ?: continue
                for (e in 0 until explain.length()) {
                    val block = explain.optJSONObject(e) ?: continue
                    val fixId = block.optInt("fixture", -1)
                    if (fixId !in fixtureIds) continue
                    val stats = block.optJSONArray("stats") ?: continue
                    var sum = 0
                    for (s in 0 until stats.length()) {
                        sum += stats.optJSONObject(s)?.optInt("points", 0) ?: 0
                    }
                    out.getOrPut(fixId) { HashMap() }[playerId] = sum
                }
            }
            out
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        } finally {
            conn?.disconnect()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun renderActiveMatch(checkGoalOrPoints: Boolean = true) {
        val active = currentMatch() ?: return
        val normalizedHome = active.homeShort.trim().uppercase().ifEmpty { "HOM" }
        val normalizedAway = active.awayShort.trim().uppercase().ifEmpty { "AWY" }

        val style = resolveOverlayStatusStyle(active.statusText)
        val minuteValue = parseOverlayMatchMinute(active.statusText)

        // 1. تحديث الحالة المصغّرة (الفقاعة الجانبية)
        dockedHomeBadgeView?.setClub(normalizedHome)
        dockedAwayBadgeView?.setClub(normalizedAway)
        dockedScoreView?.text = "${active.homeScore}-${active.awayScore}"
        dockedMinuteView?.apply {
            text = style.shortLabel
            setTextColor(style.accentColor)
        }
        dockedCountBadgeView?.apply {
            if (trackedMatches.size > 1) {
                visibility = View.VISIBLE
                text = "${activeMatchIndex + 1}/${trackedMatches.size}"
            } else {
                visibility = View.GONE
            }
        }

        // 2. تحديث الحالة الموسّعة (الدرج الأفقي)
        expandedStatusView?.apply {
            text = style.expandedLabel
            setTextColor(style.accentColor)
        }
        expandedNavContainer?.visibility = if (trackedMatches.size > 1) View.VISIBLE else View.GONE
        expandedNavLabelView?.text = "${activeMatchIndex + 1}/${trackedMatches.size}"

        expandedHomeBadgeView?.setClub(normalizedHome)
        expandedAwayBadgeView?.setClub(normalizedAway)
        expandedHomeShortView?.text = normalizedHome
        expandedAwayShortView?.text = normalizedAway
        expandedScoreView?.text = "${active.homeScore} - ${active.awayScore}"

        expandedTimelineView?.setProgress(minuteValue / 90f)
        expandedCurrentMinView?.apply {
            text = if (minuteValue > 0) "${minuteValue}'" else style.shortLabel
            setTextColor(if (style.isLive) FPL_PINK else style.accentColor)
        }

        // 3. تحديث شريط تأثير الفانتازي للاعبي فريقك
        expandedFantasyStripView?.apply {
            if (active.myPlayers.isNotEmpty()) {
                val summary = active.myPlayers
                    .sortedByDescending { it.points }
                    .joinToString("  •  ") { "${it.shortName} ${it.points}" }
                text = "★ $summary"
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        if (checkGoalOrPoints) {
            val prevH = active.lastHomeScore
            val prevA = active.lastAwayScore
            val isGoal = prevH != null && prevA != null &&
                    (active.homeScore > prevH || active.awayScore > prevA)
            active.lastHomeScore = active.homeScore
            active.lastAwayScore = active.awayScore
            if (isGoal) {
                flashGoal()
            }
        }

        updateLivePulse(style.isLive)
    }

    private fun updateLivePulse(isLive: Boolean) {
        fun applyPulse(dot: View?, existing: ObjectAnimator?): ObjectAnimator? {
            if (dot == null) return existing
            if (isLive) {
                dot.visibility = View.VISIBLE
                val anim = existing ?: ObjectAnimator.ofFloat(dot, View.ALPHA, 1f, 0.2f).apply {
                    duration = 800L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    interpolator = LinearInterpolator()
                }
                if (!anim.isStarted) anim.start()
                return anim
            } else {
                existing?.cancel()
                dot.alpha = 1f
                dot.visibility = View.GONE
                return existing
            }
        }
        pulseAnimatorDocked = applyPulse(dockedLiveDotView, pulseAnimatorDocked)
        pulseAnimatorExpanded = applyPulse(expandedLiveDotView, pulseAnimatorExpanded)
    }

    private fun flashGoal(pointsDelta: Int = 0) {
        val goldColor = CELEBRATION_GOLD
        serviceScope.launch {
            dockedScoreView?.setTextColor(goldColor)
            expandedScoreView?.setTextColor(goldColor)
            expandedFantasyStripView?.setTextColor(goldColor)
            applyDockedSideStyling(highlightGoal = true)
            delay(1_750L.milliseconds)
            dockedScoreView?.setTextColor(Color.WHITE)
            expandedScoreView?.setTextColor(Color.WHITE)
            expandedFantasyStripView?.setTextColor("#D9FFE8".toColorInt())
            applyDockedSideStyling(highlightGoal = false)
        }
        if (!isFingerDragging) {
            val view = overlayView
            if (view != null) {
                view.animate().cancel()
                view.animate()
                    .scaleX(1.18f)
                    .scaleY(1.18f)
                    .rotation(-4f)
                    .setDuration(140L)
                    .withEndAction {
                        view.animate()
                            .scaleX(1.06f)
                            .scaleY(1.06f)
                            .rotation(4f)
                            .setDuration(140L)
                            .withEndAction {
                                view.animate()
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .rotation(0f)
                                    .setDuration(220L)
                                    .start()
                            }
                            .start()
                    }
                    .start()
            }
        }
        showGoalCelebrationFx(pointsDelta)
    }

    private fun showGoalCelebrationFx(pointsDelta: Int) {
        val wm = windowManager ?: return
        val anchor = overlayView ?: return
        val anchorParams = overlayParams ?: return
        if (!anchor.isAttachedToWindow) return

        clearGoalFxView()

        val fxW = dp(200)
        val fxH = dp(190)
        val anchorW = anchor.width.takeIf { it > 0 } ?: measureRootWidth(anchor)
        val anchorH = anchor.height.takeIf { it > 0 } ?: dp(64)
        val screenW = resources.displayMetrics.widthPixels

        val anchorCenterX = anchorParams.x + anchorW / 2
        val anchorCenterY = anchorParams.y + anchorH / 2
        val fxX = (anchorCenterX - fxW / 2).coerceIn(0, (screenW - fxW).coerceAtLeast(0))
        val fxY = (anchorCenterY - (fxH * 0.68f).toInt()).coerceAtLeast(0)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val fxParams = WindowManager.LayoutParams(
            fxW,
            fxH,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = fxX
            y = fxY
        }

        val ptsText = if (pointsDelta > 0) "+$pointsDelta PTS" else null
        lateinit var fxView: GoalCelebrationFxView
        fxView = GoalCelebrationFxView(
            context = this,
            badgeLabel = "GOAL!",
            pointsLabel = ptsText,
            onFinished = {
                if (activeGoalFxView === fxView) {
                    clearGoalFxView()
                }
            }
        )
        activeGoalFxView = fxView
        try {
            wm.addView(fxView, fxParams)
            fxView.start()
        } catch (_: Exception) {
            activeGoalFxView = null
        }
    }

    private fun clearGoalFxView() {
        val fx = activeGoalFxView ?: return
        activeGoalFxView = null
        fx.cancelFx()
        try {
            if (fx.isAttachedToWindow) {
                windowManager?.removeViewImmediate(fx)
            }
        } catch (_: Exception) {
        }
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
        pulseAnimatorDocked?.cancel()
        pulseAnimatorExpanded?.cancel()
        snapAnimator?.cancel()
        pulseAnimatorDocked = null
        pulseAnimatorExpanded = null
        snapAnimator = null
        clearGoalFxView()
        serviceScope.cancel()
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager?.removeView(view)
            }
        }
        overlayView = null
        overlayParams = null
        dockedBubbleContainer = null
        dockedGripContainer = null
        dockedContentContainer = null
        dockedLiveDotView = null
        dockedHomeBadgeView = null
        dockedAwayBadgeView = null
        dockedScoreView = null
        dockedMinuteView = null
        dockedCountBadgeView = null
        expandedDrawerContainer = null
        expandedLiveDotView = null
        expandedStatusView = null
        expandedNavContainer = null
        expandedNavLabelView = null
        expandedHomeBadgeView = null
        expandedAwayBadgeView = null
        expandedHomeShortView = null
        expandedAwayShortView = null
        expandedScoreView = null
        expandedTimelineView = null
        expandedCurrentMinView = null
        expandedFantasyStripView = null
        collapseBtnView = null
        trackedMatches.clear()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "live_match_overlay_channel"
        private const val NOTIFICATION_ID = 9042
        private const val MAX_TRACKED_MATCHES = 6

        private val NEON_GREEN = "#00FF87".toColorInt()
        private val FPL_PINK = "#E90052".toColorInt()

        const val ACTION_STOP = "com.fawrika.app.ACTION_STOP_OVERLAY"
        const val EXTRA_FIXTURE_ID = "extra_fixture_id"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_HOME_SHORT = "extra_home_short"
        const val EXTRA_AWAY_SHORT = "extra_away_short"
        const val EXTRA_HOME_SCORE = "extra_home_score"
        const val EXTRA_AWAY_SCORE = "extra_away_score"
        const val EXTRA_STATUS_TEXT = "extra_status_text"
        const val EXTRA_MY_PLAYER_IDS = "extra_my_player_ids"
        const val EXTRA_MY_PLAYER_NAMES = "extra_my_player_names"
        const val EXTRA_MY_PLAYER_POINTS = "extra_my_player_points"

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
            startScreenY: Float,
            myPlayerIds: IntArray = IntArray(0),
            myPlayerNames: Array<String> = emptyArray(),
            myPlayerPoints: IntArray = IntArray(0)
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
                val playersList = instance.buildTrackedPlayers(myPlayerIds, myPlayerNames, myPlayerPoints)
                instance.upsertTrackedMatch(
                    fixtureId = fixtureId,
                    eventId = eventId,
                    homeShort = homeShort,
                    awayShort = awayShort,
                    homeScore = homeScore,
                    awayScore = awayScore,
                    statusText = statusText,
                    myPlayers = playersList
                )
                instance.renderActiveMatch(checkGoalOrPoints = false)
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
                putExtra(EXTRA_MY_PLAYER_IDS, myPlayerIds)
                putExtra(EXTRA_MY_PLAYER_NAMES, myPlayerNames)
                putExtra(EXTRA_MY_PLAYER_POINTS, myPlayerPoints)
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
