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

## CBTalk 2.1.8 iOS static re-verification — 30 November 2026

Original owner-supplied IPA SHA256 6fbe1a94fd2e54b74237a5e7f86ae4889272b5ad39a12a3155df540cad5b2665 and APK SHA256 039e5207ff1756dce71d3939682fe2d1572bde9f15bcacf3819a06caa777ff8a matched the archived records. iOS Mach-O ARM64 method metadata and Objective-C selector stubs were independently mapped to call sites. These are static observations, not hardware traces; no binary or disassembled code is published.

- CTE_DeviceManager class selection (0x1000ae1a8) maps exact uppercased peripheral names DUALMIKE and CBTALK to CTE_CBTalk; PTT-DUAL and DUALHEADSET have other classes.
- CTE_CBTalk coreServicesLoaded (0x100032604) requires battery, data, command and response characteristic references to be present.
- Base characteristic-discovery callback (0x100064328) explicitly requests response notification, requests other notification/indication subscriptions when advertised, and initiates descriptor discovery. Once coreServicesLoaded succeeds it calls activateGATT (0x100064650); no wait for descriptor or subscription callbacks on that path.
- Descriptor completion (0x100064790) calls readValueForCharacteristic; notification state callback (0x1000647a8) is empty in the base implementation. The prior consumer diagnostic instead waits for descriptor and subscription completion and polls later.
- CTE_CBTalk activateGATT (0x1000353c0) calls superclass activateGATT first (0x100035404), which constructs user-action registration 4001/0B (0x100063948). Additional device-specific settings/getter calls follow, not precede, that activation call. This does not rule out earlier initialization elsewhere in the application.
- Base writeCommand (0x100063e08) uses writeValue:forCharacteristic:type: with type 0 (with response). Its ACK queue advancement is separate from ATT completion. The base setup-complete flag is also set asynchronously; it is not proof of successful physical registration. Corrected method address: parseCommand is 0x100065608; 0x100064de0 is getterFor.
- Next bounded experiment: compare current delayed registration with registration immediately after discovery of the four required characteristics, record notification and descriptor callbacks and reads with monotonic timestamps. Use only the already identified registration command, no guessed configuration or unlock writes. Keep experimental events diagnostic-only. A live trace on the same microphone remains the decisive test.
