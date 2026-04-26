package com.example.beaconscannermvp.navigation

import androidx.compose.ui.geometry.Offset

data class EdgeInstruction(
    val voice: String,
    val visual: String,
    val distanceM: Float = 0f
)

data class NavConfig(
    val buildingName: String,
    val macToNodeId: Map<String, Int>,
    val macToBeaconCode: Map<String, String>,
    val nodeIdToLabel: Map<Int, String>,
    val nodeIdToPos: Map<Int, Offset>,
    val adjacency: Map<Int, List<Int>>,
    val edgeInstructions: Map<Pair<Int, Int>, EdgeInstruction>,
    val destinations: List<NavDestination>,
    val qrCodeToNodeId: Map<String, Int>
)

data class NavDestination(
    val id: String,
    val name: String,
    val nodeId: Int
)
