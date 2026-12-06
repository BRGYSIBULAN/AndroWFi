# AndroWFi Network Adapter Architecture

## Goal
Keep the voucher engine and local database vendor-neutral. Network-specific behavior belongs in adapters that implement `NetworkAdapter`.

## Planned targets
- TP-Link Omada
- MikroTik RouterOS
- Ubiquiti UniFi
- Generic gateway with a documented API, RADIUS, or captive portal interface

## Adapter contract
Each adapter must explicitly implement:
- Connection test
- Capability discovery
- Connected-client listing
- Voucher redemption / authorization
- Per-client block and unblock
- Per-client bandwidth limits

An adapter must return a failure for unsupported operations. The app must never display a successful network action unless the gateway confirms it.

## Important distinction
An access point broadcasts Wi-Fi; it is not necessarily the gateway that authenticates users, routes traffic, or enforces bandwidth. Compatibility depends on the exact AP model, hardware revision, firmware, controller, and gateway.

## Current status
This commit adds only the shared data models, adapter interface, and platform registry. It does **not** yet connect to Omada, MikroTik, UniFi, or a generic gateway. No real network controls are active yet.
