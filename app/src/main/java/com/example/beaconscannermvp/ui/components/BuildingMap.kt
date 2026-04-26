package com.example.beaconscannermvp.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.beaconscannermvp.navigation.DynamicBeaconGraph
import com.example.beaconscannermvp.navigation.NavConfig

/**
 * Dynamiczna mapa budynku — pozycje węzłów i krawędzie pochodzą z NavConfig (backend).
 *
 * - Szare linie     = korytarze (wszystkie krawędzie z grafu)
 * - Żółta linia     = wyznaczona trasa (BFS)
 * - Żółta kropka    = aktualna pozycja (pulsująca)
 * - Niebieska kropka = cel podróży
 */
@Composable
fun BuildingMap(
    modifier: Modifier = Modifier,
    navConfig: NavConfig,
    currentLocation: Int?,
    targetLocation: Int?
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = LinearOutSlowInEasing), RepeatMode.Restart
        ), label = "scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Restart),
        label = "alpha"
    )

    val route = remember(currentLocation, targetLocation) {
        if (currentLocation != null && targetLocation != null && currentLocation != targetLocation)
            DynamicBeaconGraph(navConfig.adjacency).calculateRoute(currentLocation, targetLocation)
        else emptyList()
    }

    Box(modifier = modifier.background(Color(0xFF0A0A18), RoundedCornerShape(12.dp))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun nodePos(nodeId: Int): Offset {
                val norm = navConfig.nodeIdToPos[nodeId] ?: Offset(0.5f, 0.5f)
                return Offset(norm.x * w, norm.y * h)
            }

            val corridorColor  = Color(0xFF2A2A4A)
            val routeColor     = Color(0xFFFFCC00)
            val corridorStroke = 22f
            val routeStrokeW   = 10f

            // Korytarze — rysuj każdą krawędź tylko raz
            val drawnEdges = mutableSetOf<Pair<Int, Int>>()
            for ((fromId, neighbors) in navConfig.adjacency) {
                for (toId in neighbors) {
                    val edge = minOf(fromId, toId) to maxOf(fromId, toId)
                    if (drawnEdges.add(edge)) {
                        drawLine(corridorColor, nodePos(fromId), nodePos(toId), strokeWidth = corridorStroke)
                    }
                }
            }

            // Podświetlona trasa
            for (i in 0 until route.size - 1) {
                drawLine(routeColor, nodePos(route[i]), nodePos(route[i + 1]), strokeWidth = routeStrokeW)
            }

            // Kropki węzłów
            for (nodeId in navConfig.adjacency.keys) {
                val p        = nodePos(nodeId)
                val isLoc    = nodeId == currentLocation
                val isTarget = nodeId == targetLocation

                drawCircle(Color.Black, radius = 20f, center = p)

                if (isLoc) {
                    drawCircle(
                        Color(0xFFFFCC00).copy(alpha = pulseAlpha),
                        radius = 18f * pulseScale,
                        center = p
                    )
                }

                val dotColor = when {
                    isLoc    -> Color(0xFFFFCC00)
                    isTarget -> Color(0xFF2288FF)
                    else     -> Color(0xFF445566)
                }
                drawCircle(dotColor, radius = 18f, center = p)

                if (isLoc || isTarget) {
                    drawCircle(Color.White, radius = 6f, center = p)
                }
            }
        }

        // Etykiety węzłów
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            for ((nodeId, label) in navConfig.nodeIdToLabel) {
                val normPos = navConfig.nodeIdToPos[nodeId] ?: continue
                val isLoc    = nodeId == currentLocation
                val isTarget = nodeId == targetLocation
                val color = when {
                    isLoc    -> Color(0xFFFFCC00)
                    isTarget -> Color(0xFF4499FF)
                    else     -> Color(0xFF667788)
                }
                val xPx = maxWidth  * normPos.x
                val yPx = maxHeight * (normPos.y - 0.12f)
                Text(
                    text = label.uppercase(),
                    color = color,
                    fontSize = 9.sp,
                    fontWeight = if (isLoc || isTarget) FontWeight.ExtraBold else FontWeight.Normal,
                    modifier = Modifier.offset(x = xPx - 24.dp, y = yPx - 7.dp)
                )
            }
        }
    }
}
