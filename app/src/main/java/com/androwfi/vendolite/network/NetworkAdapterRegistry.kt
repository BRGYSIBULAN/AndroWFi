package com.androwfi.vendolite.network

data class GatewayProfile(
    val id: NetworkPlatform,
    val displayName: String,
    val integrationImplemented: Boolean,
    val note: String
)

/**
 * Registry for SIM/ISP-independent gateway integrations.
 *
 * Adapters must be registered by application code only after their implementation
 * is complete. An unregistered platform is informational, not a working integration.
 */
object NetworkAdapterRegistry {
    private val adapters = mutableMapOf<NetworkPlatform, NetworkAdapter>()

    private val profiles = listOf(
        GatewayProfile(
            NetworkPlatform.LOCAL_GATEWAY,
            "Generic Local Gateway",
            false,
            "No generic gateway API is standardized; a vendor-specific adapter is required."
        ),
        GatewayProfile(
            NetworkPlatform.MIKROTIK_ROUTEROS,
            "MikroTik RouterOS",
            false,
            "Planned adapter. RouterOS API support and voucher enforcement are not implemented."
        ),
        GatewayProfile(
            NetworkPlatform.OPENWRT,
            "OpenWrt",
            false,
            "Planned adapter. Requires a compatible captive portal and traffic-control setup."
        ),
        GatewayProfile(
            NetworkPlatform.OMADA_CONTROLLER,
            "TP-Link Omada",
            false,
            "Planned adapter. Requires a supported Omada controller/API; EAP standalone mode is not assumed."
        )
    )

    @Synchronized
    fun register(platform: NetworkPlatform, adapter: NetworkAdapter) {
        adapters[platform] = adapter
    }

    @Synchronized
    fun unregister(platform: NetworkPlatform) {
        adapters.remove(platform)
    }

    @Synchronized
    fun getAdapter(platform: NetworkPlatform): NetworkAdapter? = adapters[platform]

    /** Backward-compatible accessor for the original generic gateway slot. */
    fun getAdapter(): NetworkAdapter? = getAdapter(NetworkPlatform.LOCAL_GATEWAY)

    @Synchronized
    fun getProfiles(): List<GatewayProfile> = profiles.map { profile ->
        profile.copy(integrationImplemented = adapters.containsKey(profile.id))
    }

    @Synchronized
    fun isImplemented(platform: NetworkPlatform): Boolean =
        adapters.containsKey(platform)

    fun isImplemented(): Boolean = isImplemented(NetworkPlatform.LOCAL_GATEWAY)
}
