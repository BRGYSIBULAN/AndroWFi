package com.androwfi.vendolite.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vouchers",
    indices = [Index(value = ["code"], unique = true)]
)
data class Voucher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val price: Double,
    val durationMinutes: Int,
    val downloadMbps: Int,
    val uploadMbps: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long,
    val status: String = STATUS_AVAILABLE
) {
    companion object {
        const val STATUS_AVAILABLE = "AVAILABLE"
        const val STATUS_USED = "USED"
        const val STATUS_BLOCKED = "BLOCKED"
    }
}
