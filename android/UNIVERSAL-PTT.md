# Universal PTT diagnostic engine — phase 1

Copyright (C) 2026 Craig M (M9XDT). GPL-3.0-only. Independent implementation of documented interfaces; no third-party code imported or certification claimed.

## Scope

| Input | Implementation | Validation |
| --- | --- | --- |
| Android physical keys and HID-delivered keys | Host forwards KeyEvent; session-local device/key/scan/channel identity, repeats and cancellation handling | Unit tests of normalized observations; device test required |
| Media keys | Host forwards from its existing media session | No new MediaSession or AVRCP transport |
| Zello primary and extra button 1 broadcasts; OpenPOC primary broadcasts | Foreground runtime receiver, exact action names | Sender unauthenticated; diagnostic only |
| Zello SPP | Complete message decoder | No Bluetooth socket or stream framing |
| Zello BLE | One-byte known characteristic state decoder, first state is baseline | No device discovery, UUID profile registry or BLE connection |
| Zello USB CDC | Complete two-byte button message decoder | No USB permission, endpoint selection or stream framing |
| Midland GAIA | Existing separate driver unchanged | Existing hardware evidence applies only to its tested client/build |

No radio commands, automatic transmit, new TX duration limit, background service, new permissions, permanent mapping or device compatibility claims. The standalone Midland controller is a separate older implementation; the latest RemoteLink J5 startup/mapping and cutoff changes have not been synchronized in this phase.

## Host wiring

Use one AndroidPttProbe on the main thread. Start it only after an explicit user action on a visible, off-station diagnostic screen. Do not attach it to a transmitting radio session. Forward KeyEvent from the host's existing dispatchKeyEvent and, optionally, its MediaSession callback. Do not consume or alter the original key just to observe it. Read samples and heldSources on the main thread (for example on a UI refresh); the report is bounded and lives only in memory.

Call stop() when the screen closes, the app loses focus or is paused, or the test is cancelled; stop clears incomplete holds without fabricating a release. A device removal/change cancels its held key state. Start clears the previous session. The diagnostic uses local integer input IDs, which must not be saved as durable mappings. Do not supply MAC addresses, account information or private identifiers in endpoint strings.

Broadcasts are deliberately received only during the explicitly started diagnostic. Exact action matching is not authentication. Broadcasts may be targeted only at Zello by a particular ROM and therefore invisible to other apps; ordinary apps may also forge these actions. Never convert the diagnostic report, a paired observation, or unauthenticated broadcast into an RF PTT command. No intent extras are read.

For a physical test, close other PTT apps and disconnect from the station, start the diagnostic, then press/hold/release each physical button several times. Note handset model, Android version and firmware; compare which transport produces ordered pairs. Repeat with focus loss and unplug/disconnect while held. For the Anysecu N60, verify the actual Android version first (library min API 26). A device running Android 7 cannot install the current library host.

## Protocol sources

- Zello Hardware Partner Technical Integration (14 August 2026): https://support.zello.com/zw/zello-hardware-partner-technical-integration
- OpenPOC published vendor-neutral broadcast action names: https://openpoc.org/about

Zello USB CDC documents odd/even state parity, not just 01/00. BLE masks describe state transitions on a manufacturer-known characteristic, not arbitrary Bluetooth data. SPP framing must be established by the device profile. Do not treat these codecs as complete transport implementations.

## Build and next steps

Run gradle -p android :midland:testDebugUnitTest :midland:assembleDebug using Gradle 8.9, JDK 17, SDK 35. Unit tests cover bounded reports, same-source matching, long holds, duplicate and stale edges, cancellation and exact parser vectors. Confirm CI on the exact commit and then integrate a diagnostic-only screen into the host after review. Transport adapters require separate device-specific verification and owner-controlled TX interlocks. Existing host/station limits govern live transmission; this phase introduces no additional cutoff.
