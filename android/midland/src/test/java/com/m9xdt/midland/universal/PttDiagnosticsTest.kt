// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.midland.universal

import org.junit.Assert.*
import org.junit.Test

class PttDiagnosticsTest {
    private val a = PttSource(PttTransport.ANDROID_KEY, "input-1", "key-42")
    private val b = a.copy(endpoint = "input-2")
    private val media = a.copy(transport = PttTransport.ANDROID_MEDIA)

    @Test fun acceptsLongHoldWithoutExtraCutoffAndIgnoresRepeatedDown() {
        val probe = PttDiagnostics()
        assertNull(probe.record(a, PttEdge.DOWN, 0))
        probe.start()
        assertEquals(PttOutcome.HELD, probe.record(a, PttEdge.DOWN, 10)?.outcome)
        assertEquals(PttOutcome.DUPLICATE_DOWN, probe.record(a, PttEdge.DOWN, 4000)?.outcome)
        val pair = probe.record(a, PttEdge.UP, 25010)
        assertEquals(PttOutcome.PAIRED, pair?.outcome)
        assertEquals(25000L, pair?.holdMs)
        assertTrue(probe.heldSources.isEmpty())
    }

    @Test fun mismatchedOrStaleReleaseCannotCompletePair() {
        val probe = PttDiagnostics()
        probe.start()
        probe.record(a, PttEdge.DOWN, 100)
        assertEquals(PttOutcome.ORPHAN_UP, probe.record(b, PttEdge.UP, 200)?.outcome)
        assertEquals(PttOutcome.ORPHAN_UP, probe.record(media, PttEdge.UP, 200)?.outcome)
        assertEquals(PttOutcome.STALE_UP, probe.record(a, PttEdge.UP, 90)?.outcome)
        assertEquals(setOf(a), probe.heldSources)
        assertEquals(PttOutcome.PAIRED, probe.record(a, PttEdge.UP, 250)?.outcome)
    }

    @Test fun deviceLossAndStopCancelHoldsWithoutFabricatingRelease() {
        val probe = PttDiagnostics()
        probe.start()
        probe.record(a, PttEdge.DOWN, 100)
        probe.record(b, PttEdge.DOWN, 200)
        probe.cancelEndpoint(a.transport, a.endpoint, 300)
        assertEquals(setOf(b), probe.heldSources)
        probe.stop(400)
        assertTrue(probe.heldSources.isEmpty())
        assertFalse(probe.active)
        assertEquals(2, probe.samples.count { it.outcome == PttOutcome.CANCELLED })
        assertNull(probe.record(b, PttEdge.UP, 500))
        probe.start()
        assertEquals(PttOutcome.ORPHAN_UP, probe.record(b, PttEdge.UP, 600)?.outcome)
        assertEquals(1, probe.samples.size)
    }

    @Test fun historyAndConcurrentHoldsAreBounded() {
        val probe = PttDiagnostics(historyLimit = 2, heldLimit = 1)
        probe.start()
        probe.record(a, PttEdge.DOWN, 0)
        assertEquals(PttOutcome.CAPACITY, probe.record(b, PttEdge.DOWN, 1)?.outcome)
        probe.record(a, PttEdge.UP, 2)
        assertEquals(2, probe.samples.size)
        assertEquals(PttOutcome.CAPACITY, probe.samples.first().outcome)
        assertTrue(probe.heldSources.isEmpty())
    }
}
