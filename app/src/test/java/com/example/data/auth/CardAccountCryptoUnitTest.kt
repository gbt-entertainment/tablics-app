package com.example.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardAccountCryptoUnitTest {

    @Test
    fun passwordHashingProducesSaltedHashAndVerifiesCorrectPassword() {
        val raw = "TablicsSecret2026!"
        val hash1 = PasswordCryptoHelper.hashPassword(raw)
        val hash2 = PasswordCryptoHelper.hashPassword(raw)

        assertNotEquals("Salted hashes must differ for identical inputs", hash1, hash2)
        assertTrue(hash1.startsWith("PBKDF2_SHA256:") || hash1.startsWith("PBKDF2_SHA1:"))
        assertFalse(hash1.contains(raw))
        assertTrue(PasswordCryptoHelper.verifyPassword(raw, hash1))
        assertTrue(PasswordCryptoHelper.verifyPassword(raw, hash2))
    }

    @Test
    fun wrongOrMalformedPasswordIsRejected() {
        val hash = PasswordCryptoHelper.hashPassword("CorrectPass123")
        assertFalse(PasswordCryptoHelper.verifyPassword("WrongPass123", hash))
        assertFalse(PasswordCryptoHelper.verifyPassword("", hash))
        assertFalse(PasswordCryptoHelper.verifyPassword("CorrectPass123", ""))
        assertFalse(PasswordCryptoHelper.verifyPassword("CorrectPass123", "PBKDF2_SHA256:bad"))
    }

    @Test
    fun serverAccountRecordRetainsSaltedHashAndVerifiesWithoutPlaintextStorage() {
        val pwd = "MyPassword99"
        val hash = PasswordCryptoHelper.hashPassword(pwd)
        val record = ServerAccountRecord(
            cardId = " a7b2k9m4 ",
            cardNumber = "5451 8821 1234 5678",
            firstName = "Алиса",
            surname = "Смирнова",
            createdDate = "05/12/2026",
            roleName = "STUDENT",
            grade = 8,
            countryCode = "RU",
            schoolShiftName = "FIRST",
            passwordHash = hash,
            scheduleJson = "{\"lessons\":[]}",
            tabCoins = 250,
            serverObjectId = "obj_123",
            updatedAt = 1796500000000L
        )

        assertFalse("Record passwordHash must never equal or contain plaintext password", record.passwordHash.contains(pwd))
        assertEquals("A7B2K9M4", CardAccountServerService.normalizeCardId(record.cardId))
        assertEquals("Алиса", record.firstName)
        assertEquals("Смирнова", record.surname)
        assertEquals(8, record.grade)
        assertEquals(250, record.tabCoins)
        assertEquals("obj_123", record.serverObjectId)
        assertTrue(PasswordCryptoHelper.verifyPassword(pwd, record.passwordHash))
    }

    @Test
    fun cardIdHashAndNormalizationMatchAcrossFormatting() {
        assertEquals("A7K2M9P4", CardAccountServerService.normalizeCardId(" a7k2-m9p4 "))
        assertEquals(
            CardAccountServerService.hashCardId("a7k2m9p4"),
            CardAccountServerService.hashCardId("A7K2 M9P4")
        )
    }

    @Test
    fun payloadCodecRoundtripsCompressedScheduleAndThemesState() {
        val original = """
            {"app":"Tablics","themeMode":"DARK","activeSkinId":"cyber_neon","tabCoins":750,"dayStreak":12,"lessons":[{"subject":"Математика","homework":"Стр. 42 №5"}]}
        """.trimIndent().repeat(15)

        val compressed = PayloadCodec.compressToBase64(original)
        assertTrue("Compressed payload should be much smaller than input", compressed.length < original.length / 2)
        val restored = PayloadCodec.decompressFromBase64(compressed)
        assertNotNull(restored)
        assertEquals(original, restored)
    }

    @Test
    fun serverAccountRecordStoresThemesCoinsStreakAndTemplatesFields() {
        val hash = PasswordCryptoHelper.hashPassword("Pass2026!")
        val record = ServerAccountRecord(
            cardId = "Z9X8C7V6",
            cardNumber = "5451 8821 9999 0000",
            firstName = "Иван",
            surname = "Петров",
            createdDate = "06/12/2026",
            roleName = "STUDENT",
            grade = 9,
            countryCode = "RU",
            schoolShiftName = "SECOND",
            passwordHash = hash,
            scheduleJson = """{"lessons":[{"subject":"Физика"}]}""",
            tabCoins = 850,
            themeMode = "DARK",
            activeSkinId = "sakura_bloom",
            purchasedSkinsJson = """["classic_indigo","sakura_bloom"]""",
            tabCoinsStateJson = """{"balance":850}""",
            streakStateJson = """{"dayStreak":7,"streakFreezes":3}""",
            templatesJson = """[{"subject":"Физика"}]""",
            highlightsJson = """[{"day":1,"color":"CYAN"}]""",
            languageCode = "ru",
            serverObjectId = "obj_999",
            updatedAt = 1796500123456L
        )

        assertEquals("DARK", record.themeMode)
        assertEquals("sakura_bloom", record.activeSkinId)
        assertTrue(record.purchasedSkinsJson.contains("sakura_bloom"))
        assertEquals(850, record.tabCoins)
        assertTrue(record.streakStateJson.contains("dayStreak"))
        assertTrue(record.templatesJson.contains("Физика"))
        assertTrue(record.highlightsJson.contains("CYAN"))
    }
}
