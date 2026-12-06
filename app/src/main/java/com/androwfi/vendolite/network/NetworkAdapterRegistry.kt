package com.androwfi.vendolite.network

data class AdapterAvailability(
    val platform: NetworkPlatform,
    val displayName: String,
    val integrationImplemented: Boolean,
    val note: String
)

/**
 * Central catalog for network integrations. This catalog is intentionally separate
 * from the adapter implementations so new vendors can be added without changing
 * voucher storage or the Compose UI.
 *
 * No vendor integration is marked as implemented until its API and device behavior
 * have been coded and tested against real hardware.
 */
object NetworkAdapterRegistry {
    val availableTargets = listOf(
        AdapterAvailability(
            NetworkPlatform.TP_LINK_OMADA,
            "TP-Link Omada",
            false,
            "Requires compatible Omada Controller / gateway API and model/firmware verification."
        ),
        AdapterAvailability(
            NetworkPlatform.MIKROTIK_ROUTEROS,
            "MikroTik RouterOS",
            false,
            "Requires RouterOS API integration and tested hotspot / queue configuration."
        ),
        AdapterAvailability(
            NetworkPlatform.UBIQUITI_UNIFI,
            "Ubiquiti UniFi",
            false,
            "Requires UniFi Network application API integration and supported gateway features."
        ),
        AdapterAvailability(
            NetworkPlatform.GENERIC_GATEWAY,
            "Generic Gateway",
            false,
            "Requires a documented API, RADIUS, or compatible captive portal on the gateway."
        )
    )

    private val adapters: Map<NetworkPlatform, NetworkAdapter> = emptyMap()

    fun getAdapter(platform: NetworkPlatform): NetworkAdapter? = adapters[platform]

    fun isImplemented(platform: NetworkPlatform): Boolean =
        adapters.containsKey(platform)
}
