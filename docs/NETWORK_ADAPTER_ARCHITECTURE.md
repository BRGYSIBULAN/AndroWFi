# AndroWFi Lite Network Design

## Design goal
Keep the installation small:
- One Android phone running AndroWFi as the controller
- One Wi-Fi access point (for example, TP-Link EAP110 or another compatible AP)
- The existing internet router / gateway

No Omada Controller, mini PC, cloud server, or separate application server is part of the target Lite setup.

## Important network roles
The access point broadcasts Wi-Fi. The gateway routes internet traffic and must enforce voucher authentication, client blocking, expiration, and bandwidth limits. The Android app can manage those functions only when the gateway exposes a supported control method.

## Software design
The voucher engine and local Room database stay independent from network hardware. A single `NetworkAdapter` interface connects the app to a compatible local gateway. This keeps the Lite app simple while allowing different AP brands to work behind a gateway with the required capabilities.

## Current status
The gateway adapter is not implemented yet. The existing PLDT router and EAP110 have not been verified to expose the required voucher and per-client control functions. The app must show unsupported capabilities honestly and must not claim a voucher or speed limit is active unless the gateway confirms it.

## Required verification before enabling network control
- Can the gateway redirect new clients to a captive portal?
- Can it validate a voucher code?
- Can it track a client's session and expiration?
- Can it block/unblock a client?
- Can it enforce per-client download and upload limits?

If the existing gateway cannot do these tasks, the app cannot safely provide full voucher vending with software alone. We should first check whether its existing firmware has the needed capability before adding hardware.
