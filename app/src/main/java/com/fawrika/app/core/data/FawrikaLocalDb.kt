package com.fawrika.app.core.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.features.home.analysis.AnalyzeUiState
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CachedFixturesRow(
    val fixtures: List<FixtureDto>,
    val updatedAt: Long
)

data class CachedManagerSnapshot(
    val managerId: Int,
    val gw: Int,
    val manager: ManagerDto,
    val picks: List<PickDto>,
    val updatedAt: Long
)

data class CachedAnalysisRow(
    val state: AnalyzeUiState,
    val updatedAt: Long
)

data class DiagnosticLogEntry(
    val id: Long,
    val level: String,
    val tag: String,
    val message: String,
    val stacktrace: String?,
    val createdAt: Long
)

data class LocalCacheSummary(
    val fixturesEntries: Int = 0,
    val managerSnapshots: Int = 0,
    val analysisEntries: Int = 0,
    val priceSnapshots: Int = 0,
    val diagnosticsCount: Int = 0
) {
    val totalCachedItems: Int
        get() = fixturesEntries + managerSnapshots + analysisEntries
}

/**
 * قاعدة بيانات SQLite محلية (Offline-First) مبنية على SQLiteOpenHelper مع وضع WAL
 * لتوفير كاش فوري للمباريات وتشكيلة المدير وتحليل الفريق وسجل الأسعار وسجل التشخيص.
 */
class FawrikaLocalDb(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    private val gson = Gson()
    private val fixtureListType = object : TypeToken<List<FixtureDto>>() {}.type
    private val pickListType = object : TypeToken<List<PickDto>>() {}.type

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TBL_FIXTURES (
                cache_key TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TBL_MANAGER_SNAPSHOTS (
                manager_id INTEGER NOT NULL,
                gw INTEGER NOT NULL,
                manager_json TEXT NOT NULL,
                picks_json TEXT NOT NULL,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY (manager_id, gw)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TBL_ANALYSIS_CACHE (
                cache_key TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TBL_PRICE_SNAPSHOTS (
                player_id INTEGER NOT NULL,
                day_key TEXT NOT NULL,
                price_tenths INTEGER NOT NULL,
                transfers_in_event INTEGER NOT NULL,
                transfers_out_event INTEGER NOT NULL,
                recorded_at INTEGER NOT NULL,
                PRIMARY KEY (player_id, day_key)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TBL_DIAGNOSTICS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                level TEXT NOT NULL,
                tag TEXT NOT NULL,
                message TEXT NOT NULL,
                stacktrace TEXT,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    // ------------------------------------------------------------------
    //                         Fixtures Cache
    // ------------------------------------------------------------------

    fun saveFixtures(cacheKey: String, fixtures: List<FixtureDto>) {
        if (fixtures.isEmpty()) return
        try {
            val values = ContentValues().apply {
                put("cache_key", cacheKey)
                put("payload", gson.toJson(fixtures))
                put("updated_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict(
                TBL_FIXTURES,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (e: Exception) {
            Log.w(TAG, "saveFixtures($cacheKey) failed", e)
        }
    }

    fun loadFixtures(cacheKey: String): CachedFixturesRow? {
        return try {
            readableDatabase.query(
                TBL_FIXTURES,
                arrayOf("payload", "updated_at"),
                "cache_key = ?",
                arrayOf(cacheKey),
                null,
                null,
                null
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null
                val json = cursor.getString(0)
                val updatedAt = cursor.getLong(1)
                val list: List<FixtureDto> = gson.fromJson(json, fixtureListType) ?: return null
                CachedFixturesRow(list, updatedAt)
            }
        } catch (e: Exception) {
            Log.w(TAG, "loadFixtures($cacheKey) failed", e)
            null
        }
    }

    // ------------------------------------------------------------------
    //                      Manager & Picks Snapshots
    // ------------------------------------------------------------------

    fun saveManagerSnapshot(managerId: Int, gw: Int, manager: ManagerDto, picks: List<PickDto>) {
        if (managerId <= 0) return
        try {
            val values = ContentValues().apply {
                put("manager_id", managerId)
                put("gw", gw)
                put("manager_json", gson.toJson(manager))
                put("picks_json", gson.toJson(picks))
                put("updated_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict(
                TBL_MANAGER_SNAPSHOTS,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (e: Exception) {
            Log.w(TAG, "saveManagerSnapshot($managerId, $gw) failed", e)
        }
    }

    fun loadLatestManagerSnapshot(managerId: Int, preferredGw: Int? = null): CachedManagerSnapshot? {
        if (managerId <= 0) return null
        return try {
            val selection = if (preferredGw != null) "manager_id = ? AND gw = ?" else "manager_id = ?"
            val args = if (preferredGw != null) arrayOf(managerId.toString(), preferredGw.toString()) else arrayOf(managerId.toString())
            val exact = readableDatabase.query(
                TBL_MANAGER_SNAPSHOTS,
                arrayOf("gw", "manager_json", "picks_json", "updated_at"),
                selection,
                args,
                null,
                null,
                "updated_at DESC",
                "1"
            ).use { cursor ->
                if (!cursor.moveToFirst()) null else {
                    val gw = cursor.getInt(0)
                    val mgr = gson.fromJson(cursor.getString(1), ManagerDto::class.java)
                    val picks: List<PickDto> = gson.fromJson(cursor.getString(2), pickListType) ?: emptyList()
                    val updatedAt = cursor.getLong(3)
                    if (mgr != null) CachedManagerSnapshot(managerId, gw, mgr, picks, updatedAt) else null
                }
            }
            exact ?: if (preferredGw != null) loadLatestManagerSnapshot(managerId, preferredGw = null) else null
        } catch (e: Exception) {
            Log.w(TAG, "loadLatestManagerSnapshot($managerId) failed", e)
            null
        }
    }

    fun clearManagerSnapshots(managerId: Int? = null) {
        try {
            if (managerId != null) {
                writableDatabase.delete(TBL_MANAGER_SNAPSHOTS, "manager_id = ?", arrayOf(managerId.toString()))
            } else {
                writableDatabase.delete(TBL_MANAGER_SNAPSHOTS, null, null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "clearManagerSnapshots failed", e)
        }
    }

    // ------------------------------------------------------------------
    //                         Analysis Cache
    // ------------------------------------------------------------------

    fun saveAnalysis(managerId: Int, gw: Int, state: AnalyzeUiState) {
        if (managerId <= 0) return
        try {
            val values = ContentValues().apply {
                put("cache_key", "${managerId}_$gw")
                put("payload", gson.toJson(state))
                put("updated_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict(
                TBL_ANALYSIS_CACHE,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } catch (e: Exception) {
            Log.w(TAG, "saveAnalysis($managerId, $gw) failed", e)
        }
    }

    fun loadAnalysis(managerId: Int, gw: Int): CachedAnalysisRow? {
        if (managerId <= 0) return null
        return try {
            readableDatabase.query(
                TBL_ANALYSIS_CACHE,
                arrayOf("payload", "updated_at"),
                "cache_key = ?",
                arrayOf("${managerId}_$gw"),
                null,
                null,
                null
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null
                val state = gson.fromJson(cursor.getString(0), AnalyzeUiState::class.java) ?: return null
                CachedAnalysisRow(state, cursor.getLong(1))
            }
        } catch (e: Exception) {
            Log.w(TAG, "loadAnalysis($managerId, $gw) failed", e)
            null
        }
    }

    // ------------------------------------------------------------------
    //                      Daily Price Snapshots
    // ------------------------------------------------------------------

    fun recordDailyPriceSnapshots(players: List<PlayerDto>) {
        if (players.isEmpty()) return
        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val now = System.currentTimeMillis()
        val db = writableDatabase
        try {
            db.beginTransaction()
            val stmt = db.compileStatement(
                """
                INSERT OR REPLACE INTO $TBL_PRICE_SNAPSHOTS
                (player_id, day_key, price_tenths, transfers_in_event, transfers_out_event, recorded_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent()
            )
            for (p in players) {
                stmt.clearBindings()
                stmt.bindLong(1, p.id.toLong())
                stmt.bindString(2, dayKey)
                stmt.bindLong(3, p.nowCost.toLong())
                stmt.bindLong(4, p.transfersInEvent.toLong())
                stmt.bindLong(5, p.transfersOutEvent.toLong())
                stmt.bindLong(6, now)
                stmt.executeInsert()
            }
            // احتفظ بآخر 30 يوم فقط لتفادي تضخم القاعدة
            val cutoff = now - 30L * 24 * 60 * 60_000L
            db.delete(TBL_PRICE_SNAPSHOTS, "recorded_at < ?", arrayOf(cutoff.toString()))
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            Log.w(TAG, "recordDailyPriceSnapshots failed", e)
        } finally {
            try {
                db.endTransaction()
            } catch (_: Exception) {
            }
        }
    }

    // ------------------------------------------------------------------
    //                         Diagnostics Log
    // ------------------------------------------------------------------

    fun insertDiagnostic(level: String, tag: String, message: String, stacktrace: String?) {
        try {
            val db = writableDatabase
            val values = ContentValues().apply {
                put("level", level)
                put("tag", tag)
                put("message", message.take(500))
                put("stacktrace", stacktrace?.take(4_000))
                put("created_at", System.currentTimeMillis())
            }
            db.insert(TBL_DIAGNOSTICS, null, values)
            db.execSQL(
                """
                DELETE FROM $TBL_DIAGNOSTICS
                WHERE id NOT IN (
                    SELECT id FROM $TBL_DIAGNOSTICS ORDER BY id DESC LIMIT $MAX_DIAGNOSTICS_ROWS
                )
                """.trimIndent()
            )
        } catch (_: Exception) {
        }
    }

    fun loadRecentDiagnostics(limit: Int = 30): List<DiagnosticLogEntry> {
        return try {
            val out = mutableListOf<DiagnosticLogEntry>()
            readableDatabase.query(
                TBL_DIAGNOSTICS,
                arrayOf("id", "level", "tag", "message", "stacktrace", "created_at"),
                null,
                null,
                null,
                null,
                "id DESC",
                limit.coerceIn(1, MAX_DIAGNOSTICS_ROWS).toString()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    out += DiagnosticLogEntry(
                        id = cursor.getLong(0),
                        level = cursor.getString(1),
                        tag = cursor.getString(2),
                        message = cursor.getString(3),
                        stacktrace = cursor.getString(4),
                        createdAt = cursor.getLong(5)
                    )
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getCacheSummary(): LocalCacheSummary {
        return try {
            val db = readableDatabase
            fun count(table: String): Int = db.rawQuery("SELECT COUNT(*) FROM $table", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            LocalCacheSummary(
                fixturesEntries = count(TBL_FIXTURES),
                managerSnapshots = count(TBL_MANAGER_SNAPSHOTS),
                analysisEntries = count(TBL_ANALYSIS_CACHE),
                priceSnapshots = count(TBL_PRICE_SNAPSHOTS),
                diagnosticsCount = count(TBL_DIAGNOSTICS)
            )
        } catch (_: Exception) {
            LocalCacheSummary()
        }
    }

    fun clearAllCaches() {
        try {
            writableDatabase.apply {
                delete(TBL_FIXTURES, null, null)
                delete(TBL_MANAGER_SNAPSHOTS, null, null)
                delete(TBL_ANALYSIS_CACHE, null, null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "clearAllCaches failed", e)
        }
    }

    fun clearDiagnostics() {
        try {
            writableDatabase.delete(TBL_DIAGNOSTICS, null, null)
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "FawrikaLocalDb"
        private const val DB_NAME = "fawrika_local_cache.db"
        private const val DB_VERSION = 1

        private const val TBL_FIXTURES = "fixtures_cache"
        private const val TBL_MANAGER_SNAPSHOTS = "manager_snapshots"
        private const val TBL_ANALYSIS_CACHE = "analysis_cache"
        private const val TBL_PRICE_SNAPSHOTS = "price_snapshots"
        private const val TBL_DIAGNOSTICS = "diagnostics_log"
        private const val MAX_DIAGNOSTICS_ROWS = 100
    }
}
