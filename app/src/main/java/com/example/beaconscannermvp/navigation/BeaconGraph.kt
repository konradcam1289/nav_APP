package com.example.beaconscannermvp.navigation

import com.example.beaconscannermvp.ble.BeaconId

/**
 * Graf budynku w ksztalcie litery T.
 *
 *   B3 (WC) ──── B2 (Rozwidlenie) ──── B4 (Sekretariat)
 *                       │
 *                  B1 (Wejscie)
 */
object BeaconGraph {
    private val edges: Map<BeaconId, List<BeaconId>> = mapOf(
        BeaconId.B1 to listOf(BeaconId.B2),
        BeaconId.B2 to listOf(BeaconId.B1, BeaconId.B3, BeaconId.B4),
        BeaconId.B3 to listOf(BeaconId.B2),
        BeaconId.B4 to listOf(BeaconId.B2)
    )

    /** BFS – zwraca najkrotsza sciezke z [from] do [to]. */
    fun calculateRoute(from: BeaconId, to: BeaconId): List<BeaconId> {
        if (from == to) return listOf(from)
        val queue   = ArrayDeque<List<BeaconId>>()
        val visited = mutableSetOf(from)
        queue.addLast(listOf(from))
        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            for (neighbor in edges[path.last()] ?: emptyList()) {
                if (neighbor == to) return path + neighbor
                if (neighbor !in visited) {
                    visited.add(neighbor)
                    queue.addLast(path + neighbor)
                }
            }
        }
        return emptyList()
    }
}
