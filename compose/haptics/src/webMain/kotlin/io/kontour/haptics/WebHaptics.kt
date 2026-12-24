package io.kontour.haptics

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.time.Duration

/**
 * The haptics of this browser: the Vibration API, where there is one, and a switch
 * that ticks in Safari on an iPhone.
 *
 * Chrome on Android has the Vibration API. It has no strength — only how long — so a
 * softer effect here is a shorter one, and a rumble is a run of short vibrations. A
 * browser also ignores it until the person has touched the page once. A desktop
 * browser may report it and have no motor to run.
 *
 * Safari has never had it. There every effect is the same light tick, played by a
 * hidden switch under the finger, so only what happens as somebody presses or drags
 * is felt: not a rumble, nor anything played by itself. It works in a Compose canvas
 * in a page that doesn't scroll, from the second touch on. Firefox took the
 * API out in 129, and nothing plays there.
 */
fun Haptics(): Haptics = WebHaptics()

@OptIn(ExperimentalWasmJsInterop::class)
private class WebHaptics : Haptics {
    private val available = canVibrate()
    private val switch = safariSwitch
    private var closed = false
    private val rumbles = mutableSetOf<WebRumble>()

    override val capability: HapticCapability
        get() = if (available) {
            HapticCapability(
                richness = HapticCapability.Richness.Basic,
                honoursStrength = false,
                rumble = HapticCapability.RumbleSupport.Pulsed,
                details = listOf("Vibration API: yes", "Strength becomes length; a rumble is a run of short pulses"),
            )
        } else if (switch != null) {
            HapticCapability(
                richness = HapticCapability.Richness.Basic,
                honoursStrength = false,
                rumble = HapticCapability.RumbleSupport.None,
                details = listOf(
                    "Vibration API: none",
                    "Safari's switch: yes. Every effect is one light tick, under a finger that is pressing or dragging",
                ),
            )
        } else {
            HapticCapability.None.copy(details = listOf("Vibration API: none"))
        }

    override fun play(effect: HapticEffect) {
        if (closed || !effect.audible) return
        switch?.let { return tick(it) }
        if (!available) return
        vibrate(webPattern(effect).joinToString(","))
    }

    override fun play(pattern: HapticPattern) {
        if (closed) return
        val entries = webPattern(pattern)
        if (entries.isEmpty()) return
        switch?.let { return tick(it) }
        if (available) vibrate(entries.joinToString(","))
    }

    override fun startRumble(intensity: Float, sharpness: Float, timeout: Duration): Rumble {
        if (closed || !available) return StoppedRumble
        // Rumbles whose lease ran out with nobody stopping them, let go of here:
        // the set held every one a page had ever started and not stopped.
        rumbles.filter { !it.isActive }.forEach { it.lapse() }
        val rumble = WebRumble(timeout.inWholeMilliseconds.toInt().coerceIn(RumbleStepMillis, LongestRumbleMillis))
        rumbles += rumble
        rumble.issue(unit(intensity), force = true)
        return rumble
    }

    override fun cancel() {
        rumbles.toList().forEach { it.stop() }
        if (available) vibrate("")
    }

    override fun close() {
        if (closed) return
        cancel()
        closed = true
    }

    /**
     * A run of pulses that ends by itself after its lease, with no timer: the
     * browser plays the whole array and stops. An update hands it a fresh one.
     */
    private inner class WebRumble(private val lengthMillis: Int) : Rumble {
        private var issuedAt = Double.NEGATIVE_INFINITY

        override val isActive: Boolean
            get() = active && now() - issuedAt < lengthMillis

        private var active = true

        /**
         * A fresh run of pulses while the lease holds, and nothing once it has
         * lapsed — as on Android and iOS.
         *
         * It asked whether the rumble had been *stopped* rather than whether it
         * was still live, so an update arriving after the lease had run out
         * started the vibration again for a whole new lease: a rumble that was
         * supposed to end itself when its owner went quiet came back on the
         * owner's next late word. A lapsed one is let go instead, without
         * silencing the device, because its own pulses have already ended and
         * whatever is playing now is somebody else's.
         */
        override fun update(intensity: Float, sharpness: Float) {
            if (isActive) issue(unit(intensity)) else lapse()
        }

        override fun stop() {
            if (!active) return
            // Silenced only while its own pulses can still be playing; past its
            // lease, what is playing is somebody else's. See [update].
            val live = isActive
            lapse()
            if (live) vibrate("")
        }

        /** Over, and forgotten: what [stop] does, short of silencing the device. */
        fun lapse() {
            active = false
            rumbles -= this
        }

        /** At most every [RumbleStepMillis]: each one restarts the vibration. */
        fun issue(intensity: Float, force: Boolean = false) {
            val t = now()
            if (!force && t - issuedAt < RumbleStepMillis) return
            issuedAt = t
            vibrate(webRumble(intensity, lengthMillis).joinToString(","))
        }
    }

    private companion object {
        const val RumbleStepMillis = 100

        /** As long as a browser's array allows at the rumble's period. */
        const val LongestRumbleMillis = (WebMostEntries / 2) * 70
    }
}

/** Whether this browser has `navigator.vibrate` at all. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun canVibrate(): Boolean = js(
    "typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function'"
)

/**
 * `navigator.vibrate` with [pattern], comma-separated milliseconds; an empty one
 * stops whatever is playing. A string because it crosses into both the JS and the
 * Wasm world the same way.
 */
@OptIn(ExperimentalWasmJsInterop::class)
private fun vibrate(pattern: String): Boolean = js(
    """(function(p){try{
        return navigator.vibrate(p.length ? p.split(',').map(Number) : 0);
    }catch(e){return false;}})(pattern)"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun now(): Double = js("Date.now()")
