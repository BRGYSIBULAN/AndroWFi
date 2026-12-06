package com.androwfi.vendolite.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Voucher::class],
    version = 1,
    exportSchema = false
)
abstract class VendoDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
}
