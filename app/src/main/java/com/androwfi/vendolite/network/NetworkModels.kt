package com.androwfi.vendolite.network

/** One logical gateway integration; the Wi-Fi access point can be a separate device. */
enum class NetworkPlatform {
    LOCAL_GATEWAY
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
)

sealed interface AdapterResult<out T> {
    data class Success<T>(val value: T) : AdapterResult<T>
    data class Failure(val message: String) : AdapterResult<Nothing>
}
