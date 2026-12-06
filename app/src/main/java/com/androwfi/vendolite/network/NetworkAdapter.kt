package com.androwfi.vendolite.network

/**
 * Vendor-neutral contract. Each router/AP vendor integration implements this interface.
 * Implementations must report unsupported operations instead of pretending they succeeded.
 */
interface NetworkAdapter {
    val platform: NetworkPlatform
    val displayName: String

    suspend fun testConnection(
        config: NetworkConnectionConfig
    ): AdapterResult<String>

    suspend fun getCapabilities(
        config: NetworkConnectionConfig
    ): AdapterResult<NetworkCapabilities>

    suspend fun listClients(
        config: NetworkConnectionConfig
    ): AdapterResult<List<NetworkClient>>

    suspend fun redeemVoucher(
        config: NetworkConnectionConfig,
        policy: VoucherAccessPolicy
    ): AdapterResult<String>

    suspend fun setClientBlocked(
        config: NetworkConnectionConfig,
        macAddress: String,
        blocked: Boolean
    ): AdapterResult<Unit>

    suspend fun applyBandwidthLimit(
        config: NetworkConnectionConfig,
        macAddress: String,
        downloadKbps: Int,
        uploadKbps: Int
    ): AdapterResult<Unit>
}
