// ==========================================
// File: DraftDataStore.kt
// core/data/DraftDataStore.kt
// ==========================================

package com.example.fawrikapl.core.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private const val DRAFT_STORE_NAME = "fawrika_draft_prefs"

// الميجريشن: بياخد اللي في SharedPreferences القديم ويحطه في DataStore أول مرة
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
