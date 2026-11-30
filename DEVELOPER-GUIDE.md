# Developer integration guide
Copyright (C) 2026 Craig M (M9XDT) — GPL-3.0-only. See LICENSE and COPYRIGHT.md.

## Start here
- Android: [standalone branch](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/android); Kotlin library, API 26+, Compose runtime observable state.
- iOS: [standalone branch](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/ios); Swift package, iOS 16+.
- These are integration components, not complete radio clients. No RemoteHams or FLEX network protocol, credentials, proprietary binaries or decompiled source are included.
- Build and test source first. Physical device verification is outstanding.

## Android app quick start

Use the source module so Gradle resolves the library dependencies. Pin this repository to a reviewed commit under `vendor/M9XDT-MidlandPTT` in your app's Gradle root. The Android module lives at `android/midland` on main and at `midland` on the Android package-root branch. The reference build uses Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17 and SDK 35. The Android library supports API 26 and later. Align plugin versions across the build if your app already loads AGP or Kotlin.

In the host's `settings.gradle.kts`, after its existing plugin and repository configuration:

```kotlin
include(":midland")
project(":midland").projectDir = file("vendor/M9XDT-MidlandPTT/android/midland")
```

In the host app module:

```kotlin
dependencies {
    implementation(project(":midland"))
}
```

If you use the CI AAR directly, add a file dependency and declare dependencies yourself. The AAR has no published dependency metadata. Use the Compose BOM and Compose Runtime plus AndroidX Annotation versions declared in [the library build file](android/midland/build.gradle.kts).

The library manifest supplies Bluetooth and audio declarations. Your app must request `BLUETOOTH_CONNECT` on Android 12 and later, and `RECORD_AUDIO` when it needs microphone capture. Pair one matching Dual Mike in system Bluetooth settings. The controller looks up bonded devices and requires exactly one matching name.

Create one controller in the host UI's lifecycle, on the main thread. This diagnostic wiring is suitable for checking reception of a physical press and release:

```kotlin
import android.content.Context
import com.m9xdt.midland.MidlandPttController

fun createMidlandDiagnostic(context: Context): MidlandPttController =
    MidlandPttController(
        context = context.applicationContext,
        start = { false },
        stop = {},
        onLink = { _, _ -> },
        onUnlink = {},
    )
```

When visible and focused, call `setForeground(true)`. On an explicit Connect action after permission is granted, call `connect()`. Show `status` and `verified` in the UI. The `connected` flag includes the connection attempt. On focus loss, call `setForeground(false)`. On teardown, call `disconnect()`. For audio routing and host PTT ownership, see [Android integration](#android-integration).

## iOS app quick start

Pin the canonical checkout under your project and add the local `ios` directory as a Swift package in Xcode. A local checkout of the iOS package-root branch can be added at its root. The package product and import are both `MidlandPTT`. Set an iOS 16 or later deployment target. Add a user-facing `NSBluetoothAlwaysUsageDescription` to the host's Info.plist. Add `NSMicrophoneUsageDescription` if the host uses microphone capture or runs the HFP record/playback diagnostic.

This SwiftUI view displays nearby candidates and registration or pairing status. Present it as a screen that owns the diagnostic connection.

```swift
import Foundation
import SwiftUI
import MidlandPTT

struct MidlandDiagnosticView: View {
    @StateObject private var midland = MidlandBluetooth()
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        List {
            Button("Scan for Dual Mike") { midland.scan() }
            ForEach(midland.devices) { device in
                Button(device.name) { midland.connect(device.id) }
            }
            Button("Disconnect") { midland.disconnect() }
            Text(midland.status)
            if let status = midland.registrationStatus {
                Text(String(format: "GAIA status 0x%02X", Int(status)))
            }
            if midland.verified {
                Text("PTT press and release observed")
            }
        }
        .onDisappear { midland.disconnect() }
        .onChange(of: scenePhase) { phase in
            if phase != .active { midland.disconnect() }
        }
    }
}
```

Use this sample with the registration guard revision in [draft PR #2](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/pull/2) or a later revision that includes it. That revision adds the public `registrationStatus` property. On the tested HW 2.0 / firmware 1.1.5 unit, iOS received status `0x07` and no usable GAIA notification stream. Treat it as a diagnostic result. The device can appear independently as an audio route. See [iOS integration](#ios-integration) for the host's responsibilities.

## Protocol reference
The transport differences were independently implemented using static analysis of CBTalk Android 2.3.3 and iOS 2.1.8 application binaries. Values below are reconstructed test vectors, not live packet captures.

| Item | Android RFCOMM | iOS GATT |
| --- | --- | --- |
| Registration | FF 01 00 01 00 0A 40 01 0B | 00 0A 40 01 0B |
| Normal press | FF 01 00 03 00 0A 40 03 0B 40 72 | 00 0A 40 03 0B 40 72 |
| Normal release | FF 01 00 03 00 0A 40 03 0B 40 73 | 00 0A 40 03 0B 40 73 |
| Reversed press | same prefix, final byte 70 | same prefix, final byte 70 |
| Reversed release | same prefix, final byte 71 | same prefix, final byte 71 |

Vendor 000A; user action registration 4001; notification 4003; event class 0B. Android uses SPP UUID 00001101-0000-1000-8000-00805F9B34FB. iOS command/response/data characteristics are respectively 00001101, 00001102, 00001103 with suffix -D102-11E1-9B23-00025B00A5A5. Android transport adds the serial framing header; iOS writes the GATT payload without it. iOS service discovery is intentionally dynamic; exact device service topology is not established by live tests. Do not treat registration sent as an acknowledged registration.

## Android integration
Source entry points:
- MidlandGaiaProtocol.kt: pure packet parsing and edge decoding.
- MidlandPttController.kt: RFCOMM lifecycle, diagnostic press/release, explicit arming, ownership callbacks, hold timeout.
- audio/MidlandAudioRoute.kt: modern communication-device routing and legacy SCO; route readiness and loss callback.
- audio/MidlandRouteIdentity.kt: device identity matching.

Use the host's existing connection and audio engine. On the UI thread instantiate MidlandPttController with context, start/stop callbacks and onLink/onUnlink callbacks. onLink receives device address and name; call MidlandAudioRoute.select(address, name). onUnlink should close the route. The route apply callback supplies the preferred input/output AudioDeviceInfo and whether strict routing is required. onLoss must disarm and stop local TX. The start callback must return false unless host TX authorization, verified routing, permission and connection state allow it; stop must release only TX owned by this accessory. The host must verify actual routedDevice of the live recording and playback streams before using microphone audio. Do not substitute phone microphone when strict route fails.

Pair a single Midland device, request runtime permissions, setForeground(true), connect, verify a down/up pair, then explicitly arm only when ready. Call setForeground(false) on focus loss/pause, disconnect on teardown. API 26–27 use exact device-name matching because port addresses are unavailable. Legacy SCO cannot force a specific headset; avoid multiple active headsets.

## iOS integration
Source entry points:
- MidlandGAIA.swift: GATT constants and decoder.
- MidlandBluetooth.swift: scan, explicit peripheral selection, registration, edge callback and invalidation.
- MidlandAudio.swift: HFP route selection and local microphone record/playback diagnostic.

Use one MidlandBluetooth instance on the main queue. Bind onEdge and onInvalidated to your host's PTT coordinator. scan(), select a Candidate by id with connect(id), observe connected/verified/pressed, test both edges while unarmed, then explicitly enable host TX. onInvalidated should unconditionally release any accessory-owned request and disarm. disconnect() on leaving foreground. The connected flag reports transport setup. The registrationStatus property reports the GAIA acknowledgement, with nil while no ACK has arrived. Notification edges require a zero ACK and completion of the transport write. Any nonzero ACK invalidates the connection’s PTT eligibility until reconnect. Diagnostic reads never emit edges. The host must enforce its own TX interlocks.

MidlandAudio.prepare(), select(id), test() offer local HFP testing; close() releases audio ownership. Host must coordinate its own live AVAudioSession and AVAudioEngine; the diagnostic is not a live radio capture/encode engine. CoreBluetooth peripheral UUID and HFP port UID cannot be reliably equated; manually confirm the same physical device and continuously validate the route.

## Host integration checklist
1. Pair and verify PTT edges without keying RF.
2. Select the microphone and verify actual input/output routes.
3. Explicitly arm only with authorized station access and a verified audio route.
4. Request PTT through the host's existing protocol and wait for its grant before sending microphone audio.
5. Release on button-up, cancellation, focus loss, route failure, transport failure, permission loss and hold timeout.
6. Configure a server-side TX timeout: loss of connection may prevent the unkey request arriving.
7. First RF tests must use an authorized dummy-load station. Log only necessary diagnostic data; never publish credentials.

## Licence
GPL-3.0-only applies to this standalone integration to the extent rights are held. Retain required notices and comply with the licence when distributing a combined work. Proprietary integration needs separate permission where GPL obligations are incompatible. Contact Craig M (M9XDT) for discussion. No endorsement by Midland, RemoteHams, FLEX or third-party app developers is implied.

## Physical iPhone discovery update (29 November 2026)

See [Dual Mike hardware findings](ios/HARDWARE-FINDINGS.md). The tested unit exposes write-only command, read-only response and read/write data characteristics, with no GAIA notification flags. The original notification-only assumption was incorrect for this device. An experimental polling fallback is included; it does not enable live PTT callbacks or set verified. The event mechanism is not yet established.
