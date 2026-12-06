# AndroWFi – Vendo Lite

Android-based, lightweight voucher Wi-Fi management app.

## Target setup
- One Android phone as the AndroWFi controller
- One Wi-Fi access point (TP-Link EAP110 or another compatible AP)
- Existing internet router / gateway

The Lite design avoids requiring an Omada Controller, mini PC, cloud server, or separate application server.

## Current development stage
The app foundation, local voucher database, voucher manager UI, and a single generic gateway adapter contract are in the repository. Actual gateway communication, captive portal, voucher redemption, client monitoring, and bandwidth enforcement are not implemented yet.

## Planned Lite modules
- Local voucher generation and management
- Simple gateway connection settings
- Customer voucher login portal
- Connected-client list
- Manual block / unblock and session expiration
- Per-client bandwidth limits where supported
- Basic WAN / access point status

## Technology
- Kotlin
- Jetpack Compose
- Room (SQLite)
- Gradle
- GitHub Actions Android build

## Build
GitHub Actions builds a debug APK on pushes and pull requests to `main`.

## Network limitation
An access point broadcasts Wi-Fi but does not necessarily authenticate vouchers or enforce bandwidth. Those controls must be supported by the existing gateway/router. The Android app cannot create those network capabilities by itself. We will target the user's existing hardware first and only add hardware if testing proves it is necessary.
