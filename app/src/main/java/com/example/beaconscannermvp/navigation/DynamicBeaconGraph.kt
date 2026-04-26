package com.example.beaconscannermvp.navigation

class DynamicBeaconGraph(private val adjacency: Map<Int, List<Int>>) {

    fun calculateRoute(from: Int, to: Int): List<Int> {
        if (from == to) return listOf(from)
        val queue = ArrayDeque<List<Int>>()
        val visited = mutableSetOf(from)
        queue.addLast(listOf(from))
        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            for (neighbor in adjacency[path.last()] ?: emptyList()) {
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
