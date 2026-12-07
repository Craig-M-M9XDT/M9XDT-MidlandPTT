# Anysecu N60 / W2 Plus hardware probe

Copyright (C) 2026 Craig M (M9XDT). GPL-3.0-only.

The original N60 / W2 Plus is advertised with Android 7.0 (API 24), 1 GB RAM and 8 GB storage. Anysecu says the key values may need adjustment for third-party PTT apps. VoxDMR reports working PTT and side keys on an Android 7 W2 Plus; its troubleshooting guide describes GPIO buttons with keycode 0 and a nonzero scan code. These are useful leads, not identification of the N60's exact code or proof that our software works on the radio.

The new :n60probe application compiles the existing universal diagnostic sources directly. It is deliberately independent of the API 26 Midland AAR and RCForb app. Minimum API 24, no native binaries (no 32-bit/64-bit APK split needed), no network, microphone or accessibility permissions, no radio login or RF. Existing library and radio app minimum versions are unchanged.

## Test

1. Install the debug APK from the CI artifact M9XDT-N60-PTT-Probe or build locally using Gradle 8.9, JDK 17 and Android SDK 35: gradle -p android :n60probe:assembleDebug
2. Close other PTT apps, open M9XDT PTT Probe, tap Start and press/release the wired hand mic several times. Try the radio's programmable PTT and side buttons separately. Stop then Copy the report.
3. Share the report with the developer. It includes model, Android release, API, ABI, normalized input pairs and raw key/scan codes, including keycode zero and virtual events. It does not include serial numbers, MAC addresses, credentials or intent extras.
4. If there are no events, record whether Zello is receiving the button, then try ADB commands below. Some ROMs send package-targeted broadcasts, which this app cannot see. The test app recognizes only the published Zello/OpenPOC action set. No vendor broadcast is assumed for N60.

    adb shell getprop ro.build.version.release
    adb shell getprop ro.build.version.sdk
    adb shell getprop ro.product.cpu.abilist
    adb shell getevent -lt

Access to getevent depends on the device's permissions. Use Ctrl+C to stop and share only relevant button events. No root, firmware changes or hidden APIs are necessary for the probe. No background service. It stops when focus is lost, preserving incomplete-hold cancellation in the report. Raw key events do not authorize TX.

## Sources

- https://www.szanysecu.com/h-pd-162.html (manufacturer)
- https://www.voxdmr.com/radios/ (W2 Plus compatibility report)
- https://www.voxdmr.com/docs/troubleshooting/ (GPIO scan code notes)
- https://dvswitch.org/Documents/Mobile/Android/DVSM/support.html (configurable keycodes 230/142, not confirmed for N60)

No hardware testing yet. CI checks the APK minimum SDK, verifies its debug signature, and produces a checksum. Debug signatures may change between CI runs. RCForb integration, audio route tests and any Android 7 host dependency audit remain separate tasks.
