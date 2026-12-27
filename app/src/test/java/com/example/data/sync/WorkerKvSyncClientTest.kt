package com.example.data.sync

import com.example.data.classroom.ServerClock
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkerKvSyncClientTest {

    @After
    fun tearDown() {
        ServerClock.resetForTest()
    }

    @Test
    fun buildSaveBody_wrapsKeyUpdatedAtAndData() {
        val rawData = """{"theme":"bubbles","lessonsCount":5}"""
        val payload = WorkerKvSyncClient.buildSaveBody("card_abc123", rawData, 1_760_000_000_000L)
        val json = JSONObject(payload)

        assertEquals("card_abc123", json.getString("key"))
        assertEquals(1_760_000_000_000L, json.getLong("updatedAtMs"))
        val data = json.getJSONObject("data")
        assertEquals("bubbles", data.getString("theme"))
        assertEquals(5, data.getInt("lessonsCount"))
    }

    @Test
    fun parseSaveResponse_handlesSuccessErrorAndHelloWorld() {
        val okRes = WorkerKvSyncClient.parseSaveResponse(
            httpCode = 200,
            isSuccessful = true,
            rawBody = """{"ok":true,"key":"card_1","updatedAtMs":1760000005000,"serverTimeMs":1760000005123}""",
            fallbackKey = "fallback",
            fallbackUpdatedAtMs = 1L
        )
        assertTrue(okRes.isSuccess)
        assertEquals("card_1", okRes.getOrThrow().key)
        assertEquals(1_760_000_005_000L, okRes.getOrThrow().updatedAtMs)

        val errRes = WorkerKvSyncClient.parseSaveResponse(
            httpCode = 503,
            isSuccessful = false,
            rawBody = """{"ok":false,"error":"KV binding Tablics is not configured"}""",
            fallbackKey = "fallback",
            fallbackUpdatedAtMs = 1L
        )
        assertTrue(errRes.isFailure)
        assertTrue(errRes.exceptionOrNull()?.message.orEmpty().contains("Tablics"))

        val plainRes = WorkerKvSyncClient.parseSaveResponse(
            httpCode = 200,
            isSuccessful = true,
            rawBody = "Hello World!",
            fallbackKey = "fallback",
            fallbackUpdatedAtMs = 1L
        )
        assertTrue(plainRes.isFailure)
        assertTrue(plainRes.exceptionOrNull() is WorkerNotReadyException)
    }

    @Test
    fun parseLoadResponse_handlesFoundNotFoundErrorAndHelloWorld() {
        val foundRes = WorkerKvSyncClient.parseLoadResponse(
            httpCode = 200,
            isSuccessful = true,
            rawBody = """{"ok":true,"key":"card_2","found":true,"updatedAtMs":1760000010000,"data":{"lang":"ru"},"serverTimeMs":1760000010500}""",
            fallbackKey = "fallback"
        )
        assertTrue(foundRes.isSuccess)
        val loaded = foundRes.getOrThrow()
        assertTrue(loaded.found)
        assertEquals("card_2", loaded.key)
        assertEquals(1_760_000_010_000L, loaded.updatedAtMs)
        assertEquals("ru", JSONObject(loaded.dataJson).getString("lang"))

        val emptyRes = WorkerKvSyncClient.parseLoadResponse(
            httpCode = 200,
            isSuccessful = true,
            rawBody = """{"ok":true,"key":"card_2","found":false,"data":null}""",
            fallbackKey = "fallback"
        )
        assertTrue(emptyRes.isSuccess)
        assertFalse(emptyRes.getOrThrow().found)
        assertEquals("", emptyRes.getOrThrow().dataJson)

        val errRes = WorkerKvSyncClient.parseLoadResponse(
            httpCode = 500,
            isSuccessful = false,
            rawBody = """{"ok":false,"error":"Internal error"}""",
            fallbackKey = "fallback"
        )
        assertTrue(errRes.isFailure)

        val plainRes = WorkerKvSyncClient.parseLoadResponse(
            httpCode = 200,
            isSuccessful = true,
            rawBody = "Hello World!",
            fallbackKey = "fallback"
        )
        assertTrue(plainRes.isFailure)
        assertTrue(plainRes.exceptionOrNull() is WorkerNotReadyException)
    }
}
