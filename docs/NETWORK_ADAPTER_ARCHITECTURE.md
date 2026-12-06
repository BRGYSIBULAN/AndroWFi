# AndroWFi Lite Network Design

## Design goal
Keep the controller local and independent of the internet provider:
- One Android phone running AndroWFi as the controller
- One Wi-Fi access point (for example, TP-Link EAP110 or another compatible AP)
- An existing internet router / gateway
- Any upstream connection may be used: GOMO, Globe, Smart, DITO, TM, PLDT fiber, or another ISP

The SIM and ISP provide upstream internet only. They do not provide voucher authentication by themselves.

## Important network roles
- **Android controller:** stores vouchers, serves the local customer portal, and coordinates a supported gateway adapter.
- **Access point:** broadcasts Wi-Fi to customer devices.
- **Gateway:** routes traffic and must enforce voucher authentication, client blocking, expiration, and bandwidth limits.
- **SIM / ISP:** supplies internet connectivity. AndroWFi should not need a different voucher engine for each provider.

The controller and customer devices must be able to communicate on the same local network for the current local portal test. Client/AP isolation can prevent this.

## Adapter architecture
The app uses a single `NetworkAdapter` contract so vendor-specific implementations can be added without coupling voucher storage to router code.

Registered platform identifiers:
- `LOCAL_GATEWAY` — generic integration slot; no standardized API is assumed.
- `MIKROTIK_ROUTEROS` — planned.
- `OPENWRT` — planned.
- `OMADA_CONTROLLER` — planned; requires a supported controller/API and does not imply that a standalone EAP110 exposes voucher control.

The registry supports registering and retrieving adapters by platform. A platform is considered implemented only when application code registers a real adapter. The profile list must never be interpreted as proof that the router is supported.

## Required adapter behavior
A production adapter must explicitly report capabilities and implement:
- connection test against the actual management API (not only a reachable TCP port)
- client discovery
- voucher/session authentication
- client allow/block
- per-client download and upload limits
- expiry enforcement or a reliable mechanism for AndroWFi to remove access at expiry

A successful TCP connection alone is not API compatibility. Unsupported operations must return a failure and must never be shown as successful.

## Current status
This commit adds ISP-independent platform identifiers, capability completeness checking, and an extensible adapter registry. It does **not** add a working MikroTik, OpenWrt, Omada, PLDT, or SIM-modem adapter. Real internet authorization, automatic captive redirection, client disconnection, and bandwidth enforcement remain unimplemented.

## Verification before enabling network control
For each target gateway and firmware, verify:
1. Is there a documented local management API?
2. Can it identify clients reliably (preferably by MAC and IP)?
3. Can it redirect unauthenticated clients to a captive portal?
4. Can it authorize a voucher session and track its expiry?
5. Can it block/unblock a specific client?
6. Can it enforce per-client download and upload limits?
7. Does it work without a cloud subscription or controller dependency?

If an existing modem/router cannot do these tasks, AndroWFi cannot provide full voucher vending with the Android app and access point alone. Choose a compatible gateway before promising network enforcement.
