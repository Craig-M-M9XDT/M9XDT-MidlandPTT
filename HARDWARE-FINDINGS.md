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
