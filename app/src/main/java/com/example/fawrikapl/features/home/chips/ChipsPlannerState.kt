// ==========================================
// File: ChipsPlannerState.kt
// تحميل بيانات مخطط الـchips وتحويلها لخطة
// ==========================================

package com.example.fawrikapl.features.home.chips

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.ChipUsageRawDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ChipsPlanState {
    object Loading : ChipsPlanState
    object NeedTeam : ChipsPlanState
    object Error : ChipsPlanState
    data class Ready(val plan: ChipsPlan) : ChipsPlanState
}

object ChipsPlannerRepository {
    suspend fun loadHistory(managerId: Int): List<ChipUsageRawDto> =
        withContext(Dispatchers.IO) {
            RetrofitClient.api.getManagerHistory(managerId).chips.orEmpty()
        }
}

/**
 * startGw = أول جولة لسه ممكن تلعب فيها chip (الجولة الجاية).
 * reloadKey: غيّره عشان تعمل إعادة تحميل (زر Retry).
 */
@Composable
fun rememberChipsPlanState(
    players: List<PlayerDto>,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    startGw: Int,
    reloadKey: Int = 0
): State<ChipsPlanState> {
    val managerId = managerInfo?.id
    val picksKey = managerPicks.map { it.playerId }
    val playersReady = players.isNotEmpty()
    return produceState<ChipsPlanState>(
        initialValue = ChipsPlanState.Loading,
        managerId, picksKey, playersReady, startGw, reloadKey
    ) {
        if (managerId == null || managerId <= 0 || managerPicks.isEmpty()) {
            value = ChipsPlanState.NeedTeam
            return@produceState
        }
        if (!playersReady) {
            value = ChipsPlanState.Loading
            return@produceState
        }
        value = ChipsPlanState.Loading
        value = try {
            val history = ChipsPlannerRepository.loadHistory(managerId)
            val fixtures = FixturesRepository.getSeason()
            ChipsPlanState.Ready(
                buildChipsPlan(
                    fixtures = fixtures,
                    picks = managerPicks,
                    players = players,
                    startGw = startGw.coerceIn(1, CHIPS_LAST_GW),
                    history = history
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ChipsPlanState.Error
        }
    }
}
