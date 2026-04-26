package com.example.beaconscannermvp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.example.beaconscannermvp.navigation.NavConfig
import com.example.beaconscannermvp.navigation.NavDestination
import java.util.concurrent.ExecutorService

@Composable
fun QRScannerScreen(
    navConfig: NavConfig,
    cameraExecutor: ExecutorService,
    onNavigateTo: (NavDestination) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val pv = PreviewView(ctx)
                cameraProviderFuture.addListener({
                    val cp   = cameraProviderFuture.get()
                    val prev = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val scan = BarcodeScanning.getClient()
                    val ana  = ImageAnalysis.Builder().build().also {
                        it.setAnalyzer(cameraExecutor) { proxy ->
                            val img = proxy.image?.let { i ->
                                InputImage.fromMediaImage(i, proxy.imageInfo.rotationDegrees)
                            }
                            img?.let {
                                scan.process(it).addOnSuccessListener { barcodes ->
                                    barcodes.firstOrNull()?.rawValue?.let { qrValue ->
                                        // Szukaj po QR UUID z backendu, fallback na MAC adres
                                        val nodeId = navConfig.qrCodeToNodeId[qrValue]
                                            ?: navConfig.macToNodeId[qrValue.uppercase()]
                                        if (nodeId != null) {
                                            val dest = navConfig.destinations.find { it.nodeId == nodeId }
                                                ?: NavDestination(
                                                    nodeId.toString(),
                                                    navConfig.nodeIdToLabel[nodeId] ?: "Punkt $nodeId",
                                                    nodeId
                                                )
                                            onNavigateTo(dest)
                                        }
                                    }
                                }
                            }
                            proxy.close()
                        }
                    }
                    cp.unbindAll()
                    cp.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, prev, ana)
                }, ContextCompat.getMainExecutor(ctx))
                pv
            },
            modifier = Modifier.fillMaxSize()
        )
        Button(
            onClick = onCancel,
            modifier = Modifier.align(Alignment.BottomCenter).padding(40.dp)
        ) { Text("ANULUJ") }
    }
}
