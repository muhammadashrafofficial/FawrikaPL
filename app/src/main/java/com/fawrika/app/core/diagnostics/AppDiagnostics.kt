package com.fawrika.app.core.diagnostics

import android.os.SystemClock
import android.util.Log
import com.fawrika.app.core.data.FawrikaLocalDb
import kotlinx.coroutines.CancellationException

/**
 * طبقة مراقبة الأعطال والأداء المحلية (Crash & Latency Diagnostics).
 * تسجل الأعطال غير المعالجة والطلبات البطيئة محلياً في SQLite لتسهيل التشخيص
 * وجاهزة للربط المباشر مع Firebase Crashlytics عند تفعيله.
 */
object AppDiagnostics {

    private const val TAG = "FawrikaDiag"
    private const val SLOW_OP_THRESHOLD_MS = 2_500L

    @Volatile
    private var localDb: FawrikaLocalDb? = null

    @Volatile
    private var crashHandlerInstalled = false

    fun install(db: FawrikaLocalDb) {
        localDb = db
        if (crashHandlerInstalled) return
        crashHandlerInstalled = true

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val stack = Log.getStackTraceString(throwable)
                db.insertDiagnostic(
                    level = "CRASH",
                    tag = thread.name,
                    message = throwable.message ?: throwable.javaClass.simpleName,
                    stacktrace = stack
                )
            } catch (_: Exception) {
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun recordNonFatal(tag: String, throwable: Throwable, contextMessage: String? = null) {
        if (throwable is CancellationException) return
        val msg = buildString {
            if (!contextMessage.isNullOrBlank()) append(contextMessage).append(": ")
            append(throwable.message ?: throwable.javaClass.simpleName)
        }
        Log.w(TAG, "[$tag] $msg", throwable)
        localDb?.insertDiagnostic(
            level = "ERROR",
            tag = tag,
            message = msg,
            stacktrace = Log.getStackTraceString(throwable)
        )
    }

    suspend fun <T> trace(tag: String, block: suspend () -> T): T {
        val start = SystemClock.elapsedRealtime()
        return try {
            val result = block()
            val elapsed = SystemClock.elapsedRealtime() - start
            if (elapsed >= SLOW_OP_THRESHOLD_MS) {
                logSlowOperation(tag, elapsed)
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            recordNonFatal(tag, e)
            throw e
        }
    }

    fun logSlowOperation(tag: String, elapsedMs: Long) {
        Log.d(TAG, "Slow operation [$tag]: ${elapsedMs}ms")
        localDb?.insertDiagnostic(
            level = "PERF",
            tag = tag,
            message = "Completed in ${elapsedMs}ms",
            stacktrace = null
        )
    }
}
