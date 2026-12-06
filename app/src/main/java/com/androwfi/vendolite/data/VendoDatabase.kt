package com.androwfi.vendolite.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Voucher::class, VoucherSession::class],
    version = 2,
    exportSchema = false
)
abstract class VendoDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
    abstract fun sessionDao(): SessionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS voucher_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        voucherId INTEGER NOT NULL,
                        voucherCode TEXT NOT NULL,
                        clientAddress TEXT,
                        startedAt INTEGER NOT NULL,
                        endsAt INTEGER NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_sessions_voucherId ON voucher_sessions(voucherId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voucher_sessions_endsAt ON voucher_sessions(endsAt)")
            }
        }
    }
}
