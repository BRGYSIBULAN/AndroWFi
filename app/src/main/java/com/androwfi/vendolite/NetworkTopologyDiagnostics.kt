package com.androwfi.vendolite

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.LinkProperties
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
    val isActive: Boolean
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
            Text("Network topology check", style = MaterialTheme.typography.titleMedium)
            Text(
                "Checks which network interfaces Android can currently see. This is diagnostic only; it does not enable routing or block customer internet.",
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
                        }
                    }
                }
            }

            val hasWifi = snapshots.any { it.name == "Wi-Fi" }
            val hasEthernet = snapshots.any { it.name == "Ethernet" }
            Text(
                when {
                    hasWifi && hasEthernet ->
                        "Both Wi-Fi and Ethernet are visible. Next step: verify which is PLDT upstream and which leads to the EAP."
                    hasWifi ->
                        "Wi-Fi detected. Ethernet/OTG downstream is not currently visible."
                    hasEthernet ->
                        "Ethernet detected. Wi-Fi upstream is not currently visible."
                    else ->
                        "Connect the phone to the PLDT network, then refresh. Connect the EAP-side Ethernet adapter when available."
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
    val networks = manager.allNetworks.toList().distinct()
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
            isActive = network == active
        )
    }.sortedWith(compareBy<NetworkSnapshot> { !it.isActive }.thenBy { it.name })
}
