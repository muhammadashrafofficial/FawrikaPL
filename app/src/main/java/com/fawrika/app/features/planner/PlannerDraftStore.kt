package com.fawrika.app.features.planner

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fawrika.app.core.data.AppDataStores
import org.json.JSONArray
import org.json.JSONObject

// ------------------------------------------------------------------
// حفظ واسترجاع مسودة الخطة محلياً في Jetpack DataStore
// ------------------------------------------------------------------
class PlannerDraftStore(context: Context) {
    private val appContext = context.applicationContext

    init {
        AppDataStores.plannerDraft.preload(appContext)
    }

    data class SavedDraft(
        val initialFreeTransfers: Int,
        val actionsByGw: Map<Int, GwUserActions>
    )

    fun load(managerId: Int, firstGw: Int): SavedDraft? {
        val raw = AppDataStores.plannerDraft.read(appContext)[draftKey(managerId)] ?: return null
        return try {
            val root = JSONObject(raw)
            if (root.optInt("firstGw", -1) != firstGw) return null
            val ft = root.optInt("initialFt", 1).coerceIn(0, MAX_PLANNER_FREE_TRANSFERS)
            val gwsObj = root.optJSONObject("gws") ?: return SavedDraft(ft, emptyMap())

            val result = mutableMapOf<Int, GwUserActions>()
            val keys = gwsObj.keys()
            while (keys.hasNext()) {
                val gwKey = keys.next()
                val gw = gwKey.toIntOrNull() ?: continue
                val item = gwsObj.optJSONObject(gwKey) ?: continue

                val transfersArr = item.optJSONArray("transfers") ?: JSONArray()
                val transfers = buildList {
                    for (i in 0 until transfersArr.length()) {
                        val tObj = transfersArr.optJSONObject(i) ?: continue
                        val outId = tObj.optInt("out", -1)
                        val inId = tObj.optInt("in", -1)
                        if (outId > 0 && inId > 0) add(PlannedTransfer(outId, inId))
                    }
                }

                val swapsArr = item.optJSONArray("swaps") ?: JSONArray()
                val swaps = buildList {
                    for (i in 0 until swapsArr.length()) {
                        val sObj = swapsArr.optJSONObject(i) ?: continue
                        val a = sObj.optInt("a", -1)
                        val b = sObj.optInt("b", -1)
                        if (a > 0 && b > 0) add(a to b)
                    }
                }

                val capId = item.optInt("cap", -1).takeIf { it > 0 }
                val viceId = item.optInt("vice", -1).takeIf { it > 0 }

                result[gw] = GwUserActions(
                    transfers = transfers,
                    swaps = swaps,
                    captainId = capId,
                    viceCaptainId = viceId
                )
            }
            SavedDraft(ft, result)
        } catch (_: Exception) {
            null
        }
    }

    fun save(
        managerId: Int,
        firstGw: Int,
        initialFreeTransfers: Int,
        actionsByGw: Map<Int, GwUserActions>
    ) {
        if (managerId <= 0 || firstGw <= 0) return
        val gwsObj = JSONObject()
        actionsByGw.forEach { (gw, actions) ->
            if (actions.isEmpty) return@forEach
            val item = JSONObject()

            val transfersArr = JSONArray()
            actions.transfers.forEach { tr ->
                transfersArr.put(JSONObject().put("out", tr.outId).put("in", tr.inId))
            }
            item.put("transfers", transfersArr)

            val swapsArr = JSONArray()
            actions.swaps.forEach { (a, b) ->
                swapsArr.put(JSONObject().put("a", a).put("b", b))
            }
            item.put("swaps", swapsArr)

            actions.captainId?.let { item.put("cap", it) }
            actions.viceCaptainId?.let { item.put("vice", it) }
            gwsObj.put(gw.toString(), item)
        }

        val root = JSONObject()
            .put("firstGw", firstGw)
            .put("initialFt", initialFreeTransfers)
            .put("gws", gwsObj)

        val encoded = root.toString()
        AppDataStores.plannerDraft.editAsync(appContext) { prefs ->
            prefs[draftKey(managerId)] = encoded
        }
    }

    fun clear(managerId: Int) {
        if (managerId <= 0) return
        AppDataStores.plannerDraft.editAsync(appContext) { prefs ->
            prefs.remove(draftKey(managerId))
        }
    }

    private fun draftKey(managerId: Int) = stringPreferencesKey("draft_$managerId")
}
