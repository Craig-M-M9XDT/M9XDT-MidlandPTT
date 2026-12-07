// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.midland.universal

/**
 * Independently implemented from published Zello and OpenPOC interface specifications.
 * Decoders only: no serial connection, BLE discovery, USB permission or radio control.
 */
object PublishedPttProfiles {
    private val broadcasts = mapOf(
        "com.zello.ptt.down" to PttSignal("primary", PttEdge.DOWN),
        "com.zello.ptt.up" to PttSignal("primary", PttEdge.UP),
        "com.zello.intent.buttonExtra1.down" to PttSignal("secondary", PttEdge.DOWN),
        "com.zello.intent.buttonExtra1.up" to PttSignal("secondary", PttEdge.UP),
        "poc.radio.ptt.down" to PttSignal("primary", PttEdge.DOWN),
        "poc.radio.ptt.up" to PttSignal("primary", PttEdge.UP)
    )
    val broadcastActions: Set<String> get() = broadcasts.keys.toSet()

    fun broadcast(action: String): PttSignal? = broadcasts[action]

    /** Pass one complete ASCII SPP message, after transport framing. */
    fun spp(message: String): PttSignal? = when (message.trimEnd('\r', '\n')) {
        "+PTTS=P" -> PttSignal("primary", PttEdge.DOWN)
        "+PTTS=R" -> PttSignal("primary", PttEdge.UP)
        else -> null
    }

    /** A known characteristic's one-byte button state. First value is baseline, not a press. */
    fun ble(previous: Int?, current: Int): List<PttSignal> {
        if (previous == null || previous !in 0..255 || current !in 0..255) return emptyList()
        return listOf(0x01 to "primary", 0x04 to "secondary").mapNotNull { (mask, name) ->
            val before = previous and mask != 0
            val after = current and mask != 0
            if (before == after) null else PttSignal(name, if (after) PttEdge.DOWN else PttEdge.UP)
        }
    }

    /** Pass exactly one complete CDC message; odd states are down, even states are up. */
    fun usbCdc(message: ByteArray): PttSignal? {
        if (message.size != 2) return null
        val button = when (message[0].toInt() and 0xff) {
            0x46 -> "primary"
            0x66 -> "secondary"
            else -> return null
        }
        return PttSignal(button, if (message[1].toInt() and 1 != 0) PttEdge.DOWN else PttEdge.UP)
    }
}
