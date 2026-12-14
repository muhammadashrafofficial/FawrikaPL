package com.fawrika.app.core.notifications


import android.content.Context
import com.fawrika.app.core.data.UserPrefs
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object FplAlertsEngines {

    /**
     * 1. فحص احتمالية ارتفاع أو انخفاض أسعار اللاعبين وإرسال إشعارات
     */
    suspend fun checkAndNotifyPriceChanges(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!FplAlertNotificationHelper.isPriceAlertsEnabled(context)) return@withContext true

        val bootstrapBody = httpGet("https://fantasy.premierleague.com/api/bootstrap-static/")
            ?: return@withContext false

        try {
            val root = JSONObject(bootstrapBody)
            val totalPlayers = root.optInt("total_players", 11_000_000).coerceAtLeast(1_000_000)

            // خريطة أسماء الفرق
            val teamsMap = mutableMapOf<Int, String>()
            val teamsArr = root.optJSONArray("teams")
            if (teamsArr != null) {
                for (i in 0 until teamsArr.length()) {
                    val t = teamsArr.optJSONObject(i) ?: continue
                    teamsMap[t.optInt("id")] = t.optString("short_name", "FPL")
                }
            }

            // رقم الجولة الحالية لجلب تشكيلة المستخدم
            var currentGw = 1
            val eventsArr = root.optJSONArray("events")
            if (eventsArr != null) {
                for (i in 0 until eventsArr.length()) {
                    val ev = eventsArr.optJSONObject(i) ?: continue
                    if (ev.optBoolean("is_current", false)) {
                        currentGw = ev.optInt("id", 1)
                        break
                    }
                }
            }

            val mySquadIds = fetchUserSquadIds(context, currentGw)

            val elementsArr = root.optJSONArray("elements") ?: return@withContext false

            data class PriceCandidate(
                val id: Int,
                val name: String,
                val teamShort: String,
                val priceMillions: Double,
                val isRise: Boolean,
                val probability: Int,
                val isOwned: Boolean
            )

            val riseCandidates = mutableListOf<PriceCandidate>()
            val fallCandidates = mutableListOf<PriceCandidate>()

            for (i in 0 until elementsArr.length()) {
                val el = elementsArr.optJSONObject(i) ?: continue
                val id = el.optInt("id", -1)
                if (id <= 0) continue

                val webName = el.optString("web_name", "")
                val teamId = el.optInt("team", 0)
                val teamShort = teamsMap[teamId] ?: "FPL"
                val nowCost = el.optInt("now_cost", 50)
                val costChangeEvent = el.optInt("cost_change_event", 0)
                val transfersIn = el.optInt("transfers_in_event", 0)
                val transfersOut = el.optInt("transfers_out_event", 0)
                val ownership = el.optString("selected_by_percent", "0.0").toDoubleOrNull() ?: 0.0
                val status = el.optString("status", "a")
                val isOwned = id in mySquadIds

                val netTransfers = transfersIn - transfersOut
                val ownersCount = (ownership / 100.0) * totalPlayers

                // أ) حساب احتمالية الارتفاع (حد أقصى +0.3 في الجولة الواحدة)
                if (netTransfers > 35_000 && costChangeEvent < 3) {
                    val riseThreshold = max(55_000.0, ownersCount * 0.085)
                    val progress = ((netTransfers / riseThreshold) * 100.0).toInt()
                    if (progress >= 90) {
                        riseCandidates.add(
                            PriceCandidate(
                                id = id,
                                name = webName,
                                teamShort = teamShort,
                                priceMillions = nowCost / 10.0,
                                isRise = true,
                                probability = min(progress, 99),
                                isOwned = isOwned
                            )
                        )
                    }
                }

                // ب) حساب احتمالية الانخفاض (حد أقصى -0.3 في الجولة الواحدة)
                if (netTransfers < -30_000 && costChangeEvent > -3) {
                    // اللاعبون المصابون أو الموقوفون ينخفض سعرهم عند عتبة بيع أقل
                    val statusFactor = if (status != "a") 0.65 else 1.0
                    val fallThreshold = max(45_000.0, ownersCount * 0.075 * statusFactor)
                    val progress = ((abs(netTransfers) / fallThreshold) * 100.0).toInt()
                    val minTrigger = if (isOwned) 85 else 93

                    if (progress >= minTrigger) {
                        fallCandidates.add(
                            PriceCandidate(
                                id = id,
                                name = webName,
                                teamShort = teamShort,
                                priceMillions = nowCost / 10.0,
                                isRise = false,
                                probability = min(progress, 99),
                                isOwned = isOwned
                            )
                        )
                    }
                }
            }

            // إرسال أهم 3 مرشحين للارتفاع (مع إعطاء الأولوية للاعبي تشكيلتك)
            riseCandidates
                .sortedWith(compareByDescending<PriceCandidate> { it.isOwned }.thenByDescending { it.probability })
                .take(3)
                .forEach { c ->
                    FplAlertNotificationHelper.notifyPricePrediction(
                        context = context,
                        playerId = c.id,
                        playerName = c.name,
                        teamShort = c.teamShort,
                        currentPriceMillions = c.priceMillions,
                        isRise = true,
                        probabilityPercent = c.probability,
                        isOwnedByUser = c.isOwned
                    )
                }

            // إرسال كل لاعبي تشكيلتك المهددين بالانخفاض + أعلى مرشح عام
            val ownedFalls = fallCandidates.filter { it.isOwned }.sortedByDescending { it.probability }
            val topMarketFalls = fallCandidates.filter { !it.isOwned }.sortedByDescending { it.probability }.take(2)
            (ownedFalls + topMarketFalls).forEach { c ->
                FplAlertNotificationHelper.notifyPricePrediction(
                    context = context,
                    playerId = c.id,
                    playerName = c.name,
                    teamShort = c.teamShort,
                    currentPriceMillions = c.priceMillions,
                    isRise = false,
                    probabilityPercent = c.probability,
                    isOwnedByUser = c.isOwned
                )
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 2. فحص نقاط DEFCON الحية للاعبي تشكيلتك أثناء المباريات
     */
    suspend fun checkAndNotifyLiveDefcon(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!FplAlertNotificationHelper.isDefconAlertsEnabled(context)) return@withContext true

        val bootstrapBody = httpGet("https://fantasy.premierleague.com/api/bootstrap-static/")
            ?: return@withContext false

        try {
            val root = JSONObject(bootstrapBody)

            var currentGw = -1
            var isGwFinished = true
            val eventsArr = root.optJSONArray("events")
            if (eventsArr != null) {
                for (i in 0 until eventsArr.length()) {
                    val ev = eventsArr.optJSONObject(i) ?: continue
                    if (ev.optBoolean("is_current", false)) {
                        currentGw = ev.optInt("id", -1)
                        isGwFinished = ev.optBoolean("finished", false)
                        break
                    }
                }
            }
            if (currentGw <= 0 || isGwFinished) return@withContext true

            val mySquadIds = fetchUserSquadIds(context, currentGw)
            if (mySquadIds.isEmpty()) return@withContext true

            // خريطة بيانات اللاعبين (الاسم، المركز، الفريق)
            val teamsMap = mutableMapOf<Int, String>()
            val teamsArr = root.optJSONArray("teams")
            if (teamsArr != null) {
                for (i in 0 until teamsArr.length()) {
                    val t = teamsArr.optJSONObject(i) ?: continue
                    teamsMap[t.optInt("id")] = t.optString("short_name", "FPL")
                }
            }

            data class PlayerMeta(val name: String, val position: Int, val teamShort: String)
            val playerMetaMap = mutableMapOf<Int, PlayerMeta>()
            val elementsArr = root.optJSONArray("elements") ?: return@withContext false
            for (i in 0 until elementsArr.length()) {
                val el = elementsArr.optJSONObject(i) ?: continue
                val id = el.optInt("id", -1)
                if (id in mySquadIds) {
                    playerMetaMap[id] = PlayerMeta(
                        name = el.optString("web_name", "Player"),
                        position = el.optInt("element_type", 3),
                        teamShort = teamsMap[el.optInt("team", 0)] ?: "FPL"
                    )
                }
            }

            // جلب الإحصائيات المباشرة للجولة
            val liveBody = httpGet("https://fantasy.premierleague.com/api/event/$currentGw/live/")
                ?: return@withContext false
            val liveRoot = JSONObject(liveBody)
            val liveElements = liveRoot.optJSONArray("elements") ?: return@withContext false

            for (i in 0 until liveElements.length()) {
                val item = liveElements.optJSONObject(i) ?: continue
                val playerId = item.optInt("id", -1)
                val meta = playerMetaMap[playerId] ?: continue

                // حراس المرمى (position == 1) لا يحصلون على نقاط DEFCON
                if (meta.position == 1) continue

                val stats = item.optJSONObject("stats") ?: continue
                val minutes = stats.optInt("minutes", 0)
                if (minutes <= 0) continue

                val defconCount = stats.optInt("defensive_contribution", 0)
                // المدافع يحتاج 10 (CBIT) | الوسط والمهاجم يحتاج 12 (CBIRT)
                val targetThreshold = if (meta.position == 2) 10 else 12

                when {
                    defconCount >= targetThreshold -> {
                        FplAlertNotificationHelper.notifyLiveDefcon(
                            context = context,
                            gwId = currentGw,
                            playerId = playerId,
                            playerName = meta.name,
                            teamShort = meta.teamShort,
                            currentActions = defconCount,
                            targetThreshold = targetThreshold,
                            isCompleted = true
                        )
                    }
                    defconCount == targetThreshold - 1 -> {
                        FplAlertNotificationHelper.notifyLiveDefcon(
                            context = context,
                            gwId = currentGw,
                            playerId = playerId,
                            playerName = meta.name,
                            teamShort = meta.teamShort,
                            currentActions = defconCount,
                            targetThreshold = targetThreshold,
                            isCompleted = false
                        )
                    }
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchUserSquadIds(context: Context, gwId: Int): Set<Int> {
        val managerId = try {
            UserPrefs(context).apply { awaitLoaded() }.savedManagerId
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: return emptySet()
        if (managerId <= 0 || gwId <= 0) return emptySet()

        val picksBody = httpGet("https://fantasy.premierleague.com/api/entry/$managerId/event/$gwId/picks/")
            ?: return emptySet()

        return try {
            val root = JSONObject(picksBody)
            val picksArr = root.optJSONArray("picks") ?: return emptySet()
            val ids = mutableSetOf<Int>()
            for (i in 0 until picksArr.length()) {
                val el = picksArr.optJSONObject(i)?.optInt("element", -1) ?: -1
                if (el > 0) ids.add(el)
            }
            ids
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 8_000): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}