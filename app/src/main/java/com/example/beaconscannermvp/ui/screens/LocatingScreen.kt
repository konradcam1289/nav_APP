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
import com.example.beaconscannermvp.Destination

@Composable
fun LocatingScreen(
    destinations: List<Destination>,
    onManualSetLocation: (Destination) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("ASYSTENT URZEDOWY", color = Color.Cyan,
            fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(32.dp))
        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(24.dp))
        Text("Wykrywam Twoja lokalizacje...",
            color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Zbliz sie do dowolnego beacona",
            color = Color.Gray, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(40.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111111)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                destinations.forEach { d ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(d.name, color = Color.White, fontSize = 13.sp)
                        Text("${d.currentRssi} dBm",
                            color = if (d.currentRssi >= -60) Color.Green
                                    else if (d.currentRssi > -80) Color(0xFFFFAA00)
                                    else Color.Gray,
                            fontSize = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("lub wybierz recznie:", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        destinations.forEach { d ->
            OutlinedButton(
                onClick = { onManualSetLocation(d) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) { Text(d.name, color = Color.White) }
        }
    }
}
