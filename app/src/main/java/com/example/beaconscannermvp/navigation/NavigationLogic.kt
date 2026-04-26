package com.example.beaconscannermvp.navigation

import android.util.Log
import androidx.compose.runtime.*
import com.example.beaconscannermvp.ble.DominantBeaconSelector
import com.example.beaconscannermvp.ble.RssiStabilizer

/**
 * Silnik nawigacji — działa na dynamicznej konfiguracji z API (NavConfig).
 * Identyfikatorem węzła jest Int (nodeId z backendu), nie hardkodowany enum.
 */
class NavigationLogic(
    private val config: NavConfig,
    private val onSpeak: (String) -> Unit,
    private val onUpdateVisual: (String) -> Unit,
    private val onNextBeacon: (String) -> Unit,
    private val onStop: () -> Unit,
    private val onLocationDetected: (Int) -> Unit = {}
) {
    private val graph = DynamicBeaconGraph(config.adjacency)
    private val stabilizer = RssiStabilizer()
    val selector = DominantBeaconSelector(minGapDb = 8)
    val stabilizedMap = mutableMapOf<Int, Int>()          // nodeId → stabilized RSSI
    private val stabilizedMapTime = mutableMapOf<Int, Long>()
    private val beaconTtlMs = 2_000L

    var currentLocation: Int? = null
        private set
    private var targetNodeId: Int? = null
    private var currentRoute: List<Int> = emptyList()
    private var routeIndex: Int = 0

    var isSpeaking: Boolean = false
    private var lastSpeakTime: Long = 0L
    private val cooldownMs = 800L
    private val watchdogMs = 6_000L

    private var locationDetectionActive = false
    private var locationStableCount = 0
    private var lastLocationCandidate: Int? = null
    private val locationStableRequired = 2

    var currentStep by mutableIntStateOf(1)
    var lastSpokenId = ""

    fun setTarget(destId: String) {
        val nodeId = config.destinations.find { it.id == destId }?.nodeId ?: return
        setTargetByNodeId(nodeId)
    }

    fun setTargetByNodeId(nodeId: Int) {
        targetNodeId = nodeId
        currentRoute = emptyList()
        routeIndex = 0
        currentLocation?.let { computeRoute(it) }
        Log.d("BeaconDebug", "Target set: nodeId=$nodeId route=$currentRoute")
    }

    fun setCurrentLocation(nodeId: Int) {
        currentLocation = nodeId
        if (targetNodeId != null) computeRoute(nodeId)
        Log.d("BeaconDebug", "Current location seeded: nodeId=$nodeId")
    }

    fun startLocationDetection() {
        locationDetectionActive = true
        locationStableCount = 0
        lastLocationCandidate = null
        Log.d("BeaconDebug", "Location detection started")
    }

    fun stopLocationDetection() {
        locationDetectionActive = false
        locationStableCount = 0
        lastLocationCandidate = null
    }

    fun updateAndCheck(mac: String, rssi: Int, isReturning: Boolean, selectedTargetId: String?) {
        if (isSpeaking && System.currentTimeMillis() - lastSpeakTime > watchdogMs) {
            Log.w("BeaconDebug", "TTS watchdog – force unlock")
            isSpeaking = false
        }

        stabilizer.addSample(mac, rssi)
        val nodeId = config.macToNodeId[mac.uppercase()] ?: return
        val stab = stabilizer.getStabilized(mac, requireFull = false) ?: return
        stabilizedMap[nodeId] = stab
        stabilizedMapTime[nodeId] = System.currentTimeMillis()

        val now = System.currentTimeMillis()
        val expired = stabilizedMapTime.entries.filter { now - it.value > beaconTtlMs }.map { it.key }
        expired.forEach { stabilizedMap.remove(it); stabilizedMapTime.remove(it) }

        Log.d("BeaconDebug", "MAC=$mac raw=$rssi stab=$stab nodeId=$nodeId isSpeaking=$isSpeaking")

        // ── Tryb LOCATING ────────────────────────────────────
        if (locationDetectionActive) {
            val candidate = selector.detectLocation(stabilizedMap)
            if (candidate != null && candidate == lastLocationCandidate) {
                locationStableCount++
                if (locationStableCount >= locationStableRequired) {
                    locationDetectionActive = false
                    locationStableCount = 0
                    currentLocation = candidate
                    Log.d("BeaconDebug", "Location confirmed: nodeId=$candidate")
                    onLocationDetected(candidate)
                }
            } else {
                lastLocationCandidate = candidate
                locationStableCount = if (candidate != null) 1 else 0
            }
            return
        }

        // ── Tryb NAVIGATING ──────────────────────────────────
        val dominant = selector.evaluate(stabilizedMap)

        if (dominant != null && dominant != currentLocation) {
            currentLocation = dominant
            if (targetNodeId != null) computeRoute(dominant)
        }

        if (targetNodeId == null || currentRoute.isEmpty() || dominant == null) return
        if (isSpeaking) return
        if (System.currentTimeMillis() - lastSpeakTime < cooldownMs) return
        if (routeIndex >= currentRoute.size) return
        if (dominant != currentRoute[routeIndex]) return

        if (routeIndex == currentRoute.size - 1) {
            onUpdateVisual("JESTEŚ U CELU!")
            triggerSpeak("Jesteś u celu. Punkt docelowy znajduje się przed Tobą.")
            targetNodeId = null; currentRoute = emptyList(); routeIndex = 0
            onStop()
        } else {
            val from = currentRoute[routeIndex]
            val to = currentRoute[routeIndex + 1]
            val inst = config.edgeInstructions[from to to]
            val toLabel = config.nodeIdToLabel[to] ?: "punkt $to"
            onUpdateVisual(inst?.visual ?: "IDŹ DO\n$toLabel")
            triggerSpeak(inst?.voice ?: "Idź do: $toLabel.")
            routeIndex++
            val nextMac = config.macToNodeId.entries.find { it.value == to }?.key ?: ""
            if (nextMac.isNotEmpty()) onNextBeacon(nextMac)
        }
    }

    fun onTtsDone(utteranceId: String) {
        isSpeaking = false
        Log.d("BeaconDebug", "TTS done $utteranceId")
    }

    fun onTtsError(utteranceId: String) {
        isSpeaking = false
        Log.w("BeaconDebug", "TTS error $utteranceId")
    }

    fun reset() {
        currentStep = 1; lastSpokenId = ""
        targetNodeId = null; currentRoute = emptyList(); routeIndex = 0
        currentLocation = null; isSpeaking = false; lastSpeakTime = 0L
        locationDetectionActive = false; locationStableCount = 0; lastLocationCandidate = null
        stabilizer.clear(); selector.reset(); stabilizedMap.clear(); stabilizedMapTime.clear()
    }

    fun locationLabel(nodeId: Int): String =
        config.nodeIdToLabel[nodeId] ?: "Punkt $nodeId"

    fun locationAnnouncement(nodeId: Int): String {
        val label = config.nodeIdToLabel[nodeId] ?: "punkt $nodeId"
        return "Jesteś przy: $label."
    }

    private fun computeRoute(from: Int) {
        val to = targetNodeId ?: return
        currentRoute = graph.calculateRoute(from, to)
        routeIndex = 0
        Log.d("BeaconDebug", "Route: $from → $to path=$currentRoute")
    }

    private fun triggerSpeak(text: String) {
        isSpeaking = true
        lastSpeakTime = System.currentTimeMillis()
        onSpeak(text)
    }
}
