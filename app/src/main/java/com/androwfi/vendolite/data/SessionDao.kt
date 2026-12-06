package com.androwfi.vendolite.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: VoucherSession): Long

    @Query("SELECT * FROM voucher_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<VoucherSession>>

    @Query("SELECT COUNT(*) FROM voucher_sessions WHERE status = 'ACTIVE' AND endsAt > :now")
    fun observeActiveCount(now: Long): Flow<Int>

    @Query("UPDATE voucher_sessions SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND endsAt <= :now")
    suspend fun expireFinished(now: Long)

    @Query("SELECT * FROM voucher_sessions WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): VoucherSession?
}
