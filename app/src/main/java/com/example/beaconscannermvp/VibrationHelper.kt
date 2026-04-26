package com.example.beaconscannermvp

import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator

class VibrationHelper(private val vibrator: Vibrator) {
    private var lastVibTime: Long = 0

    fun doVibrate(rssi: Int) {
        val now = System.currentTimeMillis()
        val rate = when {
            rssi > -58 -> 180L
            rssi > -72 -> 500L
            else -> 1200L
        }

        if (now - lastVibTime > rate) {
            val attr = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .build()
            val power = if (rssi > -62) 255 else 180
            vibrator.vibrate(VibrationEffect.createOneShot(140, power), attr)
            lastVibTime = now
        }
    }

    fun startEvacuation() {
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 400), 0))
    }

    // TA FUNKCJA BYŁA POWODEM BŁĘDU - TERAZ JEST DODANA
    fun cancel() {
        vibrator.cancel()
    }
}