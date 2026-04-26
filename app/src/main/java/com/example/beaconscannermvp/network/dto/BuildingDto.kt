package com.example.beaconscannermvp.network.dto

import com.google.gson.annotations.SerializedName

data class BuildingDto(
    val id: Int,
    val code: String,
    val name: String,
    val floors: List<FloorDto> = emptyList(),
    @SerializedName("active_evacuation") val activeEvacuation: EvacuationAlertDto?
)

data class FloorDto(
    val id: Int,
    val level: Int,
    val nodes: List<NodeDto> = emptyList(),
    val edges: List<EdgeDto> = emptyList()
)

data class NodeDto(
    val id: Int,
    val x: Float,
    val y: Float,
    val label: String? = null,
    val beacons: List<BeaconDto> = emptyList(),
    val pois: List<PoiDto> = emptyList()
)

data class EdgeDto(
    val id: Int,
    @SerializedName("from_node") val fromNode: Int,
    @SerializedName("to_node") val toNode: Int,
    val distance: Float = 0f,
    @SerializedName("voice_instruction") val voiceInstruction: String = "",
    @SerializedName("visual_instruction") val visualInstruction: String = ""
)

data class BeaconDto(
    val id: Int,
    val code: String,
    @SerializedName("mac_address") val macAddress: String
)

data class PoiDto(
    val id: Int,
    val name: String,
    @SerializedName("qr_codes") val qrCodes: List<QrCodeDto> = emptyList()
)

data class QrCodeDto(
    val id: Int,
    @SerializedName("code_uuid") val codeUuid: String
)

data class EvacuationAlertDto(
    val id: Int,
    val status: String
)

data class BeaconMessageDto(
    val id: Int,
    val header: String = "",
    val body: String = "",
    val priority: Int = 0
)
