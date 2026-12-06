package com.androwfi.vendolite.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoucherDao {
    @Query("SELECT * FROM vouchers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Voucher>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(vouchers: List<Voucher>)

    @Query("SELECT * FROM vouchers WHERE code = :code LIMIT 1")
    suspend fun findByCode(code: String): Voucher?

    @Query("UPDATE vouchers SET status = 'USED', expiresAt = :sessionEndsAt WHERE id = :id AND status = 'AVAILABLE'")
    suspend fun markUsedIfAvailable(id: Long, sessionEndsAt: Long): Int

    @Query("UPDATE vouchers SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
