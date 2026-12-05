// ==========================================
// File: TransferModels.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

/** نفس رد /picks/ لكن بنقرأ منه الفلوس (bank) بس. الـbank بوحدة 0.1 مليون. */
data class ManagerPicksBankResponse(
    @SerializedName("entry_history") val entryHistory: EntryHistoryBankRawDto? = null
)

data class EntryHistoryBankRawDto(
    val bank: Int = 0,
    val value: Int = 0
)
