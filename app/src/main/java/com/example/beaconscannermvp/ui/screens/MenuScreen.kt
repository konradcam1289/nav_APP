package com.example.beaconscannermvp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.beaconscannermvp.Destination
import com.example.beaconscannermvp.navigation.NavConfig
import com.example.beaconscannermvp.navigation.NavDestination
import com.example.beaconscannermvp.navigation.NavigationLogic
import com.example.beaconscannermvp.ui.components.BuildingMap

@Composable
fun MenuScreen(
    beaconNodes: List<Destination>,
    navDestinations: List<NavDestination>,
    navConfig: NavConfig,
    detectedLocation: Int?,
    selectedTarget: NavDestination?,
    navLogic: NavigationLogic,
    onStartNavigation: (NavDestination) -> Unit,
    onBeginLocating: () -> Unit,
    onStartQR: () -> Unit,
    onStartEvacuation: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "ASYSTENT URZEDOWY", color = Color.Cyan,
            fontWeight = FontWeight.Bold, fontSize = 18.sp
        )
        Spacer(Modifier.height(6.dp))

        val locLabel = detectedLocation?.let { navLogic.locationLabel(it) } ?: "Nieznana"
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF002244)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Jestes: ", color = Color.Gray, fontSize = 14.sp)
                Text(locLabel, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Monitor RSSI wszystkich węzłów z beaconami
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111111)),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                beaconNodes.forEach { d ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(d.name, color = Color.White, fontSize = 11.sp)
                        Text(
                            "${d.currentRssi} dBm",
                            color = if (d.currentRssi > -75) Color.Green else Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        BuildingMap(
            modifier = Modifier.fillMaxWidth().height(160.dp).padding(bottom = 8.dp),
            navConfig = navConfig,
            currentLocation = detectedLocation,
            targetLocation = selectedTarget?.nodeId
        )

        Text("Gdzie chcesz pojsc?", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))

        navDestinations.forEach { dest ->
            val isCurrentLoc = detectedLocation == dest.nodeId
            Button(
                onClick = { onStartNavigation(dest) },
                enabled = !isCurrentLoc,
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).height(58.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCurrentLoc) Color(0xFF333333) else Color(0xFF1A5CB4)
                )
            ) {
                Text(
                    if (isCurrentLoc) "${dest.name} (tu jestes)" else "Idz do: ${dest.name}",
                    fontSize = 17.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onBeginLocating,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D5A27))
        ) { Text("GDZIE JESTEM?", fontSize = 15.sp) }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onStartQR,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF444444))
        ) { Text("SKANER QR", fontSize = 14.sp) }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onStartEvacuation,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
        ) { Text("ALARM EWAKUACJA", fontSize = 14.sp) }
    }
}
