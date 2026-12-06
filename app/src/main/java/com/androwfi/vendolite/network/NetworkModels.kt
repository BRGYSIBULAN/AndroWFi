package com.androwfi.vendolite.network

/**
 * Gateway integrations are independent of the SIM or ISP.
 * A platform is only usable after a real adapter has been implemented and verified.
 */
enum class NetworkPlatform {
    LOCAL_GATEWAY,
    MIKROTIK_ROUTEROS,
    OPENWRT,
    OMADA_CONTROLLER
}

data class NetworkConnectionConfig(
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = "",
    val useHttps: Boolean = false
)

data class NetworkClient(
    val macAddress: String,
    val ipAddress: String?,
    val hostname: String?,
    val isOnline: Boolean
)

data class VoucherAccessPolicy(
    val voucherCode: String,
    val durationSeconds: Long,
    val downloadKbps: Int,
    val uploadKbps: Int
)

data class NetworkCapabilities(
    val canAuthenticateVoucher: Boolean = false,
    val canListClients: Boolean = false,
    val canSetClientAccess: Boolean = false,
    val canApplyBandwidthLimit: Boolean = false
) {
    /** True only when every capability required for a full voucher vending flow is present. */
    val supportsFullVoucherControl: Boolean
        get() = canAuthenticateVoucher && canListClients &&
            canSetClientAccess && canApplyBandwidthLimit
}

sealed interface AdapterResult<out T> {
    data class Success<T>(val value: T) : AdapterResult<T>
    data class Failure(val message: String) : AdapterResult<Nothing>
}
