# M9XDT Midland PTT — Android
Standalone Kotlin library for Midland Dual Mike integration. GPL-3.0-only. See COPYRIGHT.md and LICENSE. Original project: Craig M (M9XDT), 29 November 2026.

Build with JDK 17, Gradle 8.9 and Android SDK 35: `gradle :midland:testDebugUnitTest :midland:assembleDebug`. Min API 26. Compose runtime is used for observable state. Import com.m9xdt.midland and com.m9xdt.midland.audio. No RCForb networking, codecs or credentials included.

Pair one Midland, enable Calls, close CBTalk, request RECORD_AUDIO and (API 31+) BLUETOOTH_CONNECT. Use the controllers on the main thread. The Android Bluetooth controller waits for that device's headset profile before opening RFCOMM. A host can select its verified audio route in `onLink` and close it in `onUnlink`. Route loss must disarm and release host PTT. Host code must verify the actual recording route, station authorization, server grant, PTT ownership, microphone permission and foreground state. Arm explicitly after an off-station press/release test. Disarm on route/focus loss and disconnect on pause. A server-side timeout is essential.

On RFCOMM SPP `00001101-0000-1000-8000-00805F9B34FB`, send `0F2B 01`, then `0304` approximately 72 ms later. After the successful firmware reply, register with `4001 0B` and wait for `C001 00 0B` before processing button events. Normal press/release are `4003 0B 40 72` and `4003 0B 40 73`. Reverse mode maps `70` and `71`. Disconnect clears held, verified and armed state, and releases any request owned by this controller.

The sequence was captured from CBTalk startup and verified in RCForb Midland Test on a Galaxy J5 running Android 9 with DUAL MIKE firmware 1.1.5. The lower button produced both edges, and closing the RFCOMM link while it was held cleared PTT. The test stayed off-station. Audio routing, other firmware and live transmission remain unverified.

For closed-source distribution, request a separate licence; GPLv3 does not grant a proprietary linking exception.
