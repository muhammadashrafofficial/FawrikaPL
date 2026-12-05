// ==========================================
// File: ChipModels.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

/** رد /api/entry/{id}/history/ - إحنا محتاجين بس الـchips المستخدمة. */
data class ManagerHistoryResponse(
    val chips: List<ChipUsageRawDto>? = emptyList()
)

data class ChipUsageRawDto(
    /** wildcard / freehit / bboost / 3xc */
    val name: String = "",
    @SerializedName("event") val event: Int = 0
)
