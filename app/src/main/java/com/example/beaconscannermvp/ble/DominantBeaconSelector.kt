package com.example.beaconscannermvp.ble

/**
 * Wybiera dominujący węzeł (nodeId) na podstawie stabilizedMap<Int, Int>.
 *
 * - Próg domyślny -76 dBm (zamiast per-beacon — teraz konfiguracja pochodzi z API)
 * - Anti-collision gap (minGapDb): najsilniejszy musi być o minGapDb dBm silniejszy od drugiego
 * - Debounce: hits >= 1
 */
class DominantBeaconSelector(private val minGapDb: Int = 8) {

    private val defaultThreshold = -76
    private val hits = mutableMapOf<Int, Int>()

    /** Zwraca dominujący nodeId dla trybu NAWIGACJI. */
    fun evaluate(stabilizedMap: Map<Int, Int>): Int? {
        val candidates = stabilizedMap.entries
            .filter { (_, rssi) -> rssi > defaultThreshold }
            .sortedByDescending { it.value }

        val best       = candidates.firstOrNull()?.key
        val bestRssi   = candidates.firstOrNull()?.value ?: Int.MIN_VALUE
        val secondRssi = candidates.getOrNull(1)?.value ?: (bestRssi - minGapDb - 1)

        val winner = if (best != null && (bestRssi - secondRssi) >= minGapDb) best else null

        val activeIds = stabilizedMap.keys
        hits.keys.toList().forEach { if (it !in activeIds) hits.remove(it) }
        for (id in activeIds) {
            hits[id] = if (id == winner) (hits[id] ?: 0) + 1 else 0
        }
        return if ((hits[winner] ?: 0) >= 1) winner else null
    }

    /** Zwraca nodeId dla trybu LOKALIZACJI (bez debounce). */
    fun detectLocation(stabilizedMap: Map<Int, Int>): Int? {
        val candidates = stabilizedMap.entries
            .filter { (_, rssi) -> rssi >= defaultThreshold }
            .sortedByDescending { it.value }

        val bestRssi   = candidates.firstOrNull()?.value ?: return null
        val secondRssi = candidates.getOrNull(1)?.value ?: (bestRssi - minGapDb - 1)

        return if ((bestRssi - secondRssi) >= minGapDb) candidates.first().key else null
    }

    fun reset() = hits.clear()
}
