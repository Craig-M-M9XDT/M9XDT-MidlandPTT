# Dual Mike physical-device findings — 29 November 2026

Copyright (C) 2026 Craig M (M9XDT). GPL-3.0-only; see LICENSE and COPYRIGHT.md.

## Observed on physical iPhone

M9XDT's RCForb iOS diagnostic identified DUALMIKE and reported the following characteristic properties. These are actual device discovery results, not a packet capture.

GAIA service: `00001100-D102-11E1-9B23-00025B00A5A5`

| Characteristic UUID (common suffix -D102-11E1-9B23-00025B00A5A5) | Properties | Interpretation |
| --- | --- | --- |
| 00001101 | 0x08 | Write |
| 00001102 | 0x02 | Read |
| 00001103 | 0x0A | Read/write |

Battery service 180F / characteristic 2A19: 0x12 (read, notify). No GAIA notification or indication properties were observed on this unit. The original notification-only transport rejected it. The battery notification is not evidence of PTT events.

## Experimental fallback

The revised Swift controller preserves the notification transport for compatible devices. For a known GAIA service with writable command characteristic and readable response/data characteristics, it sends the existing registration command `00 0A 40 01 0B` and alternates reads at 75 ms timer intervals, with one outstanding read at a time and a two-second read timeout. Read frequency is not a guaranteed latency bound. This does not establish that the firmware actually makes fresh user-action events available via reads.

The public properties characteristicReport, readCount and pollPairDetected expose diagnostics. Changed values are logged in bounded history. The initial read of each characteristic is a baseline, not a new PTT event. An observed pair on the polling path is diagnostic only: it does not set verified or emit live onEdge callbacks. The host must not use pressed or pollPairDetected to key a radio. Registration write success is not a GAIA application-level acknowledgement.

## Remaining validation

1. Pair one Dual Mike, close CBTalk, connect through the revised controller.
2. Check readCount increases and copy characteristicReport.
3. Hold and release physical PTT repeatedly; compare returned bytes with reconstructed user-action vectors.
4. Establish freshness, event ordering, whether events are queued or cached, behavior with short presses, missed releases and disconnects. Do not enable transmission from polling until the event mechanism is established and independently verified.

The physical device properties are confirmed. Read-based PTT is a hypothesis under test, not a proven implementation. Android RFCOMM support is unchanged by this finding. The earlier static analysis remains relevant but does not substitute for hardware evidence.

Source development reference: [RCForb diagnostic commit](https://github.com/Craig-M-M9XDT/RCForb-Midland-Dual-Mic/commit/aed463542984d9137a04fb08af54106004e70e26).

## Physical test follow-up — registration and notification rejection

The iPhone diagnostic confirmed successful ATT writes and repeated reads, but a GAIA application-level response of `00 0A C0 01 07` after writing `00 0A 40 01 0B`. The meaning of status 07 for this device is not established. Data characteristic reads returned empty; no fresh PTT events were recorded. A later descriptor discovery showed CCCD 2902 on response characteristic 00001102, despite properties 0x02 (read only). Calling CoreBluetooth setNotifyValue(true) returned “The request is not supported.” This confirms that the presence of a CCCD alone does not establish usable notification support. Apple documents that direct writes to CCCD are not supported by its public CoreBluetooth API: https://developer.apple.com/documentation/corebluetooth/cbperipheral/writevalue(_:for:).

The read fallback remains diagnostic-only. Do not treat write completion as registration acceptance or use polled state to key RF. Next validation: compare the current official CBTalk app on the same iPhone and microphone, record pairing state, firmware version/model if available, and check whether a fresh standard pairing changes advertised properties. No hardware PTT compatibility claim is made.

Test app reference: https://github.com/Craig-M-M9XDT/RCForb-Midland-Dual-Mic/commit/46c9a02a679d0b219b84dbcc54001e39ca081e5c

 
## Independent protocol cross-check — 30 November 2026

The publicly accessible CSR 2015 Gaia.java reference identifies vendor 000A, notification registration 4001, event notification 4003, ACK flag 8000 and USER_ACTION event ordinal 11 (0B). Its Status enumeration covers 00 through 06: 02 is the generic authentication rejection, 06 is incorrect state; 07 is outside that reference. It is not established that Midland uses exactly this status table. Do not label 07 as an authentication error or as a specific Midland condition without matching evidence. Reference: https://github.com/qiu-yongheng/FastBleTool/blob/master/gaiaLibraryforEclipse/src/main/java/com/csr/gaia/library/Gaia.java (enum Status and EventId). This is protocol-reference evidence only; no third-party implementation code has been imported.

The ACK-gating change in draft PR 3 initially passed five Swift tests and the iOS simulator build (run 46404375079, commit 59e6c5a5c8c270bc13b7aa7145435554b40fdb3f). Follow-up registration-state tests cover missing ACK, ordering, polled success, sticky rejection, and reset on a fresh session; verify CI for the new commit separately. Neither build establishes physical interoperability. Next evidence needed: supported CBTalk pairing and PTT test, actual initialization trace with timestamps and characteristic identity, and comparison against the existing diagnostic. No new device write commands are introduced by this change.
