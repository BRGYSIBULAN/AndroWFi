package com.androwfi.vendolite.network

/**
 * Single gateway integration boundary for AndroWFi Lite.
 * The access point only provides Wi-Fi; the gateway must enforce client access.
 * Unsupported operations must return Failure and must never be reported as successful.
 */
interface NetworkAdapter {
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
