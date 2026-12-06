package com.androwfi.vendolite.network

data class GatewayProfile(
    val id: NetworkPlatform,
    val displayName: String,
    val integrationImplemented: Boolean,
    val note: String
)

/**
 * Lite edition deliberately has one gateway integration point.
 * Different access points can be used behind a gateway that supports the required
 * captive portal / client control features.
 */
object NetworkAdapterRegistry {
    val gatewayProfile = GatewayProfile(
        id = NetworkPlatform.LOCAL_GATEWAY,
        displayName = "Compatible Local Gateway",
        integrationImplemented = false,
        note = "Requires a gateway that can authenticate vouchers and enforce client access and speed limits."
    )

    private val adapter: NetworkAdapter? = null

    fun getAdapter(): NetworkAdapter? = adapter

    fun isImplemented(): Boolean = adapter != null
}
