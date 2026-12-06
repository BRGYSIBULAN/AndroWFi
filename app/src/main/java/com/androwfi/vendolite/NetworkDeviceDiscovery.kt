package com.androwfi.vendolite

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkAddress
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

private data class DiscoveredHost(val ip: String, val ports: List<Int>, val isGateway: Boolean)

@Composable
fun NetworkDeviceDiscoveryCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Not scanned yet") }
    var devices by remember { mutableStateOf<List<DiscoveredHost>>(emptyList()) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Automatic device discovery", style = MaterialTheme.typography.titleMedium)
            Text(
                "Finds devices on the phone's current Wi-Fi subnet by checking common local management ports. This is discovery only; it does not log in, change settings, or enable captive portal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        scanning = true
                        status = "Scanning local network..."
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { scanLocalNetwork(context) }
                            devices = result.devices
                            status = result.message
                            scanning = false
                        }
                    },
                    enabled = !scanning
                ) { Text(if (scanning) "Scanning..." else "Scan devices") }
                if (scanning) CircularProgressIndicator()
            }
            Text(status, style = MaterialTheme.typography.bodyMedium)
            devices.forEach { device ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        (if (device.isGateway) "Router / gateway • " else "Device • ") + device.ip,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "Open management ports: " + device.ports.joinToString { port ->
                            when (port) {
                                80 -> "HTTP 80"
                                443 -> "HTTPS 443"
                                8043 -> "Controller HTTPS 8043"
                                else -> port.toString()
                            }
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private data class ScanResult(val devices: List<DiscoveredHost>, val message: String)

private fun scanLocalNetwork(context: Context): ScanResult {
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivity.activeNetwork
        ?: return ScanResult(emptyList(), "No active network. Connect to the Archer AX23 Wi-Fi first.")
    val capabilities = connectivity.getNetworkCapabilities(network)
    if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) {
        return ScanResult(emptyList(), "Phone is not connected through Wi-Fi. Connect to the Archer AX23 and scan again.")
    }
    val links = connectivity.getLinkProperties(network)
        ?: return ScanResult(emptyList(), "Could not read Wi-Fi network details.")

    val ipv4Link: LinkAddress = links.linkAddresses.firstOrNull {
        it.address is Inet4Address && it.prefixLength in 1..30
    } ?: return ScanResult(emptyList(), "Could not determine the Wi-Fi IPv4 subnet.")

    val local = ipv4Link.address as Inet4Address
    val prefix = ipv4Link.prefixLength
    if (prefix < 24) {
        return ScanResult(emptyList(), "Network is larger than /24. For safety, automatic scan is limited to /24 or smaller subnets.")
    }
    val ipBytes = local.address
    val localInt = ((ipBytes[0].toInt() and 255) shl 24) or
        ((ipBytes[1].toInt() and 255) shl 16) or
        ((ipBytes[2].toInt() and 255) shl 8) or
        (ipBytes[3].toInt() and 255)
    val mask = -1 shl (32 - prefix)
    val networkInt = localInt and mask
    val hostCount = (1 shl (32 - prefix)) - 2
    val gateway = links.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress
    val semaphore = Semaphore(24)
    val ports = listOf(80, 443, 8043)

    val candidates = (1..hostCount).mapNotNull { offset ->
        val addressInt = networkInt + offset
        if (addressInt == localInt) return@mapNotNull null
        val ip = listOf(
            (addressInt ushr 24) and 255,
            (addressInt ushr 16) and 255,
            (addressInt ushr 8) and 255,
            addressInt and 255
        ).joinToString(".")
        ip
    }

    val found = kotlinx.coroutines.runBlocking {
        candidates.map { ip ->
            async {
                semaphore.withPermit {
                    val open = ports.filter { port -> isPortOpen(ip, port) }
                    if (open.isEmpty()) null else DiscoveredHost(ip, open, ip == gateway)
                }
            }
        }.awaitAll().filterNotNull()
    }.sortedWith(compareByDescending<DiscoveredHost> { it.isGateway }.thenBy { it.ip })

    val message = when {
        found.isEmpty() -> "Scan complete. No devices with common management ports were detected. Some devices may block these ports."
        else -> "Scan complete • ${found.size} device(s) with management ports detected. Ports alone cannot confirm the exact model."
    }
    return ScanResult(found, message)
}

private fun isPortOpen(host: String, port: Int): Boolean {
    return try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 350)
        }
        true
    } catch (_: Exception) {
        false
    }
}
