package com.example.data.classroom

import com.example.ui.localization.AppLanguage
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object InviteCodeRotator {
    const val ROTATION_INTERVAL_MS: Long = 6L * 60L * 60L * 1000L
    const val CLOCK_SKEW_GRACE_MS: Long = 2L * 60L * 1000L
    const val EXPIRED_CODE_TTL_MS: Long = 12L * 60L * 60L * 1000L

    private const val HMAC_ALGO = "HmacSHA256"
    private const val SECRET_BYTES = 16

    fun generateSecret(): String {
        val bytes = ByteArray(SECRET_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun deriveLegacySecret(classId: String, ownerId: String): String {
        val input = "tablics:legacy_secret:${classId.trim()}:${ownerId.trim().uppercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytesToHex(digest.copyOf(SECRET_BYTES))
    }

    fun slotForTime(nowMs: Long): Long = if (nowMs <= 0L) 0L else nowMs / ROTATION_INTERVAL_MS

    fun slotExpiresAtMs(slot: Long): Long = (slot.coerceAtLeast(0L) + 1L) * ROTATION_INTERVAL_MS

    fun currentCodeExpiresAtMs(nowMs: Long): Long = slotExpiresAtMs(slotForTime(nowMs))

    fun remainingMs(nowMs: Long): Long = (currentCodeExpiresAtMs(nowMs) - nowMs).coerceAtLeast(0L)

    fun codeForSlot(secret: String, slot: Long): String {
        val cleanSecret = secret.trim()
        require(cleanSecret.isNotEmpty()) { "Invite secret must not be blank" }
        val mac = Mac.getInstance(HMAC_ALGO)
        mac.init(SecretKeySpec(cleanSecret.toByteArray(Charsets.UTF_8), HMAC_ALGO))
        val digest = mac.doFinal("tablics:cls:slot:$slot".toByteArray(Charsets.UTF_8))
        val num = ByteBuffer.wrap(digest, 0, 4).int and 0x7FFFFFFF
        val code = 100_000 + (num % 900_000)
        return code.toString()
    }

    fun currentCode(secret: String, nowMs: Long): String =
        codeForSlot(secret, slotForTime(nowMs))

    fun isValidSixDigitCode(code: String): Boolean =
        code.length == 6 && code.all { it.isDigit() }

    fun resolveActiveCode(
        secret: String,
        customCode: String,
        customExpiresAtMs: Long,
        nowMs: Long
    ): Pair<String, Long> {
        val cleanCustom = customCode.trim()
        if (isValidSixDigitCode(cleanCustom) && customExpiresAtMs > nowMs) {
            return cleanCustom to customExpiresAtMs
        }
        val slot = slotForTime(nowMs)
        return codeForSlot(secret, slot) to slotExpiresAtMs(slot)
    }

    fun isCodeValid(
        secret: String,
        code: String,
        nowMs: Long,
        graceMs: Long = CLOCK_SKEW_GRACE_MS
    ): Boolean {
        if (secret.isBlank() || code.length != 6 || !code.all { it.isDigit() }) return false
        val slot = slotForTime(nowMs)
        if (constantTimeEquals(codeForSlot(secret, slot), code)) return true
        val elapsedInSlot = nowMs - (slot * ROTATION_INTERVAL_MS)
        if (slot > 0L && elapsedInSlot in 0L..graceMs) {
            return constantTimeEquals(codeForSlot(secret, slot - 1L), code)
        }
        return false
    }

    fun isCodeExpired(
        secret: String,
        code: String,
        nowMs: Long,
        lookbackSlots: Int = 16
    ): Boolean {
        if (secret.isBlank() || code.length != 6 || !code.all { it.isDigit() }) return false
        if (isCodeValid(secret, code, nowMs)) return false
        val currentSlot = slotForTime(nowMs)
        val maxBack = lookbackSlots.coerceAtLeast(1)
        for (i in 1..maxBack) {
            val prevSlot = currentSlot - i
            if (prevSlot < 0L) break
            if (constantTimeEquals(codeForSlot(secret, prevSlot), code)) return true
        }
        return false
    }

    fun formatCountdown(remainingMs: Long, language: AppLanguage): String {
        val totalMinutes = ((remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        val hUnit = when (language) {
            AppLanguage.RU -> "ч"
            AppLanguage.AZ -> "s"
            AppLanguage.EN -> "h"
        }
        val mUnit = when (language) {
            AppLanguage.RU -> "м"
            AppLanguage.AZ -> "d"
            AppLanguage.EN -> "m"
        }
        return when {
            hours > 0 && minutes > 0 -> "$hours$hUnit $minutes$mUnit"
            hours > 0 -> "$hours$hUnit"
            else -> "${minutes.coerceAtLeast(1)}$mUnit"
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    private fun bytesToHex(bytes: ByteArray): String = buildString(bytes.size * 2) {
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            append(HEX[v ushr 4])
            append(HEX[v and 0x0F])
        }
    }

    private const val HEX = "0123456789abcdef"
}
