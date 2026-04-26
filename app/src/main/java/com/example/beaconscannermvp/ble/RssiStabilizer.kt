package com.example.beaconscannermvp.ble

/**
 * Filtracja sygnalu RSSI.
 *
 * 1. EMA (alpha=0.4)       – wygladza pojedyncze skoki
 * 2. Rolling buffer         – ostatnie windowSize probek EMA
 * 3. Variance gate          – odrzuca sygnal gdy stdDev > maxStdDev
 *
 * requireFull=false  → zwraca wynik juz z 1 probki (tryb LOCATING / NAVIGATING)
 * requireFull=true   → czeka na pelny bufor (nie uzywane aktualnie, zostaje dla przyszlosci)
 */
class RssiStabilizer(
    private val windowSize: Int  = 3,
    private val emaAlpha: Float  = 0.4f,
    private val maxStdDev: Float = 12f
) {
    private data class State(
        val buf: ArrayDeque<Int> = ArrayDeque(),
        var ema: Float           = 0f,
        var initialized: Boolean = false
    )
    private val states = mutableMapOf<String, State>()

    fun addSample(mac: String, rssi: Int) {
        val key   = mac.uppercase()
        val state = states.getOrPut(key) { State() }

        state.ema = if (!state.initialized) {
            state.initialized = true
            rssi.toFloat()
        } else {
            emaAlpha * rssi + (1f - emaAlpha) * state.ema
        }

        if (state.buf.size >= windowSize) state.buf.removeFirst()
        state.buf.addLast(state.ema.toInt())
    }

    fun getStabilized(mac: String, requireFull: Boolean = true): Int? {
        val state = states[mac.uppercase()] ?: return null
        val buf   = state.buf
        if (requireFull && buf.size < windowSize) return null
        if (buf.isEmpty()) return null

        if (buf.size >= windowSize) {
            val mean   = buf.average()
            val stdDev = Math.sqrt(buf.sumOf { (it - mean) * (it - mean) } / buf.size).toFloat()
            if (stdDev > maxStdDev) return null
        }

        val sorted = buf.sorted()
        return sorted[sorted.size / 2]
    }

    fun clear() = states.clear()
}
