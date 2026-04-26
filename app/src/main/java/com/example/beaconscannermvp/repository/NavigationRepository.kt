package com.example.beaconscannermvp.repository

import androidx.compose.ui.geometry.Offset
import com.example.beaconscannermvp.network.RetrofitClient
import com.example.beaconscannermvp.network.dto.BeaconMessageDto
import com.example.beaconscannermvp.network.dto.EvacuationAlertDto
import com.example.beaconscannermvp.navigation.EdgeInstruction
import com.example.beaconscannermvp.navigation.NavConfig
import com.example.beaconscannermvp.navigation.NavDestination

object NavigationRepository {

    suspend fun loadBuildingConfig(buildingCode: String): Result<NavConfig> = runCatching {
        val dto = RetrofitClient.api.getBuilding(buildingCode)

        val macToNodeId = mutableMapOf<String, Int>()
        val macToBeaconCode = mutableMapOf<String, String>()
        val nodeIdToLabel = mutableMapOf<Int, String>()
        val nodeIdToPos = mutableMapOf<Int, Offset>()
        val adjacency = mutableMapOf<Int, MutableList<Int>>()
        val edgeInstructions = mutableMapOf<Pair<Int, Int>, EdgeInstruction>()
        val destinations = mutableListOf<NavDestination>()
        val qrCodeToNodeId = mutableMapOf<String, Int>()

        for (floor in dto.floors) {
            for (node in floor.nodes) {
                nodeIdToLabel[node.id] = node.label ?: "Punkt ${node.id}"
                nodeIdToPos[node.id] = Offset(node.x, node.y)
                adjacency.getOrPut(node.id) { mutableListOf() }

                for (beacon in node.beacons) {
                    val mac = beacon.macAddress.uppercase()
                    macToNodeId[mac] = node.id
                    macToBeaconCode[mac] = beacon.code
                }

                for (poi in node.pois) {
                    destinations.add(NavDestination(poi.id.toString(), poi.name, node.id))
                    for (qr in poi.qrCodes) {
                        qrCodeToNodeId[qr.codeUuid] = node.id
                    }
                }
            }

            for (edge in floor.edges) {
                adjacency.getOrPut(edge.fromNode) { mutableListOf() }.add(edge.toNode)
                adjacency.getOrPut(edge.toNode) { mutableListOf() }.add(edge.fromNode)
                val inst = EdgeInstruction(edge.voiceInstruction, edge.visualInstruction, edge.distance)
                edgeInstructions[edge.fromNode to edge.toNode] = inst
                // Jeśli backend nie zapisuje obu kierunków, dodaj odwrotny z tym samym komunikatem
                if (edgeInstructions[edge.toNode to edge.fromNode] == null) {
                    edgeInstructions[edge.toNode to edge.fromNode] = inst
                }
            }
        }

        // Jeśli brak POI — użyj węzłów z beaconami jako celów nawigacji
        if (destinations.isEmpty()) {
            for ((nodeId, label) in nodeIdToLabel) {
                if (macToNodeId.values.contains(nodeId)) {
                    destinations.add(NavDestination(nodeId.toString(), label, nodeId))
                }
            }
        }

        NavConfig(
            buildingName = dto.name,
            macToNodeId = macToNodeId,
            macToBeaconCode = macToBeaconCode,
            nodeIdToLabel = nodeIdToLabel,
            nodeIdToPos = nodeIdToPos,
            adjacency = adjacency,
            edgeInstructions = edgeInstructions,
            destinations = destinations,
            qrCodeToNodeId = qrCodeToNodeId
        )
    }

    suspend fun checkEvacuation(buildingCode: String): EvacuationAlertDto? =
        runCatching { RetrofitClient.api.getBuilding(buildingCode).activeEvacuation }.getOrNull()

    suspend fun loadBeaconMessages(beaconCode: String): List<BeaconMessageDto> =
        runCatching { RetrofitClient.api.getBeaconMessages(beaconCode) }.getOrElse { emptyList() }
}
