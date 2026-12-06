# AndroWFi – Vendo Lite

A lightweight, Android-based voucher Wi-Fi vendo controller. The project is being developed for a simple setup that can be managed and tested using an Android phone and GitHub Actions.

> **Project status:** Early development. Voucher management and a local customer portal are present in the source. The foreground-service implementation has been added but its latest APK build and on-device behavior still need verification.

## Project goals

- Keep the setup simple and low-cost.
- Use one Android phone as the local controller.
- Support voucher creation, redemption, and session records.
- Work locally without requiring Supabase or another cloud backend.
- Add real Wi-Fi access control only through a compatible router/gateway integration.

## Target setup

- **Android phone:** AndroWFi controller and local portal host
- **Access point:** TP-Link EAP110 (or another compatible AP)
- **Internet:** Existing PLDT connection and router/gateway
- **Development/build:** GitHub repository and GitHub Actions

The Lite design does not require an Omada Controller, mini PC, cloud server, or separate application server.

## Features present in source

### Voucher management
- Create individual or bulk voucher codes.
- Configure price, validity duration, and download/upload speed policy values.
- Store voucher records locally using Room (SQLite).
- Track voucher states such as available, used, blocked, and expired.
- Support one-time redemption logic.

### Customer portal and sessions
- Embedded HTTP customer portal on port **8088**.
- Customers can enter a voucher code from a device connected to the same local network.
- Validate voucher codes and record a local session.
- Voucher validity begins when the voucher is first redeemed.
- Store session start and end times locally.

### Gateway settings
- Configure a gateway host/IP address and port.
- Run a TCP reachability check to the configured address.

### Background operation
- A foreground-service implementation has been added to host the local portal separately from the main screen.
- It displays an ongoing Android notification while the service is running.
- **Not yet verified:** latest build success, behavior when the app is backgrounded or the screen is locked, and recovery after Android terminates the process.

## Current limitations

The current portal is a local voucher validation and session-recording feature. It does **not** by itself provide full Wi-Fi vendo enforcement.

The following still require implementation and testing:

- Automatic captive-portal redirection for newly connected Wi-Fi clients.
- Actual internet authorization and disconnection when a session expires.
- Enforcing each voucher's download and upload speed limits.
- Discovering connected clients and reliably identifying their devices.
- Blocking and unblocking clients through the router/gateway.
- Confirmed integration with the PLDT router and TP-Link EAP110.
- Reliable background operation and restart behavior on real Android devices.

An access point provides Wi-Fi connectivity, but it does not automatically provide voucher authentication or per-user bandwidth enforcement. Those controls must be supported by a compatible gateway/router and integrated with AndroWFi.

## Technology

- Kotlin
- Jetpack Compose and Material 3
- Room database (SQLite)
- NanoHTTPD embedded HTTP server
- Android Foreground Service
- GitHub Actions for Android APK builds

## Build APK

GitHub Actions builds a debug APK when changes are pushed to the `main` branch.

1. Open the repository's **Actions** tab.
2. Select the latest **Android Build** workflow run.
3. Wait for the workflow to complete successfully.
4. Download the `debug-apk` artifact from that successful run.

A successful build confirms that the source compiles. It does not prove that router integration or real Wi-Fi access control works.

## Development roadmap

1. Verify the latest foreground-service build.
2. Test portal availability while the app is in the background and the screen is locked.
3. Add clear server running/stopped status and service controls in the app.
4. Improve service recovery and Android battery-management guidance.
5. Test the existing router/AP capabilities before implementing gateway-specific controls.
6. Implement and verify actual client authorization, expiration, blocking, and speed enforcement only when supported by the gateway.

## Offline-first approach

AndroWFi is being developed local-first. Voucher records and sessions are stored on the Android device. No Supabase account or paid cloud service is required for the current development scope.
