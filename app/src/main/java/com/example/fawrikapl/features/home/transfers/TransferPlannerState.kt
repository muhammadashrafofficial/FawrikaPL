// ==========================================
// File: TransferPlannerState.kt
// تحميل الفلوس والماتشات لمخطط التحويلات
// ==========================================

package com.example.fawrikapl.features.home.transfers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TransferPlanData(
    val managerId: Int,
    val bankTenths: Int,
    val startGw: Int,
    val outlooks: Map<Int, PlayerOutlook>
)

sealed interface TransferPlanState {
    object Loading : TransferPlanState
    object NeedTeam : TransferPlanState
    object Error : TransferPlanState
    data class Ready(val data: TransferPlanData) : TransferPlanState
}

@Composable
fun rememberTransferPlanState(
    players: List<PlayerDto>,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    startGw: Int,
    reloadKey: Int = 0
): State<TransferPlanState> {
    val managerId = managerInfo?.id
    val currentEvent = managerInfo?.currentEvent ?: 0
    val picksKey = managerPicks.map { it.playerId }
    val playersReady = players.isNotEmpty()
    return produceState<TransferPlanState>(
        initialValue = TransferPlanState.Loading,
        managerId, picksKey, playersReady, startGw, reloadKey
    ) {
        if (managerId == null || managerId <= 0 || managerPicks.isEmpty()) {
            value = TransferPlanState.NeedTeam
            return@produceState
        }
        if (!playersReady) {
            value = TransferPlanState.Loading
            return@produceState
        }
        value = TransferPlanState.Loading
        value = try {
            val bank = withContext(Dispatchers.IO) {
                RetrofitClient.api.getManagerPicksBank(managerId, currentEvent.coerceAtLeast(1))
                    .entryHistory?.bank ?: 0
            }
            val fixtures = FixturesRepository.getSeason()
            TransferPlanState.Ready(
                TransferPlanData(
                    managerId = managerId,
                    bankTenths = bank,
                    startGw = startGw,
                    outlooks = buildOutlooks(players, fixtures, startGw)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TransferPlanState.Error
        }
    }
}
