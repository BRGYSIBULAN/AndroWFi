# AndroWFi – Vendo Lite

Android-based voucher WiFi vending controller.

## Current development stage
This repository contains the Android application foundation and dashboard prototype. Voucher persistence, network enforcement, EAP110 integration, speed testing, and device scheduling will be implemented in later milestones.

## Planned modules
- Dashboard and system status
- Voucher generation and redemption
- Connected-user management
- Per-user block / unblock and separate schedules
- WAN speed test and network monitoring
- Pluggable network adapter architecture for TP-Link Omada, MikroTik RouterOS, UniFi, and generic gateways (integration roadmap)

## Technology
- Kotlin
- Jetpack Compose
- Room (SQLite)
- Gradle
- GitHub Actions Android build

## Build
Open this repository in Android Studio (recent stable version), allow Gradle sync, then run the `app` configuration.

The GitHub Actions workflow also builds a debug APK on pushes and pull requests to `main`.

## Important network note
The Android app UI does not itself enforce voucher access or per-device bandwidth limits. A vendor-neutral adapter interface and platform registry now define the integration boundary. Actual Omada, MikroTik, UniFi, and generic gateway adapters are not implemented yet. Those features require a compatible gateway / captive portal integration. AP hardware, firmware, controller, and gateway capabilities must be verified before enabling network controls.
