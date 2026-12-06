package com.androwfi.vendolite.network

/**
 * Describes where the internet connection comes from.
 *
 * This is deliberately separate from NetworkPlatform: changing a SIM or ISP
 * must not require changing the gateway adapter.
 */
enum class InternetUplinkType {
    SIM_BASED,
    FIBER,
    DSL,
    ETHERNET,
    OTHER,
    UNKNOWN
}

data class InternetUplink(
    val type: InternetUplinkType = InternetUplinkType.UNKNOWN,
    val providerName: String? = null,
    val modemModel: String? = null
)

/**
 * Describes what has actually been verified about a gateway connection.
 * A reachable TCP port is not proof of a compatible management API.
 */
enum class GatewayConnectionState {
    NOT_CONFIGURED,
    NOT_TESTED,
    TCP_REACHABLE,
    API_AUTHENTICATED,
    API_UNSUPPORTED,
    AUTHENTICATION_FAILED,
    UNREACHABLE
}

enum class GatewayCapability {
    CLIENT_DISCOVERY,
    VOUCHER_AUTHENTICATION,
    CLIENT_BLOCKING,
    SESSION_EXPIRATION,
    PER_CLIENT_BANDWIDTH
}

data class GatewayVerification(
    val state: GatewayConnectionState = GatewayConnectionState.NOT_TESTED,
    val verifiedCapabilities: Set<GatewayCapability> = emptySet(),
    val message: String = "Gateway has not been verified."
) {
    val supportsVoucherAccessControl: Boolean
        get() = GatewayCapability.VOUCHER_AUTHENTICATION in verifiedCapabilities &&
            GatewayCapability.CLIENT_BLOCKING in verifiedCapabilities &&
            GatewayCapability.SESSION_EXPIRATION in verifiedCapabilities

    val supportsFullVendoControl: Boolean
        get() = supportsVoucherAccessControl &&
            GatewayCapability.CLIENT_DISCOVERY in verifiedCapabilities &&
            GatewayCapability.PER_CLIENT_BANDWIDTH in verifiedCapabilities
}
