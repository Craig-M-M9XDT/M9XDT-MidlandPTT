# Midland Dual Mike interoperability notes — 30 November 2026

Prepared by Craig M (M9XDT). These are protocol observations and reconstructed test vectors for independent implementation, not a guarantee of compatibility. No proprietary app binaries or decompiled implementation source are included.

## iOS BLE / GAIA

Service: `00001100-D102-11E1-9B23-00025B00A5A5`. Characteristic UUIDs share suffix `-D102-11E1-9B23-00025B00A5A5`: command 00001101, response 00001102, data 00001103.

| Purpose | GATT payload (hex) |
|---|---|
| Register user-action notification | 00 0A 40 01 0B |
| Expected press | 00 0A 40 03 0B 40 72 |
| Expected release | 00 0A 40 03 0B 40 73 |
| Expected reversed press | 00 0A 40 03 0B 40 70 |
| Expected reversed release | 00 0A 40 03 0B 40 71 |
| Observed rejection | 00 0A C0 01 07 |

The press/release vectors are reconstructed from static app analysis, not live captures. Vendor ID 000A, registration command 4001, event command 4003, event class 0B, ACK flag 8000. Status byte is fifth byte of registration ACK. Require application-level acceptance (00), not just successful GATT write. Status 07 remains unidentified for this device.

Physical iPhone testing with DUALMIKE firmware 1.1.5 / HW2.0 found command properties 0x08 (write), response 0x02 (read), data 0x0A (read/write); response has CCCD 2902 but CoreBluetooth rejected notification enablement. Battery characteristic supports notification, not evidence of PTT transport. Reading response gave rejection above; data empty and 252 reads did not yield PTT events. Polling is diagnostic only. Investigate supported pairing/initialization and whether the official app uses another transport. Do not infer authentication failure or guess commands. HFP audio and GATT control are separate; verify actual AVAudioSession route.

## Android classic RFCOMM

SPP service UUID `00001101-0000-1000-8000-00805F9B34FB`.

| Purpose | Serial frame (hex) |
|---|---|
| Register | FF 01 00 01 00 0A 40 01 0B |
| Press | FF 01 00 03 00 0A 40 03 0B 40 72 |
| Release | FF 01 00 03 00 0A 40 03 0B 40 73 |
| Reverse press | FF 01 00 03 00 0A 40 03 0B 40 70 |
| Reverse release | FF 01 00 03 00 0A 40 03 0B 40 71 |

Handle fragmented/coalesced serial frames; confirm actual communication audio route (HFP/SCO as supported by OS). Reconstructed vectors, no confirmed physical end-to-end Android PTT yet.

## Source and validation

- [Android integration branch](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/android)
- [iOS integration branch](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/ios)
- [Latest iOS registration-state development PR](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/pull/3)
- [Verified 9 Swift tests and simulator compilation, commit a87e2d9](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/actions/runs/46404836304)
- [Developer guide](DEVELOPER-GUIDE.md) and [hardware findings](ios/HARDWARE-FINDINGS.md).

The standalone implementation is GPL-3.0-only as documented in COPYRIGHT.md; upstream RCForb's declared MIT licence is distinct. No additional licence for copying standalone code into proprietary apps is granted here. Independently implementing protocol observations is distinct from copying the library. Contact Craig for a separate licensing discussion if needed.

Host applications own TX permission, verified audio route, explicit arming, server grant, and fail-safe release on disconnect/focus/route loss. Test with RF disabled first and with an authorized dummy-load station for live validation.
