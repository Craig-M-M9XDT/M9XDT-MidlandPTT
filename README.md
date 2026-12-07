# M9XDT MidlandPTT

Independent Midland Dual Mike Bluetooth PTT and audio integration for Android and iOS, initiated and directed by **Craig M (M9XDT)** on 29 November 2026.

**GPL-3.0-only.** Copyright (C) 2026 Craig M (M9XDT), to the extent rights are held. See [LICENSE](LICENSE) and [COPYRIGHT.md](COPYRIGHT.md) for terms, provenance and attribution. No proprietary linking exception is granted. Contact the project owner for separate licensing.

## Developer packages

Start with the [Android app quick start](DEVELOPER-GUIDE.md#android-app-quick-start) or the [iOS app quick start](DEVELOPER-GUIDE.md#ios-app-quick-start). Read the [complete developer integration guide](DEVELOPER-GUIDE.md) for the wire protocol, source entry points, host integration and testing requirements.

Direct branches: [Android](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/android) · [iOS](https://github.com/Craig-M-M9XDT/M9XDT-MidlandPTT/tree/ios).

| Platform | Source | Build |
| --- | --- | --- |
| Android | [Kotlin library](android/) | JDK 17, Gradle 8.9, SDK 35; API 26+ |
| iOS | [Swift package](ios/) | Swift 5.9+, iOS 16+ |

Android: `cd android && gradle :midland:testDebugUnitTest :midland:assembleDebug`.
iOS: `cd ios && swift test` on macOS, or add the local package in Xcode.

Both packages contain protocol parsing, Bluetooth PTT handling and platform-specific audio routing or diagnostics. The host application must implement safe PTT ownership, radio permission, verified audio routing, release on failure and server-side transmission timeout. Hardware validation remains outstanding.

## Provenance

Imported from the [original standalone integration extraction](https://github.com/Craig-M-M9XDT/RCForb-Midland-Dual-Mic/commit/81e279988f4c0cce605e76ac8aa411b51fa82dd7), retaining the source code, tests and notices. The earlier [Android extraction](https://github.com/Craig-M-M9XDT/RCForb-Midland-Dual-Mic/commit/b3e7fa2af73dd952c0a163f46b48eda624a3b27c) and [iOS extraction](https://github.com/Craig-M-M9XDT/RCForb-Midland-Dual-Mic/commit/5752b44cd63af5f6b50d1507edfaf1274ecbaf86) both passed their respective CI builds. This repository has independent history beginning with its own initial commit; previous development history remains in the linked source repository. No RCForb application, Midland binaries or decompiled proprietary source are included.

Independent project; not endorsed by Midland or RemoteHams. See the platform READMEs for limitations and protocol details.

## Codex development

Start with [AGENTS.md](AGENTS.md) and [DEVELOPMENT-HANDOVER.md](DEVELOPMENT-HANDOVER.md).

## Universal PTT (experimental)

See [Android universal PTT diagnostics](android/UNIVERSAL-PTT.md) for the first diagnostic-only multi-protocol layer. No new live TX support or hardware compatibility is claimed.

For the original Android 7 Anysecu N60 / W2 Plus, see the [standalone offline PTT probe](android/N60-PROBE.md).
