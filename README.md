# AndroWFi – Vendo Lite

Lightweight Android-based voucher Wi-Fi controller.

## Target setup
- One Android phone running AndroWFi
- One Wi-Fi access point (TP-Link EAP110 or another compatible AP)
- Existing internet router / gateway

No Omada Controller, mini PC, cloud server, or separate application server is required by the target Lite design.

## Implemented in source
- Local voucher generation and Room database
- Voucher batch creation with price, validity and speed policy fields
- First-use voucher redemption logic
- Atomic one-time voucher validation
- Local session records with start and end times
- Embedded customer portal on the Android phone (HTTP port 8088)
- Simple gateway address / port settings and TCP reachability test
- Single generic gateway adapter contract

## Not implemented / not verified
- Automatic captive portal redirection
- Actual internet authorization or disconnection
- Enforcement of download / upload speed limits
- Real connected-device discovery from the router
- Persistent background server operation when Android stops the app
- Actual integration with PLDT router, EAP110, or another gateway

The customer portal currently validates a voucher and records a local session only. It does not grant internet access by itself.

## Technology
- Kotlin, Jetpack Compose
- Room (SQLite)
- NanoHTTPD local portal
- GitHub Actions Android build

## Build
GitHub Actions builds a debug APK on pushes and pull requests to `main`.

## Network limitation
An access point broadcasts Wi-Fi but does not necessarily authenticate vouchers or enforce bandwidth. Those controls must be supported by the existing gateway/router. We will test the existing equipment first and only add hardware if testing proves it necessary.
