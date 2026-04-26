package com.example.beaconscannermvp

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.example.beaconscannermvp.navigation.NavConfig
import com.example.beaconscannermvp.navigation.NavDestination
import com.example.beaconscannermvp.navigation.NavigationLogic
import com.example.beaconscannermvp.repository.NavigationRepository
import com.example.beaconscannermvp.ui.screens.ErrorScreen
import com.example.beaconscannermvp.ui.screens.EvacScreen
import com.example.beaconscannermvp.ui.screens.LoadingScreen
import com.example.beaconscannermvp.ui.screens.LocatingScreen
import com.example.beaconscannermvp.ui.screens.MenuScreen
import com.example.beaconscannermvp.ui.screens.NavScreen
import com.example.beaconscannermvp.ui.screens.QRScannerScreen
import kotlinx.coroutines.*
import java.util.*
import java.util.concurrent.Executors

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    companion object {
        // Zmień na kod budynku zdefiniowany w backendzie (pole Building.code)
        private const val BUILDING_CODE = "MAIN"
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    private val bleScanner: BluetoothLeScanner? by lazy { bluetoothAdapter?.bluetoothLeScanner }

    // Tryby: LOADING | ERROR | LOCATING | MENU | NAVIGATING | QR_SCAN | EVACUATION
    private var appMode by mutableStateOf("LOADING")
    private var loadingError by mutableStateOf<String?>(null)

    // Konfiguracja pobrana z API
    private var navConfig by mutableStateOf<NavConfig?>(null)

    // Węzły z beaconami — dla monitora RSSI na ekranach LOCATING/MENU
    private var beaconNodes by mutableStateOf<List<Destination>>(emptyList())

    private var selectedTarget by mutableStateOf<NavDestination?>(null)
    private var detectedLocation by mutableStateOf<Int?>(null)
    private var liveRssi by mutableStateOf(-100)
    private var navigationText by mutableStateOf("Szukam lokalizacji...")

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var navLogic: NavigationLogic? = null
    private lateinit var vibHelper: VibrationHelper

    private var persistentScanRunning = false
    private var scanCallback: ScanCallback? = null
    private var evacuationPollJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        vibHelper = VibrationHelper(getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)

        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            loadConfig()
        }.launch(
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.CAMERA,
                Manifest.permission.VIBRATE
            )
        )

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    val cfg = navConfig
                    when (appMode) {
                        "LOADING" -> LoadingScreen()
                        "ERROR"   -> ErrorScreen(
                            message = loadingError ?: "Nieznany błąd",
                            onRetry = { loadConfig() }
                        )
                        "LOCATING" -> if (cfg != null) LocatingScreen(
                            destinations = beaconNodes,
                            onManualSetLocation = { dest -> manualSetLocation(dest, cfg) }
                        )
                        "MENU" -> if (cfg != null) MenuScreen(
                            beaconNodes = beaconNodes,
                            navDestinations = cfg.destinations,
                            navConfig = cfg,
                            detectedLocation = detectedLocation,
                            selectedTarget = selectedTarget,
                            navLogic = navLogic!!,
                            onStartNavigation = { startNavigation(it) },
                            onBeginLocating = { beginLocating() },
                            onStartQR = { appMode = "QR_SCAN" },
                            onStartEvacuation = { startEvacuation() }
                        )
                        "NAVIGATING" -> if (cfg != null) NavScreen(
                            navConfig = cfg,
                            detectedLocation = detectedLocation,
                            selectedTarget = selectedTarget,
                            navigationText = navigationText,
                            liveRssi = liveRssi,
                            navLogic = navLogic!!,
                            onStopNavigation = { stopNavigation() },
                            onBeginLocating = { beginLocating() }
                        )
                        "QR_SCAN" -> if (cfg != null) QRScannerScreen(
                            navConfig = cfg,
                            cameraExecutor = cameraExecutor,
                            onNavigateTo = { runOnUiThread { startNavigation(it) } },
                            onCancel = { appMode = "MENU" }
                        )
                        "EVACUATION" -> EvacScreen(onStop = { stopEvacuation() })
                    }
                }
            }
        }
    }

    private fun loadConfig() {
        appMode = "LOADING"
        loadingError = null
        stopPersistentScan()
        evacuationPollJob?.cancel()

        lifecycleScope.launch {
            NavigationRepository.loadBuildingConfig(BUILDING_CODE).fold(
                onSuccess = { cfg ->
                    navConfig = cfg

                    // Zbuduj listę węzłów z beaconami dla monitora RSSI
                    beaconNodes = cfg.macToNodeId.entries.map { (mac, nodeId) ->
                        Destination(
                            id = nodeId.toString(),
                            name = cfg.nodeIdToLabel[nodeId] ?: "Punkt $nodeId",
                            nodeId = nodeId,
                            macAddress = mac
                        )
                    }

                    navLogic = NavigationLogic(
                        config = cfg,
                        onSpeak = { speak(it) },
                        onUpdateVisual = { navigationText = it },
                        onNextBeacon = { mac -> Log.d("BeaconDebug", "onNextBeacon: $mac") },
                        onStop = { stopNavigation() },
                        onLocationDetected = { nodeId ->
                            detectedLocation = nodeId
                            appMode = "MENU"
                            speak(navLogic!!.locationAnnouncement(nodeId))
                        }
                    )

                    setupScanCallback(cfg)
                    startEvacuationPolling()
                    beginLocating()
                },
                onFailure = { e ->
                    Log.e("BeaconDebug", "Config load failed: ${e.message}")
                    loadingError = e.message ?: "Błąd sieci"
                    appMode = "ERROR"
                }
            )
        }
    }

    private fun setupScanCallback(cfg: NavConfig) {
        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val mac  = result.device.address.uppercase()
                val rssi = result.rssi
                if (mac !in cfg.macToNodeId) return
                runOnUiThread {
                    liveRssi = rssi
                    beaconNodes.find { it.macAddress.uppercase() == mac }?.currentRssi = rssi
                    navLogic?.updateAndCheck(mac, rssi, false, selectedTarget?.id)
                    if (appMode == "NAVIGATING") vibHelper.doVibrate(rssi)
                }
            }
            override fun onScanFailed(errorCode: Int) {
                Log.e("BeaconDebug", "Scan failed errorCode=$errorCode – restarting")
                persistentScanRunning = false
                startPersistentScan(cfg)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startPersistentScan(cfg: NavConfig) {
        if (persistentScanRunning) return
        persistentScanRunning = true
        val filters = cfg.macToNodeId.keys.map { mac ->
            ScanFilter.Builder().setDeviceAddress(mac.uppercase()).build()
        }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()
        bleScanner?.startScan(filters, settings, scanCallback)
        Log.d("BeaconDebug", "Persistent scan STARTED (${filters.size} beacons)")
    }

    @SuppressLint("MissingPermission")
    private fun stopPersistentScan() {
        if (!persistentScanRunning) return
        persistentScanRunning = false
        bleScanner?.stopScan(scanCallback)
        Log.d("BeaconDebug", "Persistent scan STOPPED")
    }

    private fun startEvacuationPolling() {
        evacuationPollJob = lifecycleScope.launch {
            while (isActive) {
                delay(30_000L)
                try {
                    val alert = NavigationRepository.checkEvacuation(BUILDING_CODE)
                    if (alert?.status == "active" && appMode != "EVACUATION") {
                        runOnUiThread { startEvacuation() }
                    }
                } catch (e: Exception) {
                    Log.w("BeaconDebug", "Evac poll error: ${e.message}")
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val cfg = navConfig ?: return
        if (appMode != "EVACUATION" && appMode != "LOADING" && appMode != "ERROR") {
            startPersistentScan(cfg)
        }
    }

    override fun onPause() {
        super.onPause()
        stopPersistentScan()
    }

    private fun beginLocating() {
        navLogic?.reset()
        navLogic?.startLocationDetection()
        appMode = "LOCATING"
        navigationText = "Szukam lokalizacji..."
        navConfig?.let { startPersistentScan(it) }
    }

    private fun manualSetLocation(dest: Destination, cfg: NavConfig) {
        navLogic?.stopLocationDetection()
        detectedLocation = dest.nodeId
        appMode = "MENU"
        speak("Ustawiono lokalizacje: ${cfg.nodeIdToLabel[dest.nodeId] ?: dest.name}.")
    }

    private fun startNavigation(target: NavDestination) {
        selectedTarget = target
        navLogic?.reset()
        navLogic?.setTarget(target.id)
        detectedLocation?.let { navLogic?.setCurrentLocation(it) }
        appMode = "NAVIGATING"
        navigationText = "Szukam beaconow..."
        navConfig?.let { startPersistentScan(it) }
    }

    private fun stopNavigation() {
        appMode = "MENU"
    }

    private fun startEvacuation() {
        stopPersistentScan()
        appMode = "EVACUATION"
        vibHelper.startEvacuation()
        speak("Alarm ewakuacyjny!")
    }

    private fun stopEvacuation() {
        vibHelper.cancel()
        appMode = "MENU"
        navConfig?.let { startPersistentScan(it) }
    }

    private fun speak(t: String) {
        if (!isTtsReady) return
        val uid = "nav_${System.currentTimeMillis()}"
        tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, uid)
    }

    override fun onInit(s: Int) {
        if (s == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale("pl", "PL"))
            isTtsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String) {}
                override fun onDone(utteranceId: String) {
                    runOnUiThread { navLogic?.onTtsDone(utteranceId) }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String) {
                    runOnUiThread { navLogic?.onTtsError(utteranceId) }
                }
            })
        }
    }
}
