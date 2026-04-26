package com.example.beaconscannermvp

import androidx.compose.runtime.*

class Destination(
    val id: String,
    val name: String,
    val nodeId: Int,
    val macAddress: String = ""
) {
    var currentRssi by mutableStateOf(-100)
}
