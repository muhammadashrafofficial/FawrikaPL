// ==========================================
// File: DraftRepository.kt
// core/data/DraftRepository.kt
// ==========================================

package com.example.fawrikapl.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore


// كل اللي محتاجينه من المسودة في مكان واحد
data class DraftSnapshot(
    val slots: String? = null,
    val positions: String? = null,
    val names: String? = null,
    val captainId: Int? = null,
    val viceId: Int? = null,
    val managerId: Int? = null
)

object DraftRepository {

    // قراءة مسودة جولة معينة
    suspend fun load(context: Context, gw: Int): DraftSnapshot {
        val p = context.draftDataStore.data.first()
        return DraftSnapshot(
            slots = p[DraftKeys.draftSlotsKey(gw)],
            positions = p[DraftKeys.draftPositionsKey(gw)],
            names = p[DraftKeys.draftNamesKey(gw)],
            captainId = p[DraftKeys.draftCaptainKey(gw)]?.takeIf { it != -1 },
            viceId = p[DraftKeys.draftViceKey(gw)]?.takeIf { it != -1 },
            managerId = p[DraftKeys.draftManagerKey(gw)]?.takeIf { it != -1 }
        )
    }

    // حفظ المسودة كلها مرة واحدة
    suspend fun save(
        context: Context,
        gw: Int,
        slots: String,
        positions: String,
        names: String,
        captainId: Int,
        viceId: Int,
        managerId: Int
    ) {
        context.draftDataStore.edit { p ->
            p[DraftKeys.draftSlotsKey(gw)] = slots
            p[DraftKeys.draftPositionsKey(gw)] = positions
            p[DraftKeys.draftNamesKey(gw)] = names
            p[DraftKeys.draftCaptainKey(gw)] = captainId
            p[DraftKeys.draftViceKey(gw)] = viceId
            p[DraftKeys.draftManagerKey(gw)] = managerId
        }
    }

    // تفريغ مسودة جولة
    suspend fun clear(context: Context, gw: Int) {
        context.draftDataStore.edit { p ->
            p.remove(DraftKeys.draftSlotsKey(gw))
            p.remove(DraftKeys.draftPositionsKey(gw))
            p.remove(DraftKeys.draftNamesKey(gw))
            p.remove(DraftKeys.draftCaptainKey(gw))
            p.remove(DraftKeys.draftViceKey(gw))
            p.remove(DraftKeys.draftManagerKey(gw))
        }
    }
}

private const val DRAFT_STORE_NAME = "fawrika_draft_prefs"

val Context.draftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DRAFT_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = DRAFT_STORE_NAME
            )
        )
    }
)

object DraftKeys {
    fun draftSlotsKey(gw: Int) = stringPreferencesKey("draft_slots_gw_$gw")
    fun draftPositionsKey(gw: Int) = stringPreferencesKey("draft_positions_gw_$gw")
    fun draftNamesKey(gw: Int) = stringPreferencesKey("draft_names_gw_$gw")
    fun draftCaptainKey(gw: Int) = intPreferencesKey("draft_captain_gw_$gw")
    fun draftViceKey(gw: Int) = intPreferencesKey("draft_vice_gw_$gw")
    fun draftManagerKey(gw: Int) = intPreferencesKey("draft_manager_gw_$gw")
}

