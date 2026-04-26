package com.example.beaconscannermvp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "ASYSTENT URZEDOWY",
            color = Color.Cyan, fontWeight = FontWeight.Bold, fontSize = 20.sp
        )
        Spacer(Modifier.height(32.dp))
        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(24.dp))
        Text(
            "Pobieranie konfiguracji budynku...",
            color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Błąd połączenia",
            color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 20.sp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            message,
            color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Sprawdź czy backend działa pod adresem:\n${com.example.beaconscannermvp.network.RetrofitClient.BASE_URL}",
            color = Color(0xFF888888), fontSize = 11.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        androidx.compose.material3.Button(onClick = onRetry) {
            Text("SPRÓBUJ PONOWNIE", fontSize = 15.sp)
        }
    }
}
