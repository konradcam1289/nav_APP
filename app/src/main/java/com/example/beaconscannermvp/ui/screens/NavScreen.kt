package com.example.beaconscannermvp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.beaconscannermvp.navigation.NavConfig
import com.example.beaconscannermvp.navigation.NavDestination
import com.example.beaconscannermvp.navigation.NavigationLogic
import com.example.beaconscannermvp.ui.components.BuildingMap

@Composable
fun NavScreen(
    navConfig: NavConfig,
    detectedLocation: Int?,
    selectedTarget: NavDestination?,
    navigationText: String,
    liveRssi: Int,
    navLogic: NavigationLogic,
    onStopNavigation: () -> Unit,
    onBeginLocating: () -> Unit
) {
    val locLabel = detectedLocation?.let { navLogic.locationLabel(it) } ?: "?"

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "$locLabel -> ${selectedTarget?.name ?: "?"}",
            color = Color.Cyan, fontSize = 15.sp, textAlign = TextAlign.Center
        )

        BuildingMap(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            navConfig = navConfig,
            currentLocation = detectedLocation,
            targetLocation = selectedTarget?.nodeId
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = navigationText,
                color = Color.White, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        }

        Text("RSSI: $liveRssi dBm", color = Color.Gray, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))

        Button(
            onClick = onStopNavigation,
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(bottom = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A5CB4))
        ) { Text("ZMIEN CEL", fontSize = 15.sp) }

        Button(
            onClick = onBeginLocating,
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(bottom = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D5A27))
        ) { Text("GDZIE JESTEM?", fontSize = 15.sp) }

        Button(
            onClick = onStopNavigation,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF555555))
        ) { Text("STOP", fontSize = 15.sp) }
    }
}
