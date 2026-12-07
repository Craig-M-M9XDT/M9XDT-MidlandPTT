// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.midland.universal

/** Observation only: no source, even a matched pair, authorizes radio TX. */
enum class PttTransport { ANDROID_KEY, ANDROID_MEDIA, BROADCAST, SPP, BLE, USB_CDC, MIDLAND_GAIA }
enum class PttEdge { DOWN, UP, CANCEL }
data class PttSource(val transport: PttTransport, val endpoint: String, val button: String)
data class PttSignal(val button: String, val edge: PttEdge)
enum class PttOutcome { HELD, PAIRED, DUPLICATE_DOWN, ORPHAN_UP, STALE_UP, CANCELLED, CAPACITY }
data class PttSample(
    val source: PttSource, val edge: PttEdge, val timeMs: Long,
    val outcome: PttOutcome, val holdMs: Long? = null
)

/** Single-thread, bounded diagnostic recorder. A source is session-local, not authenticated identity. */
class PttDiagnostics(private val historyLimit: Int = 128, private val heldLimit: Int = 32) {
    init { require(historyLimit in 1..1024 && heldLimit in 1..128) }
    private val held = mutableMapOf<PttSource, Long>()
    private val history = ArrayDeque<PttSample>()
    var active: Boolean = false
        private set
    val samples: List<PttSample> get() = history.toList()
    val heldSources: Set<PttSource> get() = held.keys.toSet()

    fun start() {
        held.clear()
        history.clear()
        active = true
    }

    /** End the diagnostic and discard every incomplete hold. Preserve the report. */
    fun stop(timeMs: Long) {
        if (!active) return
        for (source in held.keys.toList()) record(source, PttEdge.CANCEL, timeMs)
        active = false
    }

    fun cancelEndpoint(transport: PttTransport, endpoint: String, timeMs: Long) {
        for (source in held.keys.toList()) {
            if (source.transport == transport && source.endpoint == endpoint)
                record(source, PttEdge.CANCEL, timeMs)
        }
    }

    fun record(source: PttSource, edge: PttEdge, timeMs: Long): PttSample? {
        if (!active || timeMs < 0 || source.endpoint.length !in 1..96 || source.button.length !in 1..64) return null
        val down = held[source]
        var duration: Long? = null
        val outcome = when (edge) {
            PttEdge.DOWN -> when {
                down != null -> PttOutcome.DUPLICATE_DOWN
                held.size >= heldLimit -> PttOutcome.CAPACITY
                else -> { held[source] = timeMs; PttOutcome.HELD }
            }
            PttEdge.UP -> when {
                down == null -> PttOutcome.ORPHAN_UP
                timeMs < down -> PttOutcome.STALE_UP
                else -> { held.remove(source); duration = timeMs - down; PttOutcome.PAIRED }
            }
            PttEdge.CANCEL -> { held.remove(source); PttOutcome.CANCELLED }
        }
        val sample = PttSample(source, edge, timeMs, outcome, duration)
        if (history.size == historyLimit) history.removeFirst()
        history.addLast(sample)
        return sample
    }
}
