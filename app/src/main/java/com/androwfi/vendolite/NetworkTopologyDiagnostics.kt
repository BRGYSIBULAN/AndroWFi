package com.androwfi.vendolite

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class NetworkSnapshot(
    val name: String,
    val interfaceName: String,
    val addresses: String,
    val gateways: String,
    val isActive: Boolean,
    val hasDefaultRoute: Boolean,
    val details: String
)

@Composable
fun NetworkTopologyDiagnostics() {
    val context = LocalContext.current
    var snapshots by remember { mutableStateOf(readNetworkSnapshots(context)) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Phone-only network test", style = MaterialTheme.typography.titleMedium)
            Text(
                "Connect to PLDT 5 GHz Wi-Fi, then connect the USB-C Ethernet adapter and refresh. This checks visibility only; it does not enable routing or internet sharing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = { snapshots = readNetworkSnapshots(context) }) {
                Text("Refresh network status")
            }

            if (snapshots.isEmpty()) {
                Text("No network interfaces detected.", style = MaterialTheme.typography.bodyMedium)
            } else {
                snapshots.forEachIndexed { index, item ->
                    if (index > 0) Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.name + if (item.isActive) " • ACTIVE" else "",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text("Interface: ${item.interfaceName}", style = MaterialTheme.typography.bodySmall)
                            Text("IP: ${item.addresses}", style = MaterialTheme.typography.bodySmall)
                            Text("Gateway: ${item.gateways}", style = MaterialTheme.typography.bodySmall)
                            Text(item.details, style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (item.hasDefaultRoute) "Default route: YES" else "Default route: no",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            val hasWifi = snapshots.any { it.name == "Wi-Fi" }
            val has5Ghz = snapshots.any { it.name == "Wi-Fi" && it.details.contains("5 GHz") }
            val hasEthernet = snapshots.any { it.name == "Ethernet" }
            Text(
                when {
                    hasWifi && has5Ghz && hasEthernet ->
                        "Wi-Fi 5 GHz and Ethernet are both visible. Next: test whether Android can share/route PLDT internet through Ethernet."
                    hasWifi && hasEthernet ->
                        "Wi-Fi and Ethernet are visible, but 5 GHz is not confirmed. Check the Wi-Fi band and refresh."
                    hasWifi && has5Ghz ->
                        "PLDT 5 GHz Wi-Fi detected. Connect the USB-C Ethernet adapter and refresh."
                    hasWifi ->
                        "Wi-Fi detected. 5 GHz band is not confirmed and Ethernet is not visible."
                    hasEthernet ->
                        "Ethernet detected. Connect to PLDT Wi-Fi and refresh."
                    else ->
                        "Connect to PLDT Wi-Fi, then attach the USB-C Ethernet adapter and refresh."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun readNetworkSnapshots(context: Context): List<NetworkSnapshot> {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val active = manager.activeNetwork
    val networks: List<Network> = manager.allNetworks.toList().distinct()
    val wifiFrequency = try {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifi.connectionInfo.frequency
    } catch (_: Exception) {
        0
    }
    val wifiBand = when (wifiFrequency) {
        in 2400..2500 -> "2.4 GHz"
        in 4900..5900 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        else -> "Band unavailable"
    }

    return networks.mapNotNull { network ->
        val capabilities = manager.getNetworkCapabilities(network) ?: return@mapNotNull null
        val links = manager.getLinkProperties(network) ?: return@mapNotNull null
        val name = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Other network"
        }
        val defaultRoute = links.routes.any { it.isDefaultRoute }
        NetworkSnapshot(
            name = name,
            interfaceName = links.interfaceName ?: "Unknown",
            addresses = links.linkAddresses
                .mapNotNull { it.address.hostAddress }
                .distinct()
                .joinToString().ifBlank { "Not assigned" },
            gateways = links.routes
                .filter { it.isDefaultRoute }
                .mapNotNull { it.gateway?.hostAddress }
                .distinct()
                .joinToString().ifBlank { "Not available" },
            isActive = network == active,
            hasDefaultRoute = defaultRoute,
            details = if (name == "Wi-Fi") "Wi-Fi band: $wifiBand (frequency: ${if (wifiFrequency > 0) "${wifiFrequency} MHz" else "unavailable"})" else "Transport detected"
        )
    }.sortedWith(compareBy<NetworkSnapshot> { !it.isActive }.thenBy { it.name })
}
