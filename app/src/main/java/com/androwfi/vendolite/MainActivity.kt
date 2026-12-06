package com.androwfi.vendolite

import android.os.Bundle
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "vouchers", indices = [Index(value = ["code"], unique = true)])
data class VoucherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val pricePesos: Int,
    val durationMinutes: Int,
    val downloadMbps: Int,
    val uploadMbps: Int,
    val status: String = "AVAILABLE",
    val createdAt: Long = System.currentTimeMillis(),
    val activatedAt: Long? = null,
    val expiresAt: Long? = null,
    val note: String = ""
)

@Dao
interface VoucherDao {
    @Insert
    suspend fun insertAll(vouchers: List<VoucherEntity>)

    @Query("SELECT * FROM vouchers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VoucherEntity>>

    @Query("SELECT COUNT(*) FROM vouchers WHERE status = 'AVAILABLE'")
    fun observeAvailableCount(): Flow<Int>
}

@Database(entities = [VoucherEntity::class], version = 1, exportSchema = false)
abstract class VendoDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = Room.databaseBuilder(
            applicationContext,
            VendoDatabase::class.java,
            "androwfi-vendo.db"
        ).build()
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    VendoApp(database.voucherDao())
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VendoApp(dao: VoucherDao) {
    var showVouchers by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("AndroWFi")
                    Text("Vendo Lite", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            })
        }
    ) { padding ->
        if (showVouchers) {
            VoucherScreen(dao, Modifier.padding(padding)) { showVouchers = false }
        } else {
            Dashboard(dao, Modifier.padding(padding)) { showVouchers = true }
        }
    }
}

@Composable
private fun Dashboard(dao: VoucherDao, modifier: Modifier = Modifier, onOpenVouchers: () -> Unit) {
    val available by dao.observeAvailableCount().collectAsState(initial = 0)
    val vouchers by dao.observeAll().collectAsState(initial = emptyList())
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )) {
                Column(Modifier.padding(18.dp)) {
                    Text("System overview", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text("Local voucher manager is ready.")
                    Text("Network login and speed enforcement are not connected yet.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Available vouchers", available.toString(), Modifier.weight(1f))
                MetricCard("Total vouchers", vouchers.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = onOpenVouchers, modifier = Modifier.fillMaxWidth()) {
                Text("Open voucher management")
            }
        }
        item {
            Text("Next integration", style = MaterialTheme.typography.titleMedium)
            Text("Connect voucher authentication and speed limits through a compatible gateway or captive-portal system.",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun VoucherScreen(dao: VoucherDao, modifier: Modifier = Modifier, onBack: () -> Unit) {
    val vouchers by dao.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var price by remember { mutableStateOf("10") }
    var duration by remember { mutableStateOf("60") }
    var download by remember { mutableStateOf("5") }
    var upload by remember { mutableStateOf("2") }
    var quantity by remember { mutableStateOf("1") }
    var message by remember { mutableStateOf("") }

    LazyColumn(modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Voucher management", style = MaterialTheme.typography.headlineSmall)
            androidx.compose.material3.TextButton(onClick = onBack) { Text("← Back to dashboard") }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generate vouchers", style = MaterialTheme.typography.titleMedium)
                    NumberField("Price (₱)", price) { price = it }
                    NumberField("Duration (minutes)", duration) { duration = it }
                    NumberField("Download limit (Mbps)", download) { download = it }
                    NumberField("Upload limit (Mbps)", upload) { upload = it }
                    NumberField("Quantity (1–100)", quantity) { quantity = it }
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        val p = price.toIntOrNull()
                        val d = duration.toIntOrNull()
                        val down = download.toIntOrNull()
                        val up = upload.toIntOrNull()
                        val count = quantity.toIntOrNull()
                        if (p == null || d == null || down == null || up == null || count == null ||
                            p < 0 || d < 1 || down < 1 || up < 1 || count !in 1..100) {
                            message = "Check the fields. Quantity must be 1 to 100."
                        } else {
                            scope.launch {
                                val batch = (1..count).map {
                                    VoucherEntity(code = createVoucherCode(), pricePesos = p,
                                        durationMinutes = d, downloadMbps = down, uploadMbps = up)
                                }
                                dao.insertAll(batch)
                                message = "$count voucher(s) saved on this phone."
                            }
                        }
                    }) { Text("Generate and save") }
                    if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
                    Text("Codes are stored locally. They do not grant WiFi access until network authentication is integrated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Saved vouchers (${vouchers.size})", style = MaterialTheme.typography.titleMedium) }
        if (vouchers.isEmpty()) {
            item { Text("No vouchers yet. Create your first batch above.") }
        } else {
            items(vouchers, key = { it.id }) { voucher -> VoucherCard(voucher) }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(6)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth())
}

@Composable
private fun VoucherCard(voucher: VoucherEntity) {
    val date = remember(voucher.createdAt) {
        SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(voucher.createdAt))
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(voucher.code, style = MaterialTheme.typography.titleMedium)
            Text("₱${voucher.pricePesos} • ${voucher.durationMinutes} min • ↓ ${voucher.downloadMbps} Mbps / ↑ ${voucher.uploadMbps} Mbps")
            Text("Status: ${voucher.status}", style = MaterialTheme.typography.labelMedium)
            Text("Created: $date", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun createVoucherCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    return (1..8).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
}
