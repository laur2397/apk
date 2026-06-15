package com.research.moneromobile.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Punte intre serviciul de minerit (care ruleaza in fundal) si interfata.
 * Serviciul scrie starea aici; interfata o observa reactiv.
 */
object MiningRepository {

    private val _stats = MutableStateFlow(MiningStats())
    val stats: StateFlow<MiningStats> = _stats.asStateFlow()

    private val _config = MutableStateFlow(MiningConfig())
    val config: StateFlow<MiningConfig> = _config.asStateFlow()

    fun updateConfig(newConfig: MiningConfig) {
        _config.value = newConfig
    }

    fun updateStats(transform: (MiningStats) -> MiningStats) {
        _stats.value = transform(_stats.value)
    }

    fun reset() {
        _stats.value = MiningStats()
    }
}
