package com.androwfi.vendolite.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "voucher_sessions",
    indices = [Index(value = ["voucherId"]), Index(value = ["endsAt"])]
)
data class VoucherSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voucherId: Long,
    val voucherCode: String,
    val clientAddress: String?,
    val startedAt: Long,
    val endsAt: Long,
    val status: String = STATUS_ACTIVE
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_EXPIRED = "EXPIRED"
    }
}
