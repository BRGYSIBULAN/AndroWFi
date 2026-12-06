# AndroWFi – Vendo Lite

AndroWFi is an Android-based Piso WiFi / voucher vendo controller. The Android phone is intended to be the **controller, customer portal host, and network gateway**. The project is local-first and is built through GitHub Actions.

> **Project status:** Early development. Voucher management and a local HTTP portal exist in the source. Full gateway routing, captive-portal enforcement, client blocking, bandwidth control, and the target hardware topology are not yet implemented or verified.

## Required target topology

The intended network order is:

```text
PLDT MODEM / ROUTER
        |
        | Upstream internet connection
        v
ANDROID PHONE — ANDROWFI CONTROLLER
        |
        | Downstream network / routed customer traffic
        v
TP-LINK EAP ACCESS POINT
        |
        | Customer Wi-Fi
        v
CUSTOMER DEVICES
```

### Role of each device

- **PLDT modem/router:** Supplies the internet connection. The design should not depend on a particular SIM or ISP.
- **Android phone:** Runs AndroWFi and is intended to act as the central controller, voucher server, customer portal host, session manager, and gateway that enforces customer access.
- **TP-Link EAP (EAP110 or another compatible model):** Provides Wi-Fi access to customer devices. It is an access point, not the AndroWFi controller.
- **Customer devices:** Join the EAP Wi-Fi and use the AndroWFi voucher portal before receiving authorized internet access.

**No Omada Controller, OC200, mini PC, Raspberry Pi, separate server, or other controller device is part of the target design.** The Android phone is the only controller.

### Critical networking requirement

The Android phone must be able to receive upstream internet from the PLDT modem and provide a separate downstream network to the EAP, while routing customer traffic through AndroWFi. A phone that is merely connected as another Wi-Fi client on the PLDT modem's network cannot block or authorize the other clients' internet traffic.

Android routing/forwarding, the required network interfaces, DHCP/addressing, DNS/portal access, and per-client traffic enforcement must therefore be implemented and tested on the actual phone. Do not treat the target topology as working until those tests pass. The EAP must not be connected in a way that lets customer traffic bypass the Android gateway.

## Project goals

- Recreate the core behavior of a Piso WiFi voucher system.
- Use one Android phone as the only controller and enforcement point.
- Use the existing PLDT internet connection as the upstream source.
- Use a TP-Link EAP as the customer Wi-Fi access point.
- Support voucher creation, redemption, timed sessions, pause/play, and customer monitoring.
- Enforce internet authorization, expiration, and speed policies at the gateway.
- Keep voucher data and session records local; avoid paid cloud services and a separate controller.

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
- Gateway adapter contracts are architectural foundations only; no working PLDT or TP-Link EAP enforcement adapter is currently included.

### Background operation
- A foreground-service implementation has been added to host the local portal separately from the main screen.
- It is intended to display an ongoing Android notification while the service is running.
- **Not yet verified:** latest build success, behavior when the app is backgrounded or the screen is locked, and recovery after Android terminates the process.

## Current limitations

The current portal is a local voucher validation and session-recording feature. It does **not** yet provide full Piso WiFi enforcement.

The following still require implementation and real-device testing:

- Android phone operating as the actual upstream-to-downstream gateway in the target topology.
- A supported way to connect the PLDT modem to the phone and the phone to the EAP without customer traffic bypassing the phone.
- DHCP, DNS, routing, and customer network configuration for the downstream EAP network.
- Automatic captive-portal discovery/redirection and access to the portal before voucher redemption.
- Actual internet authorization and disconnection when a session expires or is paused.
- Enforcing each voucher's download and upload speed limits.
- Discovering connected clients and reliably identifying their devices.
- Blocking and unblocking individual customers at the Android gateway.
- Anti-tethering controls, if technically enforceable on the selected network path.
- Confirmed compatibility with the selected PLDT modem, Android phone, and TP-Link EAP.
- Reliable background operation and restart behavior on the actual Android device.

An EAP access point provides Wi-Fi connectivity; it does not automatically make the Android phone a gateway or enforce AndroWFi vouchers. All customer traffic must pass through the Android phone for AndroWFi to enforce access and session policies. If the phone cannot provide that routing and enforcement with the available interfaces and Android version, the exact target topology cannot deliver full Piso WiFi behavior without changing the network hardware or topology.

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

A successful build confirms that the source compiles. It does not prove that Android gateway routing, router/AP integration, captive portal redirection, or real Wi-Fi access control works.

## Development roadmap

1. Verify the latest foreground-service build and expose clear server status/errors in the app.
2. Validate the target physical network path: PLDT upstream → Android controller → EAP downstream.
3. Confirm the Android phone can route and forward customer traffic between the two sides without a bypass.
4. Implement downstream DHCP/DNS and a customer portal reachable before authentication.
5. Implement gateway-level voucher authorization, pause/play, and automatic expiry enforcement.
6. Implement per-client upload/download rate enforcement and connected-client monitoring.
7. Test reconnect, screen-lock, background, reboot, and long-running session behavior on the actual phone and EAP.

## Offline-first approach

AndroWFi is being developed local-first. Voucher records and sessions are stored on the Android device. No Supabase account or paid cloud service is required for the current development scope.
