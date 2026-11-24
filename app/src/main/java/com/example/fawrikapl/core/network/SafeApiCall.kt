// ==========================================
// File: SafeApiCall.kt
// ==========================================

package com.example.fawrikapl.core.network


import android.util.Log
import kotlinx.coroutines.CancellationException

/** ينفّذ الطلب ويرجّع null لو فشل (من غير ما يبلع الإلغاء). */
suspend fun <T> safeApiCall(tag: String, block: suspend () -> T): T? =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("SafeApiCall", "$tag failed", e)
        null
    }
