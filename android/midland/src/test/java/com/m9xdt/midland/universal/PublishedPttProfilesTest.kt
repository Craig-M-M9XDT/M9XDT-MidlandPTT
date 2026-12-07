// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.midland.universal

import org.junit.Assert.*
import org.junit.Test

class PublishedPttProfilesTest {
    private val down = PttSignal("primary", PttEdge.DOWN)
    private val up = PttSignal("primary", PttEdge.UP)

    @Test fun exactBroadcastNamesOnly() {
        assertEquals(down, PublishedPttProfiles.broadcast("com.zello.ptt.down"))
        assertEquals(up, PublishedPttProfiles.broadcast("com.zello.ptt.up"))
        assertEquals(down, PublishedPttProfiles.broadcast("poc.radio.ptt.down"))
        assertEquals(up, PublishedPttProfiles.broadcast("poc.radio.ptt.up"))
        assertEquals(PttSignal("secondary", PttEdge.DOWN),
            PublishedPttProfiles.broadcast("com.zello.intent.buttonExtra1.down"))
        assertNull(PublishedPttProfiles.broadcast("com.zello.intent.buttonSOS.down"))
        assertNull(PublishedPttProfiles.broadcast("com.zello.ptt.down.fake"))
    }

    @Test fun exactSppPttMessagesOnly() {
        assertEquals(down, PublishedPttProfiles.spp("+PTTS=P\r\n"))
        assertEquals(up, PublishedPttProfiles.spp("+PTTS=R"))
        assertNull(PublishedPttProfiles.spp("+PTTB1=P"))
        assertNull(PublishedPttProfiles.spp("noise+PTTS=P"))
        assertNull(PublishedPttProfiles.spp("+PTTS=P\n+PTTS=R"))
    }

    @Test fun bleTracksTransitionsAndIgnoresFirstSampleAndOtherButtons() {
        assertTrue(PublishedPttProfiles.ble(null, 1).isEmpty())
        assertEquals(listOf(down), PublishedPttProfiles.ble(0, 1))
        assertEquals(listOf(up, PttSignal("secondary", PttEdge.DOWN)), PublishedPttProfiles.ble(1, 4))
        assertTrue(PublishedPttProfiles.ble(4, 4).isEmpty())
        assertTrue(PublishedPttProfiles.ble(0, 0x1a).isEmpty())
        assertTrue(PublishedPttProfiles.ble(0, 256).isEmpty())
    }

    @Test fun cdcUsesParityAndRequiresCompleteKnownMessage() {
        assertEquals(down, PublishedPttProfiles.usbCdc(byteArrayOf(0x46, 3)))
        assertEquals(up, PublishedPttProfiles.usbCdc(byteArrayOf(0x46, 2)))
        assertEquals(PttSignal("secondary", PttEdge.DOWN),
            PublishedPttProfiles.usbCdc(byteArrayOf(0x66, 0xff.toByte())))
        assertNull(PublishedPttProfiles.usbCdc(byteArrayOf(0x45, 1)))
        assertNull(PublishedPttProfiles.usbCdc(byteArrayOf(0x46)))
        assertNull(PublishedPttProfiles.usbCdc(byteArrayOf(0x46, 1, 0x46, 0)))
    }
}
