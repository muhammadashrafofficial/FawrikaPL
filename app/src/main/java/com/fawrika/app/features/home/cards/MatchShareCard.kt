package com.fawrika.app.features.home.cards

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.fawrika.app.core.data.OfficialLineupRepository
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.designsystem.USE_SAFE_MODE
import com.fawrika.app.core.designsystem.teamsicon.Badge3DRenderer
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3D
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3DRegistry
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** هدف في الكارت. minute = null لو الدقيقة غير متوفرة (لا نخترعها). */
data class MatchShareGoal(
    val minute: String?,
    val scorer: String,
    val assist: String?,
    val isHome: Boolean,
    val ownGoal: Boolean = false
)

/** points = null لو نقاط هذه المباراة غير متوفرة (لا نعرض مجموع الجولة كنقاط مباراة). */
data class MatchShareStandout(
    val name: String,
    val position: String,
    val detail: String,
    val points: Int?
)

data class MatchShareMyPlayer(
    val name: String,
    val position: String,
    val points: Int?
)

data class MatchShareSummary(
    val gwLabel: String,
    val homeName: String,
    val awayName: String,
    val homeShort: String,
    val awayShort: String,
    val homeCode: Int,
    val awayCode: Int,
    val homeScore: Int,
    val awayScore: Int,
    val goals: List<MatchShareGoal>,
    val standouts: List<MatchShareStandout>,
    val myTeamPlayers: List<MatchShareMyPlayer> = emptyList(),
    val provisional: Boolean,
    val minutesAvailable: Boolean
)

/** نقاط لاعبي مباراة واحدة فقط من /event/N/live (explain[].fixture == fixtureId). null عند الفشل. */
private suspend fun fetchFixtureLivePoints(eventId: Int, fixtureId: Int): Map<Int, Int>? =
    withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("https://fantasy.premierleague.com/api/event/$eventId/live/")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000; readTimeout = 8_000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = JSONObject(body).getJSONArray("elements")
            val result = HashMap<Int, Int>()
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val explain = el.optJSONArray("explain") ?: continue
                for (e in 0 until explain.length()) {
                    val block = explain.optJSONObject(e) ?: continue
                    if (block.optInt("fixture", -1) != fixtureId) continue
                    val stats = block.optJSONArray("stats") ?: continue
                    var sum = 0
                    for (s in 0 until stats.length()) sum += stats.getJSONObject(s)
                        .optInt("points", 0)
                    result[el.getInt("id")] = sum
                }
            }
            if (result.isEmpty()) null else result
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

private fun positionLabel(type: Int) = when (type) {
    1 -> "GKP"; 2 -> "DEF"; 3 -> "MID"; else -> "FWD"
}

/** يبني ملخص المباراة من بيانات حقيقية فقط. يرجع null لو النتيجة غير متوفرة. */
suspend fun buildMatchShareSummary(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int> = emptySet()
): MatchShareSummary? {
    val hs = fixture.teamHScore ?: return null
    val aws = fixture.teamAScore ?: return null
    val stats = fixture.stats.orEmpty()
    fun group(id: String) = stats.find { it.identifier == id }

    // 1) الأهداف: ESPN (بدقائق) لو متطابقة مع النتيجة، وإلا من FPL بدون دقائق
    val espn = OfficialLineupRepository.getGoalTimeline(
        fixture, homeTeam, awayTeam, playersById.values.toList()
    )
    val goals: List<MatchShareGoal>
    val minutesAvailable: Boolean
    if (espn != null) {
        goals = espn.map { MatchShareGoal(it.minute, it.scorer, it.assist, it.isHome, it.ownGoal) }
        minutesAvailable = true
    } else {
        val list = mutableListOf<MatchShareGoal>()
        fun add(
            entries: List<com.fawrika.app.core.model.FixtureStatEntryDto>?,
            isHome: Boolean,
            own: Boolean
        ) = entries.orEmpty().forEach { e ->
            val name = playersById[e.element]?.name ?: "#${e.element}"
            repeat(e.value) {
                list += MatchShareGoal(
                    null,
                    name,
                    null,
                    if (own) !isHome else isHome,
                    own
                )
            }
        }
        add(group("goals_scored")?.home, true, false)
        add(group("goals_scored")?.away, false, false)
        add(group("own_goals")?.home, true, true)
        add(group("own_goals")?.away, false, true)
        goals = list
        minutesAvailable = false
    }

    // 2) نقاط هذه المباراة فقط
    val points = fixture.event?.let { fetchFixtureLivePoints(it, fixture.id) }

    // 3) نجوم الفانتازي: كل من سجّل أو صنع أو أخذ بونص في هذه المباراة
    fun counts(id: String): Map<Int, Int> {
        val g = group(id) ?: return emptyMap()
        val m = HashMap<Int, Int>()
        (g.home.orEmpty() + g.away.orEmpty()).forEach {
            m[it.element] = (m[it.element] ?: 0) + it.value
        }
        return m
    }

    val g = counts("goals_scored");
    val a = counts("assists");
    val b = counts("bonus")
    val candidates = (g.keys + a.keys + b.keys).distinct()
    val standouts = candidates
        .sortedWith(
            compareByDescending<Int> { points?.get(it) ?: Int.MIN_VALUE }
                .thenByDescending { (g[it] ?: 0) + (a[it] ?: 0) }
                .thenByDescending { b[it] ?: 0 }
        )
        .take(3)
        .mapNotNull { id ->
            val p = playersById[id] ?: return@mapNotNull null
            val parts = buildList {
                (g[id] ?: 0).takeIf { it > 0 }?.let { add(if (it == 1) "1 goal" else "$it goals") }
                (a[id] ?: 0).takeIf { it > 0 }
                    ?.let { add(if (it == 1) "1 assist" else "$it assists") }
                (b[id] ?: 0).takeIf { it > 0 }?.let { add("$it bonus") }
            }
            MatchShareStandout(
                p.name,
                positionLabel(p.position),
                parts.joinToString(" · "),
                points?.get(id)
            )
        }

    val homeCode = homeTeam?.code ?: 0
    val awayCode = awayTeam?.code ?: 0
    val myTeamPlayers = myTeamPlayerIds
        .mapNotNull { id -> playersById[id] }
        .filter { p ->
            p.teamId == fixture.teamH || p.teamId == fixture.teamA ||
                (homeCode > 0 && p.teamCode == homeCode) ||
                (awayCode > 0 && p.teamCode == awayCode)
        }
        .sortedWith(
            compareByDescending<PlayerDto> { points?.get(it.id) ?: Int.MIN_VALUE }
                .thenBy { it.name }
        )
        .take(6)
        .map { p ->
            MatchShareMyPlayer(
                name = p.name,
                position = positionLabel(p.position),
                points = points?.get(p.id)
            )
        }

    return MatchShareSummary(
        gwLabel = fixture.event?.let { "GW $it" } ?: "",
        homeName = homeTeam?.name ?: "Home", awayName = awayTeam?.name ?: "Away",
        homeShort = homeTeam?.shortName ?: "HOM", awayShort = awayTeam?.shortName ?: "AWY",
        homeCode = homeCode, awayCode = awayCode,
        homeScore = hs, awayScore = aws,
        goals = goals, standouts = standouts,
        myTeamPlayers = myTeamPlayers,
        provisional = !fixture.finished,
        minutesAvailable = minutesAvailable
    )
}

object MatchShareImage {
    private fun tp(size: Float, color: Int, bold: Boolean) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun Canvas.txt(
        s: String, x: Float, top: Float, size: Float, color: Int, bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT, maxWidth: Float? = null
    ) {
        val p = tp(size, color, bold).apply { textAlign = align }
        val out =
            if (maxWidth != null) TextUtils.ellipsize(s, p, maxWidth, TextUtils.TruncateAt.END)
                .toString() else s
        drawText(out, x, top + size * 0.92f, p)
    }

    private fun luminance(argb: Int): Float {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun measure(s: String, size: Float, bold: Boolean) = tp(size, 0, bold).measureText(s)

    private fun fetchBadge(code: Int): Bitmap? {
        if (code <= 0) return null
        var c: HttpURLConnection? = null
        return try {
            c = (URL("https://resources.premierleague.com/premierleague/badges/70/t$code.png")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000; readTimeout = 6000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (c.responseCode == HttpURLConnection.HTTP_OK) c.inputStream.use {
                BitmapFactory.decodeStream(
                    it
                )
            } else null
        } catch (_: Exception) {
            null
        } finally {
            c?.disconnect()
        }
    }

    suspend fun share(context: Context, summary: MatchShareSummary, chooserTitle: String) {
        // نلتقط الثيم مرة واحدة: LIGHT = الفاتح، غير كده = الداكن (الفحمي)
        val light = ThemeState.currentMode == AppThemeMode.LIGHT
        val safeMode = USE_SAFE_MODE
        val homeBadge3D = TeamBadge3DRegistry.resolve(summary.homeCode, summary.homeShort)
        val awayBadge3D = TeamBadge3DRegistry.resolve(summary.awayCode, summary.awayShort)

        val send = withContext(Dispatchers.IO) {
            val bg1 = if (light) 0xFFF6F7FB.toInt() else 0xFF0A0A0B.toInt()
            val bg2 = if (light) 0xFFE2E8F4.toInt() else 0xFF161413.toInt()
            val panel = if (light) 0xFFFFFFFF.toInt() else 0xFF1E1C1B.toInt()
            val tx = if (light) 0xFF1C1634.toInt() else 0xFFF0F0FA.toInt()
            val mu = if (light) 0xFF6E708C.toInt() else 0xFF9696B2.toInt()
            val ac = if (light) 0xFF00A056.toInt() else 0xFF00FF87.toInt()
            val ac2 = if (light) 0xFF0078AA.toInt() else 0xFF04F5FF.toInt()
            val pillInk = if (light) 0xFFFFFFFF.toInt() else 0xFF0A0A0B.toInt()
            val white = 0xFFFFFFFF.toInt()

            val W = 1080
            val goals = summary.goals.take(8)
            val extra = summary.goals.size - goals.size
            val goalRows = maxOf(1, goals.size) + if (extra > 0) 1 else 0
            val goalsTop = 500f
            val goalsH = 80f + goalRows * 66f + 24f
            val standTop = goalsTop + goalsH + 32f
            val standH =
                if (summary.standouts.isEmpty()) 0f else 80f + summary.standouts.size * 72f + 56f
            val afterStandBottom = if (standH > 0f) standTop + standH else goalsTop + goalsH
            val impactTop = afterStandBottom + 32f
            val impactH =
                if (summary.myTeamPlayers.isEmpty()) 0f else 84f + summary.myTeamPlayers.size * 64f + 28f
            val footerTop = (if (impactH > 0f) impactTop + impactH else afterStandBottom) + 36f
            val H = (footerTop + 62f).toInt()

            val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val homeBadge = if (!safeMode) fetchBadge(summary.homeCode) else null
            val awayBadge = if (!safeMode) fetchBadge(summary.awayCode) else null
            try {
                val c = Canvas(bitmap)
                c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply {
                    shader =
                        LinearGradient(0f, 0f, 0f, H.toFloat(), bg1, bg2, Shader.TileMode.CLAMP)
                })
                c.txt("FAWRIKA", 64f, 56f, 34f, ac, true)
                if (summary.gwLabel.isNotEmpty()) c.txt(
                    summary.gwLabel,
                    W - 64f,
                    64f,
                    24f,
                    mu,
                    true,
                    Paint.Align.RIGHT
                )

                fun badge(bmp: Bitmap?, cx: Float, badge3D: TeamBadge3D?, short: String) {
                    if (bmp != null) {
                        c.drawBitmap(
                            bmp,
                            null,
                            RectF(cx - 90f, 160f, cx + 90f, 340f),
                            Paint(Paint.FILTER_BITMAP_FLAG)
                        )
                    } else if (badge3D != null) {
                        Badge3DRenderer.draw(c, badge3D, cx - 90f, 160f, 180f, 180f)
                    } else {
                        c.drawCircle(cx, 250f, 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E293B.toInt() })
                        c.txt(short.trim().uppercase().take(3).ifEmpty { "FC" }, cx, 232f, 40f, white, true, Paint.Align.CENTER)
                    }
                }
                badge(homeBadge, 230f, homeBadge3D, summary.homeShort)
                badge(awayBadge, 850f, awayBadge3D, summary.awayShort)
                c.txt(
                    "${summary.homeScore} - ${summary.awayScore}",
                    W / 2f,
                    170f,
                    150f,
                    tx,
                    true,
                    Paint.Align.CENTER
                )
                c.txt("FULL TIME", W / 2f, 350f, 26f, ac, true, Paint.Align.CENTER)
                c.txt(summary.homeName, 230f, 400f, 34f, tx, true, Paint.Align.CENTER, 380f)
                c.txt(summary.awayName, 850f, 400f, 34f, tx, true, Paint.Align.CENTER, 380f)

                val x0 = 48f;
                val x1 = W - 48f
                fun panelBox(top: Float, h: Float) =
                    c.drawRoundRect(
                        RectF(x0, top, x1, top + h),
                        32f,
                        32f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = panel })

                panelBox(goalsTop, goalsH)
                c.txt("GOALS", 84f, goalsTop + 26f, 24f, ac, true)
                var y = goalsTop + 80f
                if (goals.isEmpty()) {
                    c.txt("No goals", 84f, y + 2f, 28f, mu, false)
                    y += 66f
                }
                // عمود الدقيقة يتحدد بأعرض دقيقة (مثل 90'+1') عشان ما تتداخلش مع اسم اللاعب
                val minuteColW =
                    goals.maxOfOrNull { gl -> gl.minute?.let { measure(it, 28f, true) } ?: 0f }
                        ?: 0f
                val scorerX =
                    if (summary.minutesAvailable && minuteColW > 0f) 84f + minuteColW + 24f else 84f
                goals.forEach { gl ->
                    if (gl.minute != null) c.txt(gl.minute, 84f, y + 4f, 28f, ac2, true)
                    val side = if (gl.isHome) summary.homeShort else summary.awayShort
                    val badge3D = if (gl.isHome) homeBadge3D else awayBadge3D
                    val pillW = maxOf(92f, measure(side, 22f, true) + 36f)
                    val pillL = x1 - 36f - pillW
                    val pillRect = RectF(pillL, y + 4f, x1 - 36f, y + 42f)
                    val pillFill = badge3D?.baseColor ?: 0xFF37003C.toInt()
                    val pillRim = badge3D?.rimColor ?: 0xFF00FF87.toInt()
                    // لون النص حسب سطوع خلفية الكبسولة (ليدز مثلاً أبيض)، مش أبيض دايماً
                    val pillInkColor =
                        if (luminance(pillFill) > 0.55f) 0xFF111111.toInt() else white
                    c.drawRoundRect(
                        pillRect,
                        19f,
                        19f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillFill })
                    c.drawRoundRect(pillRect, 19f, 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = pillRim; style = Paint.Style.STROKE; strokeWidth = 2f
                    })
                    c.txt(
                        side,
                        pillL + pillW / 2f,
                        y + 8f,
                        22f,
                        pillInkColor,
                        true,
                        Paint.Align.CENTER
                    )
                    val name = if (gl.ownGoal) "${gl.scorer} (OG)" else gl.scorer
                    val avail = pillL - 16f - scorerX
                    c.txt(name, scorerX, y + 2f, 30f, tx, true, maxWidth = avail)
                    if (gl.assist != null) {
                        val nw = measure(name, 30f, true)
                        val ax = scorerX + nw + 16f
                        if (ax < pillL - 120f) c.txt(
                            "assist ${gl.assist}",
                            ax,
                            y + 8f,
                            23f,
                            mu,
                            false,
                            maxWidth = pillL - 16f - ax
                        )
                    }
                    y += 66f
                }
                if (extra > 0) c.txt("+$extra more", 84f, y + 4f, 24f, mu, false)

                if (summary.standouts.isNotEmpty()) {
                    panelBox(standTop, standH)
                    c.txt("FANTASY STANDOUTS", 84f, standTop + 26f, 24f, ac, true)
                    var sy = standTop + 80f
                    summary.standouts.forEach { s ->
                        val pillW = if (s.points != null) 130f else 0f
                        val maxName = x1 - 36f - pillW - 84f - 220f
                        c.txt(
                            s.name,
                            84f,
                            sy + 4f,
                            30f,
                            tx,
                            true,
                            maxWidth = maxName.coerceAtLeast(160f)
                        )
                        val nameW = minOf(measure(s.name, 30f, true), maxName.coerceAtLeast(160f))
                        c.txt(
                            "${s.position} · ${s.detail}",
                            84f + nameW + 20f,
                            sy + 10f,
                            23f,
                            mu,
                            false,
                            maxWidth = x1 - 36f - pillW - 16f - (84f + nameW + 20f)
                        )
                        if (s.points != null) {
                            c.drawRoundRect(
                                RectF(x1 - 36f - 130f, sy, x1 - 36f, sy + 50f), 25f, 25f,
                                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ac })
                            c.txt(
                                "${s.points} pts",
                                x1 - 36f - 65f,
                                sy + 7f,
                                26f,
                                pillInk,
                                true,
                                Paint.Align.CENTER
                            )
                        }
                        sy += 72f
                    }
                    if (summary.provisional && summary.standouts.any { it.points != null })
                        c.txt(
                            "Points provisional until bonus is confirmed",
                            84f,
                            sy + 6f,
                            22f,
                            mu,
                            false
                        )
                }
                if (summary.myTeamPlayers.isNotEmpty()) {
                    panelBox(impactTop, impactH)
                    c.txt("YOUR FANTASY IMPACT", 84f, impactTop + 26f, 24f, ac2, true)
                    val knownPts = summary.myTeamPlayers.mapNotNull { it.points }
                    if (knownPts.isNotEmpty()) {
                        val totalLabel = "TOTAL ${knownPts.sum()} pts"
                        val badgeW = maxOf(176f, measure(totalLabel, 22f, true) + 36f)
                        val badgeRect = RectF(x1 - 36f - badgeW, impactTop + 18f, x1 - 36f, impactTop + 60f)
                        c.drawRoundRect(badgeRect, 21f, 21f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ac2 })
                        c.txt(
                            totalLabel,
                            badgeRect.centerX(),
                            impactTop + 26f,
                            22f,
                            pillInk,
                            true,
                            Paint.Align.CENTER
                        )
                    }
                    var iy = impactTop + 84f
                    summary.myTeamPlayers.forEach { mp ->
                        val pillW = 124f
                        val maxName = x1 - 36f - pillW - 84f - 110f
                        c.txt(
                            mp.name,
                            84f,
                            iy + 4f,
                            29f,
                            tx,
                            true,
                            maxWidth = maxName.coerceAtLeast(160f)
                        )
                        val nameW = minOf(measure(mp.name, 29f, true), maxName.coerceAtLeast(160f))
                        c.txt(
                            mp.position,
                            84f + nameW + 18f,
                            iy + 10f,
                            22f,
                            mu,
                            false
                        )
                        val ptsText = mp.points?.let { "$it pts" } ?: "—"
                        val ptsFill = if ((mp.points ?: 0) >= 6) ac else panel
                        val ptsInk = if ((mp.points ?: 0) >= 6) pillInk else tx
                        val pRect = RectF(x1 - 36f - pillW, iy, x1 - 36f, iy + 46f)
                        c.drawRoundRect(pRect, 23f, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ptsFill })
                        if ((mp.points ?: 0) < 6) {
                            c.drawRoundRect(pRect, 23f, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ac2; style = Paint.Style.STROKE; strokeWidth = 2f
                            })
                        }
                        c.txt(
                            ptsText,
                            pRect.centerX(),
                            iy + 7f,
                            24f,
                            ptsInk,
                            true,
                            Paint.Align.CENTER
                        )
                        iy += 64f
                    }
                }
                c.txt("Made with Fawrika", 64f, footerTop, 26f, ac, true)
                if (!summary.minutesAvailable)
                    c.txt(
                        "Goal minutes unavailable",
                        W - 64f,
                        footerTop + 8f,
                        20f,
                        mu,
                        false,
                        Paint.Align.RIGHT
                    )

                val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                dir.listFiles()
                    ?.filter { it.name.startsWith("match_summary_") && System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60_000L }
                    ?.forEach { it.delete() }
                val file = File(dir, "match_summary_${System.currentTimeMillis()}.png")
                file.outputStream()
                    .use { require(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                val uri =
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newRawUri("Match summary", uri)
                }
            } finally {
                bitmap.recycle(); homeBadge?.recycle(); awayBadge?.recycle()
            }
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }
}
