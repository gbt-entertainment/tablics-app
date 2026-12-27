package com.example.data.auth

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EmailVerificationServiceTest {

    @Test
    fun emailAndCodeValidation() {
        assertTrue(EmailVerificationService.isValidEmail("User.Name+1@example.com"))
        assertTrue(EmailVerificationService.isValidEmail("  test@tablics.az  "))
        assertFalse(EmailVerificationService.isValidEmail(""))
        assertFalse(EmailVerificationService.isValidEmail("bad-email"))
        assertFalse(EmailVerificationService.isValidEmail("a..b@example.com"))
        assertFalse(EmailVerificationService.isValidEmail("user@domain"))

        assertTrue(EmailVerificationService.isValidSixDigitCode("123456"))
        assertFalse(EmailVerificationService.isValidSixDigitCode("12345"))
        assertFalse(EmailVerificationService.isValidSixDigitCode("1234567"))
        assertFalse(EmailVerificationService.isValidSixDigitCode("12ab56"))
    }

    @Test
    fun requestJsonBuildersNormalizeAndHandleOptionalCardHash() {
        val sendJson = JSONObject(EmailVerificationService.buildSendCodeJson("  USER@Example.COM "))
        assertEquals("user@example.com", sendJson.getString("email"))

        val verifyWithoutHash = JSONObject(
            EmailVerificationService.buildVerifyCodeJson("USER@Example.COM", " 123456 ", null)
        )
        assertEquals("user@example.com", verifyWithoutHash.getString("email"))
        assertEquals("123456", verifyWithoutHash.getString("code"))
        assertFalse(verifyWithoutHash.has("cardHash"))

        val verifyWithHash = JSONObject(
            EmailVerificationService.buildVerifyCodeJson("user@example.com", "654321", "abc123")
        )
        assertEquals("abc123", verifyWithHash.getString("cardHash"))
    }

    @Test
    fun parseSendAndVerifyResponses() {
        val sendOk = EmailVerificationService.parseSendCodeResponse(
            200,
            """{"ok":true,"expiresInSec":600}"""
        )
        assertTrue(sendOk.isSuccess)
        assertEquals(600, sendOk.getOrThrow().expiresInSec)

        val sendFail = EmailVerificationService.parseSendCodeResponse(
            429,
            """{"ok":false,"error":"Too many attempts, please wait"}"""
        )
        assertTrue(sendFail.isFailure)
        assertEquals(
            EmailVerificationErrorKind.RATE_LIMITED,
            (sendFail.exceptionOrNull() as EmailVerificationException).kind
        )

        val verifyOk = EmailVerificationService.parseVerifyCodeResponse(
            200,
            """{"ok":true,"verified":true,"email":"TEST@MAIL.COM","emailVerifiedAtMs":1700000000000}"""
        )
        assertTrue(verifyOk.isSuccess)
        assertTrue(verifyOk.getOrThrow().verified)
        assertEquals("test@mail.com", verifyOk.getOrThrow().email)
        assertEquals(1700000000000L, verifyOk.getOrThrow().emailVerifiedAtMs)

        val verifyExpired = EmailVerificationService.parseVerifyCodeResponse(
            400,
            """{"ok":false,"error":"Code expired"}"""
        )
        assertTrue(verifyExpired.isFailure)
        assertEquals(
            EmailVerificationErrorKind.CODE_EXPIRED,
            (verifyExpired.exceptionOrNull() as EmailVerificationException).kind
        )

        val verifyWrong = EmailVerificationService.parseVerifyCodeResponse(
            400,
            """{"ok":false,"error":"Invalid code"}"""
        )
        assertTrue(verifyWrong.isFailure)
        assertEquals(
            EmailVerificationErrorKind.INVALID_CODE,
            (verifyWrong.exceptionOrNull() as EmailVerificationException).kind
        )

        val verifyUnverifiedFlag = EmailVerificationService.parseVerifyCodeResponse(
            200,
            """{"ok":true,"verified":false,"error":"Wrong code"}"""
        )
        assertTrue(verifyUnverifiedFlag.isFailure)
    }

    @Test
    fun legacyServerAccountRecordDefaultsEmailFieldsSafely() {
        val legacyJson = JSONObject().apply {
            put("cardId", "AB12CD34")
            put("passwordHash", "PBKDF2_SHA256:aa:bb")
        }
        val legacy = ServerAccountRecord.fromJson(legacyJson)!!
        assertEquals("", legacy.email)
        assertFalse(legacy.emailVerified)
        assertEquals(0L, legacy.emailVerifiedAtMs)

        val updated = legacy.copy(
            email = "Student@Example.com",
            emailVerified = true,
            emailVerifiedAtMs = 1700000001234L
        )
        val roundTripped = ServerAccountRecord.fromJson(updated.toJson())!!
        assertEquals("student@example.com", roundTripped.email)
        assertTrue(roundTripped.emailVerified)
        assertEquals(1700000001234L, roundTripped.emailVerifiedAtMs)
    }
}
