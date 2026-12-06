package com.androwfi.vendolite

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.content.SharedPreferences
import com.androwfi.vendolite.data.VoucherRepository
import com.androwfi.vendolite.data.SessionDao
import com.androwfi.vendolite.portal.findLocalIpv4Address
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.androwfi.vendolite.data.VendoDatabase
import com.androwfi.vendolite.data.Voucher
import com.androwfi.vendolite.data.VoucherDao
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        startForegroundService(Intent(this, PortalForegroundService::class.java))
        val database = Room.databaseBuilder(
            applicationContext,
            VendoDatabase::class.java,
            "androwfi-vendo.db"
        )
            .addMigrations(VendoDatabase.MIGRATION_1_2)
            .build()

        val portalUrl = findLocalIpv4Address()?.let { "http://$it:8088" }
            ?: "Portal address unavailable • connect to Wi-Fi"

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VoucherHome(
                        database.voucherDao(),
                        database.sessionDao(),
                        getSharedPreferences("gateway_settings", MODE_PRIVATE),
                        portalUrl
                    )
                }
            }
        }
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherHome(
    dao: VoucherDao,
    sessionDao: SessionDao,
    preferences: SharedPreferences,
    portalUrl: String
) {
    val vouchers by dao.observeAll().collectAsState(initial = emptyList())
    val sessions by sessionDao.observeAll().collectAsState(initial = emptyList())
    LaunchedEffect(Unit) { sessionDao.expireFinished(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var gatewayHost by remember { mutableStateOf(preferences.getString("host", "") ?: "") }
    var gatewayPort by remember { mutableStateOf(preferences.getInt("port", 80).toString()) }
    var gatewayTestMessage by remember { mutableStateOf("Not tested") }
    var isTestingGateway by remember { mutableStateOf(false) }

    val availableCount = vouchers.count {
        it.status == Voucher.STATUS_AVAILABLE && it.expiresAt > System.currentTimeMillis()
    }
    val usedCount = vouchers.count { it.status == Voucher.STATUS_USED }
    val expiredCount = vouchers.count {
        it.status != Voucher.STATUS_USED && it.expiresAt <= System.currentTimeMillis()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AndroWFi")
                        Text(
                            "Vendo Lite • Voucher Manager",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Voucher control", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Voucher codes are stored locally. Portal redemption records sessions; internet access enforcement is not connected yet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("＋  Create vouchers")
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Customer voucher portal", style = MaterialTheme.typography.titleMedium)
                        Text(portalUrl, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Open this address from a device connected to the same Wi-Fi. Automatic captive redirection is not enabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                NetworkTopologyDiagnostics()
            }

            item {
                NetworkDeviceDiscoveryCard()
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Gateway connection", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (gatewayHost.isBlank()) "No gateway address configured" else "$gatewayHost:$gatewayPort",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(gatewayTestMessage, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { showGatewayDialog = true }) {
                            Text("Gateway settings")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard("Available", availableCount.toString(), Modifier.weight(1f))
                    SummaryCard("Used", usedCount.toString(), Modifier.weight(1f))
                    SummaryCard("Expired", expiredCount.toString(), Modifier.weight(1f))
                }
            }

            item {
                Text(
                    "Sessions (${sessions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(sessions.take(10), key = { "session-${it.id}" }) { session ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(session.voucherCode, fontWeight = FontWeight.Bold)
                        Text(
                            "Client: ${session.clientAddress ?: "Unknown"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        val sessionStatus = if (session.endsAt <= System.currentTimeMillis()) "EXPIRED" else "ACTIVE"
                        Text(
                            "$sessionStatus • Ends ${java.text.SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(java.util.Date(session.endsAt))}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Text(
                    "Voucher list (${vouchers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (vouchers.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("No vouchers yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap Create vouchers to generate your first access codes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(vouchers, key = { it.id }) { voucher ->
                    VoucherCard(
                        voucher = voucher,
                        onMarkUsed = {
                            scope.launch {
                                dao.updateStatus(voucher.id, Voucher.STATUS_USED)
                            }
                        },
                        onToggleBlock = {
                            val next = if (voucher.status == Voucher.STATUS_BLOCKED) {
                                Voucher.STATUS_AVAILABLE
                            } else {
                                Voucher.STATUS_BLOCKED
                            }
                            scope.launch { dao.updateStatus(voucher.id, next) }
                        },
                        onDelete = {
                            scope.launch { dao.deleteById(voucher.id) }
                        }
                    )
                }
            }

            item {
                Text(
                    "Note: Portal redemption validates codes and records sessions locally. It does not yet grant or disconnect internet access on the EAP110.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showGatewayDialog) {
        GatewaySettingsDialog(
            initialHost = gatewayHost,
            initialPort = gatewayPort,
            isTesting = isTestingGateway,
            onDismiss = { showGatewayDialog = false },
            onSave = { host, port ->
                gatewayHost = host
                gatewayPort = port.toString()
                preferences.edit().putString("host", host).putInt("port", port).apply()
                gatewayTestMessage = "Settings saved • connection not verified"
                showGatewayDialog = false
            },
            onTest = { host, port ->
                scope.launch {
                    isTestingGateway = true
                    gatewayTestMessage = "Testing gateway address..."
                    val result = withContext(Dispatchers.IO) {
                        try {
                            Socket().use { socket ->
                                socket.connect(InetSocketAddress(host, port), 2500)
                            }
                            "Network endpoint reachable • API compatibility not verified"
                        } catch (error: Exception) {
                            "Connection failed: ${error.message ?: "endpoint unavailable"}"
                        }
                    }
                    gatewayTestMessage = result
                    isTestingGateway = false
                }
            }
        )
    }

    if (showCreateDialog) {
        CreateVoucherDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { quantity, price, hours, download, upload ->
                val now = System.currentTimeMillis()
                val random = SecureRandom()
                val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                val newVouchers = List(quantity) {
                    val code = buildString {
                        repeat(8) { append(chars[random.nextInt(chars.length)]) }
                    }
                    Voucher(
                        code = code,
                        price = price,
                        durationMinutes = hours * 60,
                        downloadMbps = download,
                        uploadMbps = upload,
                        createdAt = now,
                        expiresAt = Long.MAX_VALUE
                    )
                }
                scope.launch {
                    dao.insertAll(newVouchers)
                    showCreateDialog = false
                }
            }
        )
    }
}


@Composable
private fun GatewaySettingsDialog(
    initialHost: String,
    initialPort: String,
    isTesting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
    onTest: (String, Int) -> Unit
) {
    var host by remember { mutableStateOf(initialHost) }
    var port by remember { mutableStateOf(initialPort) }
    val parsedPort = port.toIntOrNull()
    val valid = host.isNotBlank() && parsedPort != null && parsedPort in 1..65535

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gateway settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the local IP address or hostname of the router/gateway.")
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it.trim() },
                    label = { Text("Gateway IP / Host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter(Char::isDigit) },
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Test checks only whether this TCP port can be reached. It does not confirm voucher, captive portal, or speed-control support.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(host, parsedPort!!) }, enabled = valid) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onTest(host, parsedPort!!) },
                    enabled = valid && !isTesting
                ) { Text(if (isTesting) "Testing..." else "Test") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VoucherCard(
    voucher: Voucher,
    onMarkUsed: () -> Unit,
    onToggleBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val currentStatus = when {
        voucher.status == Voucher.STATUS_USED -> "USED"
        voucher.expiresAt <= System.currentTimeMillis() -> "EXPIRED"
        voucher.status == Voucher.STATUS_BLOCKED -> "BLOCKED"
        else -> "AVAILABLE"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(voucher.code, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(currentStatus, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                "${String.format(Locale.getDefault(), "₱%.2f", voucher.price)}  •  ${formatDuration(voucher.durationMinutes)}  •  ${voucher.downloadMbps}/${voucher.uploadMbps} Mbps",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (voucher.status == Voucher.STATUS_AVAILABLE && currentStatus == "AVAILABLE") {
                    TextButton(onClick = onMarkUsed) { Text("Mark used") }
                }
                if (voucher.status != Voucher.STATUS_USED && currentStatus != "EXPIRED") {
                    TextButton(onClick = onToggleBlock) {
                        Text(if (voucher.status == Voucher.STATUS_BLOCKED) "Unblock" else "Block")
                    }
                }
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun CreateVoucherDialog(
    onDismiss: () -> Unit,
    onCreate: (Int, Double, Int, Int, Int) -> Unit
) {
    var quantity by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("5") }
    var hours by remember { mutableStateOf("1") }
    var download by remember { mutableStateOf("5") }
    var upload by remember { mutableStateOf("2") }

    val countValue = quantity.toIntOrNull()
    val priceValue = price.toDoubleOrNull()
    val hoursValue = hours.toIntOrNull()
    val downloadValue = download.toIntOrNull()
    val uploadValue = upload.toIntOrNull()
    val valid = countValue != null && countValue in 1..100 &&
        priceValue != null && priceValue >= 0.0 &&
        hoursValue != null && hoursValue in 1..720 &&
        downloadValue != null && downloadValue in 1..1000 &&
        uploadValue != null && uploadValue in 1..1000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create vouchers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Generate from 1 to 100 codes in one batch.")
                NumberField("Quantity (1–100)", quantity) { quantity = it }
                NumberField("Price (₱)", price) { price = it }
                NumberField("Validity (hours)", hours) { hours = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Download Mbps", download, Modifier.weight(1f)) { download = it }
                    NumberField("Upload Mbps", upload, Modifier.weight(1f)) { upload = it }
                }
                Text(
                    "Validity starts when a customer first redeems the voucher.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        countValue!!,
                        priceValue!!,
                        hoursValue!!,
                        downloadValue!!,
                        uploadValue!!
                    )
                },
                enabled = valid
            ) { Text("Generate") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() || it == '.' }) },
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

private fun formatDuration(minutes: Int): String {
    val hours = minutes / 60
    return if (hours >= 24 && hours % 24 == 0) {
        "${hours / 24} day(s)"
    } else {
        "${hours} hr"
    }
}
