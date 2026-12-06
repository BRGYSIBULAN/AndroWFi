package com.androwfi.vendolite.data

import androidx.room.withTransaction

sealed interface RedemptionResult {
    data class Accepted(val session: VoucherSession) : RedemptionResult
    data object NotFound : RedemptionResult
    data object AlreadyUsed : RedemptionResult
    data object Blocked : RedemptionResult
    data object Expired : RedemptionResult
}

class VoucherRepository(
    private val database: VendoDatabase
) {
    private val voucherDao = database.voucherDao()
    private val sessionDao = database.sessionDao()

    suspend fun redeem(codeInput: String, clientAddress: String?): RedemptionResult {
        val code = codeInput.trim().uppercase()
        if (code.isBlank()) return RedemptionResult.NotFound

        return database.withTransaction {
            val voucher = voucherDao.findByCode(code)
                ?: return@withTransaction RedemptionResult.NotFound

            if (voucher.status == Voucher.STATUS_BLOCKED) {
                return@withTransaction RedemptionResult.Blocked
            }
            if (voucher.status == Voucher.STATUS_USED) {
                return@withTransaction RedemptionResult.AlreadyUsed
            }

            val now = System.currentTimeMillis()
            if (voucher.expiresAt <= now) {
                return@withTransaction RedemptionResult.Expired
            }

            val changed = voucherDao.markUsedIfAvailable(voucher.id, now)
            if (changed != 1) {
                return@withTransaction RedemptionResult.AlreadyUsed
            }

            val end = minOf(voucher.expiresAt, now + voucher.durationMinutes * 60_000L)
            val session = VoucherSession(
                voucherId = voucher.id,
                voucherCode = voucher.code,
                clientAddress = clientAddress,
                startedAt = now,
                endsAt = end
            )
            val sessionId = sessionDao.insert(session)
            RedemptionResult.Accepted(session.copy(id = sessionId))
        }
    }

    suspend fun expireFinishedSessions() {
        sessionDao.expireFinished(System.currentTimeMillis())
    }
}
