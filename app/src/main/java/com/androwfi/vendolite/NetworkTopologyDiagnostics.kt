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

    val activeWifi = snapshots.firstOrNull { it.name == "Wi-Fi" && it.isActive }
    val activeGateway = activeWifi?.gateways?.takeIf { it != "Not available" }
    val activeIp = activeWifi?.addresses?.takeIf { it != "Not assigned" }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Wi-Fi controller connection", style = MaterialTheme.typography.titleMedium)
            Text(
                "AndroWFi can manage devices on the same local network over Wi-Fi. USB-to-LAN is not required for controller access. In this setup, the Archer AX23 remains the internet gateway; this screen does not turn the phone into a router.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = { snapshots = readNetworkSnapshots(context) }) {
                Text("Refresh network status")
            }

            if (activeWifi != null) {
                Text(
                    "Controller network: CONNECTED",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Phone IP: ${activeIp ?: "Not assigned"}", style = MaterialTheme.typography.bodyMedium)
                Text("Router / gateway: ${activeGateway ?: "Not detected"}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Use the router's DHCP client list to find the EAP110 IP address. The phone and EAP must be on the same LAN for local management.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "Connect this phone to the Archer AX23 Wi-Fi to manage devices on its local network.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (snapshots.isNotEmpty()) {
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
            } else {
                Text("No network interfaces detected.", style = MaterialTheme.typography.bodyMedium)
            }

            Text(
                when {
                    activeWifi != null && activeGateway != null ->
                        "Ready for local discovery. Your router address is ${activeGateway}; find the EAP110 in the Archer DHCP client list."
                    activeWifi != null ->
                        "Wi-Fi is connected, but its gateway could not be read. Refresh or reconnect to the Archer AX23."
                    else ->
                        "No active Wi-Fi connection detected. Connect to the Archer AX23 and refresh."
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
        @Suppress("DEPRECATION")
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
