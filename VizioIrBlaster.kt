package com.omnicast.remote

import android.content.Context
import android.hardware.ConsumerIrManager

/**
 * Native 38kHz NEC Infrared transmitter for Android devices equipped with an IR blaster.
 * Preprogrammed with Vizio / Onn. Powered by VIZIO (55S4V1 / W4K55M-1030) 32-bit NEC codes (0x20DF).
 */
object VizioIrBlaster {
    private const val NEC_CARRIER_HZ = 38000

    private val vizioNecHexCodes: Map<String, Long> = mapOf(
        "Power" to 0x20DF10EF,
        "PowerOn" to 0x20DF23DC,
        "PowerOff" to 0x20DFA35C,
        "VolumeUp" to 0x20DF40BF,
        "VolumeDown" to 0x20DFC03F,
        "VolumeMute" to 0x20DF906F,
        "ChannelUp" to 0x20DF00FF,
        "ChannelDown" to 0x20DF807F,
        "Up" to 0x20DF02FD,
        "Down" to 0x20DF827D,
        "Left" to 0x20DFE01F,
        "Right" to 0x20DF609F,
        "Select" to 0x20DF22DD,
        "Back" to 0x20DF14EB,
        "Home" to 0x20DF3EC1,
        "Info" to 0x20DFC23D,
        "Play" to 0x20DF0DF2,
        "Pause" to 0x20DF5DA2,
        "Rev" to 0x20DFF10E,
        "Fwd" to 0x20DF718E,
        "InstantReplay" to 0x20DF58A7,
        "InputCycle" to 0x20DFD02F,
        "InputHDMI1" to 0x20DF738C,
        "InputHDMI2" to 0x20DF33CC,
        "InputHDMI3" to 0x20DF9768,
        "ClosedCaptions" to 0x20DF9C63,
        "PictureMode" to 0x20DFB24D,
        "AudioMode" to 0x20DF7887,
        "AppWatchFree" to 0x20DF52AD
    )

    fun hasIrEmitter(context: Context): Boolean {
        val mgr = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        return mgr?.hasIrEmitter() == true
    }

    fun transmitAction(context: Context, actionKey: String): Boolean {
        val mgr = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ?: return false
        if (!mgr.hasIrEmitter()) return false

        val necCode = vizioNecHexCodes[actionKey] ?: return false
        val pattern = encodeNec32(necCode)
        return try {
            mgr.transmit(NEC_CARRIER_HZ, pattern)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun encodeNec32(code: Long): IntArray {
        // 2 header timings + 32 bits * 2 timings + 1 trailing stop pulse = 67 ints (microseconds)
        val timings = IntArray(67)
        timings[0] = 9000
        timings[1] = 4500
        var idx = 2
        for (bit in 31 downTo 0) {
            timings[idx++] = 560
            val isOne = ((code ushr bit) and 1L) == 1L
            timings[idx++] = if (isOne) 1690 else 560
        }
        timings[idx] = 560
        return timings
    }
}
