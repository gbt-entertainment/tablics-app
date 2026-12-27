package com.example.data.idcard

import com.example.data.qr.QrCodeHelper
import com.example.data.qr.QrScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentIdCardUnitTest {

    @Test
    fun studentIdCardData_formatsQrPayloadAndDisplayNameCorrectly() {
        val data = StudentIdCardData(
            firstName = "Алиса",
            surname = "Смирнова",
            cardId = "A7K92M4P",
            cardNumber = "5451 8821 3940 1827",
            createdDate = "29/11/2026"
        )

        assertEquals("АЛИСА СМИРНОВА", data.displayFullName)
        val expectedQr = """
            Name: Алиса
            Surname: Смирнова
            ID: A7K92M4P
            Card number: 5451 8821 3940 1827
            Created date: 29/11/2026
        """.trimIndent()
        assertEquals(expectedQr, data.toQrPayload())

        val parsed = QrCodeHelper.parseScannedPayload(data.toQrPayload())
        assertTrue(parsed is QrScanResult.StudentIdCard)
        val idResult = parsed as QrScanResult.StudentIdCard
        assertEquals("Алиса", idResult.name)
        assertEquals("Смирнова", idResult.surname)
        assertEquals("A7K92M4P", idResult.id)
        assertEquals("5451 8821 3940 1827", idResult.cardNumber)
        assertEquals("29/11/2026", idResult.createdDate)
    }

    @Test
    fun studentIdCardData_splitsCombinedNameWhenSurnameEmpty() {
        val data = StudentIdCardData(
            firstName = "Иван Петров",
            surname = "",
            cardId = "12AB34CD",
            cardNumber = "5451 8821 0001 9999",
            createdDate = "01/09/2025"
        )

        assertEquals("Иван", data.effectiveFirstName)
        assertEquals("Петров", data.effectiveSurname)
        assertEquals("ИВАН ПЕТРОВ", data.displayFullName)
    }
}
