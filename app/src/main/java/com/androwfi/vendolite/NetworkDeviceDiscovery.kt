package com.androwfi.vendolite

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext

private data class DiscoveredHost(val ip: String, val ports: List<Int>, val isGateway: Boolean)
private data class ScanResult(val devices: List<DiscoveredHost>, val message: String)

@Composable
fun NetworkDeviceDiscoveryCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Not scanned yet") }
    var devices by remember { mutableStateOf<List<DiscoveredHost>>(emptyList()) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Automatic device discovery", style = MaterialTheme.typography.titleMedium)
            Text(
                "Scans the current Wi-Fi subnet for common router/AP management ports. Discovery only; it does not log in or change router settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        devices = emptyList()
                        progress = 0f
                        scanning = true
                        status = "Preparing Wi-Fi subnet scan..."
                        scanJob = scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    scanLocalNetwork(context) { done, total ->
                                        scope.launch {
                                            progress = if (total == 0) 0f else done.toFloat() / total
                                            status = "Scanning $done / $total IP addresses"
                                        }
                                    }
                                }
                                devices = result.devices
                                status = result.message
                                progress = 1f
                            } catch (_: CancellationException) {
                                status = "Scan cancelled."
                            } catch (error: Exception) {
                                status = "Scan failed: ${error.message ?: "unknown error"}"
                            } finally {
                                scanning = false
                                scanJob = null
                            }
                        }
                    },
                    enabled = !scanning
                ) { Text("Scan devices") }
                if (scanning) {
                    Button(onClick = { scanJob?.cancel() }) { Text("Cancel") }
                }
            }
            if (scanning) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("${(progress * 100).toInt()}% complete", style = MaterialTheme.typography.labelMedium)
            }
            Text(status, style = MaterialTheme.typography.bodyMedium)
            devices.forEach { device ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        (if (device.isGateway) "Router / gateway • " else "Device • ") + device.ip,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "Open ports: " + device.ports.joinToString(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private suspend fun scanLocalNetwork(
    context: Context,
    onProgress: (Int, Int) -> Unit
): ScanResult {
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
        return ScanResult(emptyList(), "Network is larger than /24. Scan is limited to /24 or smaller subnets.")
    }
    val b = local.address
    val localInt = ((b[0].toInt() and 255) shl 24) or ((b[1].toInt() and 255) shl 16) or
        ((b[2].toInt() and 255) shl 8) or (b[3].toInt() and 255)
    val networkInt = localInt and (-1 shl (32 - prefix))
    val hostCount = (1 shl (32 - prefix)) - 2
    val gateway = links.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress
    val candidates = (1..hostCount).mapNotNull { offset ->
        val address = networkInt + offset
        if (address == localInt) null else listOf(
            (address ushr 24) and 255, (address ushr 16) and 255,
            (address ushr 8) and 255, address and 255
        ).joinToString(".")
    }
    val completed = AtomicInteger(0)
    val semaphore = Semaphore(32)
    val ports = listOf(80, 443, 8080, 8088)
    val found = coroutineScope {
        candidates.map { ip ->
            async(Dispatchers.IO) {
                coroutineContext.ensureActive()
                val host = semaphore.withPermit {
                    val open = ports.filter { port -> isPortOpen(ip, port) }
                    if (open.isEmpty()) null else DiscoveredHost(ip, open, ip == gateway)
                }
                val count = completed.incrementAndGet()
                onProgress(count, candidates.size)
                host
            }
        }.awaitAll().filterNotNull()
    }.sortedWith(compareByDescending<DiscoveredHost> { it.isGateway }.thenBy { it.ip })

    val message = if (found.isEmpty()) {
        "Scan complete. No devices with common management ports responded."
    } else {
        "Scan complete • ${found.size} device(s) detected. Open ports do not confirm device model."
    }
    return ScanResult(found, message)
}

private fun isPortOpen(host: String, port: Int): Boolean {
    return try {
        Socket().use { it.connect(InetSocketAddress(host, port), 250) }
        true
    } catch (_: Exception) {
        false
    }
}
