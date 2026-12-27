package com.example.data.classroom

import com.example.ui.localization.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteCodeRotatorTest {

    @After
    fun tearDown() {
        ServerClock.resetForTest()
    }

    @Test
    fun rotationInterval_isExactlySixHours() {
        assertEquals(6L * 60L * 60L * 1000L, InviteCodeRotator.ROTATION_INTERVAL_MS)
    }

    @Test
    fun codeForSlot_isDeterministicSixDigitsAndRotatesEverySixHours() {
        val secret = "0123456789abcdef0123456789abcdef"
        val baseTime = 1_760_000_000_000L
        val slot0 = InviteCodeRotator.slotForTime(baseTime)
        val slot1 = InviteCodeRotator.slotForTime(baseTime + InviteCodeRotator.ROTATION_INTERVAL_MS)

        val codeA = InviteCodeRotator.codeForSlot(secret, slot0)
        val codeB = InviteCodeRotator.codeForSlot(secret, slot0)
        val codeNext = InviteCodeRotator.codeForSlot(secret, slot1)

        assertEquals(6, codeA.length)
        assertTrue(codeA.all { it.isDigit() })
        assertEquals(codeA, codeB)
        assertEquals(slot0 + 1L, slot1)
        assertNotEquals(codeA, codeNext)
    }

    @Test
    fun isCodeValid_respectsGraceWindowAndRejectsExpiredCodes() {
        val secret = InviteCodeRotator.generateSecret()
        val slot = 80_000L
        val slotStartMs = slot * InviteCodeRotator.ROTATION_INTERVAL_MS
        val prevCode = InviteCodeRotator.codeForSlot(secret, slot - 1L)
        val curCode = InviteCodeRotator.codeForSlot(secret, slot)

        // Current code is valid immediately
        assertTrue(InviteCodeRotator.isCodeValid(secret, curCode, slotStartMs + 5_000L))
        // Previous code is valid within 2-minute clock skew grace window
        assertTrue(InviteCodeRotator.isCodeValid(secret, prevCode, slotStartMs + 60_000L))
        // Previous code is rejected after grace window and flagged expired
        val afterGrace = slotStartMs + InviteCodeRotator.CLOCK_SKEW_GRACE_MS + 10_000L
        assertFalse(InviteCodeRotator.isCodeValid(secret, prevCode, afterGrace))
        assertTrue(InviteCodeRotator.isCodeExpired(secret, prevCode, afterGrace))
        // Random wrong code is neither valid nor expired for this secret
        val wrong = if (curCode != "111111" && prevCode != "111111") "111111" else "222222"
        assertFalse(InviteCodeRotator.isCodeValid(secret, wrong, afterGrace))
        assertFalse(InviteCodeRotator.isCodeExpired(secret, wrong, afterGrace))
    }

    @Test
    fun legacySecret_isDeterministicAndUniquePerClass() {
        val s1 = InviteCodeRotator.deriveLegacySecret("432e1f8526c9406bac45", "4LBQ19U5")
        val s2 = InviteCodeRotator.deriveLegacySecret("432e1f8526c9406bac45", "4lbq19u5")
        val s3 = InviteCodeRotator.deriveLegacySecret("15a7a967238b414fb78d", "IC1Y671H")

        assertEquals(32, s1.length)
        assertEquals(s1, s2)
        assertNotEquals(s1, s3)
    }

    @Test
    fun formatCountdown_formatsLocalizedStrings() {
        val fiveHoursFortyTwoMin = (5L * 60L + 42L) * 60_000L
        assertEquals("5ч 42м", InviteCodeRotator.formatCountdown(fiveHoursFortyTwoMin, AppLanguage.RU))
        assertEquals("5h 42m", InviteCodeRotator.formatCountdown(fiveHoursFortyTwoMin, AppLanguage.EN))
        assertEquals("5s 42d", InviteCodeRotator.formatCountdown(fiveHoursFortyTwoMin, AppLanguage.AZ))

        val fourteenMin = 14L * 60_000L
        assertEquals("14м", InviteCodeRotator.formatCountdown(fourteenMin, AppLanguage.RU))
        assertEquals("14m", InviteCodeRotator.formatCountdown(fourteenMin, AppLanguage.EN))
        assertEquals("14d", InviteCodeRotator.formatCountdown(fourteenMin, AppLanguage.AZ))

        val exactTwoHours = 2L * 60L * 60_000L
        assertEquals("2ч", InviteCodeRotator.formatCountdown(exactTwoHours, AppLanguage.RU))
    }

    @Test
    fun serverClock_syncsFromHttpDateHeader() {
        ServerClock.syncFromHttpDate("Sun, 21 Dec 2026 12:00:00 GMT")
        assertTrue(ServerClock.nowMs() > 1_760_000_000_000L)
    }

    @Test
    fun resolveActiveCode_prefersValidCustomCodeAndFallsBackAfterExpiry() {
        val secret = "0123456789abcdef0123456789abcdef"
        val now = 1_760_000_000_000L
        val expFuture = now + InviteCodeRotator.ROTATION_INTERVAL_MS
        val (customCode, customExp) = InviteCodeRotator.resolveActiveCode(secret, "654321", expFuture, now)
        assertEquals("654321", customCode)
        assertEquals(expFuture, customExp)

        val (rotCode, rotExp) = InviteCodeRotator.resolveActiveCode(secret, "654321", now - 1_000L, now)
        assertEquals(InviteCodeRotator.currentCode(secret, now), rotCode)
        assertEquals(InviteCodeRotator.currentCodeExpiresAtMs(now), rotExp)

        assertTrue(InviteCodeRotator.isValidSixDigitCode("123456"))
        assertFalse(InviteCodeRotator.isValidSixDigitCode("12345"))
        assertFalse(InviteCodeRotator.isValidSixDigitCode("12a456"))
    }
}
