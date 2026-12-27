package com.example.data.mcp

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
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
class McpIntegrationClientTest {

    @Test
    fun schoolEventSerializationAndSorting() {
        assertTrue(SchoolEvent.isValidDate("2026-12-28"))
        assertFalse(SchoolEvent.isValidDate("28-12-2026"))
        assertFalse(SchoolEvent.isValidDate("invalid"))

        val e1 = SchoolEvent(id = "a1", title = "Olympiad", date = "2026-12-29", startTime = "14:00", location = "Hall")
        val e2 = SchoolEvent(id = "b2", title = "Assembly", date = "2026-12-28", startTime = "09:00")
        val parsed = SchoolEvent.parseJsonArray(SchoolEvent.toJsonArray(listOf(e1, e2)))

        assertEquals(2, parsed.size)
        assertEquals("Assembly", parsed[0].title)
        assertEquals("Olympiad", parsed[1].title)
        assertEquals("Hall", parsed[1].location)
    }

    @Test
    fun parseMcpResponses() {
        val linkRes = McpIntegrationClient.parseLinkCodeResponse(
            JSONObject("""{"ok":true,"mcpUrl":"https://tablics.shamxalrasul.workers.dev/mcp","code":"482910","expiresInSec":600,"expiresAtMs":1700000000000,"timezone":"Asia/Baku"}""")
        )
        assertTrue(linkRes.isSuccess)
        assertEquals("482910", linkRes.getOrThrow().code)
        assertEquals("Asia/Baku", linkRes.getOrThrow().timezone)

        val badLink = McpIntegrationClient.parseLinkCodeResponse(
            JSONObject("""{"ok":false,"error":"Invalid password"}""")
        )
        assertTrue(badLink.isFailure)

        val tokRes = McpIntegrationClient.parseDirectTokenResponse(
            JSONObject("""{"ok":true,"mcpUrl":"https://tablics.shamxalrasul.workers.dev/mcp","token":"tab_mcp_abc123","tokenId":"tid1","prefix":"tab_mcp_abc…123","expiresAtMs":1700000000000,"timezone":"Asia/Baku"}""")
        )
        assertTrue(tokRes.isSuccess)
        assertEquals("tab_mcp_abc123", tokRes.getOrThrow().token)

        val listRes = McpIntegrationClient.parseTokensListResponse(
            JSONObject().apply {
                put("ok", true)
                put("tokens", JSONArray().put(JSONObject().apply {
                    put("tokenId", "t1")
                    put("label", "ChatGPT")
                    put("prefix", "tab_mcp_1234…abcd")
                    put("scope", "schedule:read homework:read events:read")
                }))
            }
        )
        assertTrue(listRes.isSuccess)
        assertEquals(1, listRes.getOrThrow().size)
        assertEquals("ChatGPT", listRes.getOrThrow()[0].label)
    }

    @Test
    fun listTokensHandles404And401And200() = runBlocking {
        var nextCode = 404
        var nextBody = """{"ok":false,"error":"Not found"}"""
        val http = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(nextCode)
                    .message("Mock")
                    .body(nextBody.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        val api = McpIntegrationClient(
            baseUrlProvider = { "https://tablics.shamxalrasul.workers.dev" },
            client = http
        )

        val res404 = api.listTokens("card-1", "pw")
        assertTrue(res404.isFailure)
        assertTrue(res404.exceptionOrNull()?.message.orEmpty().contains("HTTP 404"))

        nextCode = 401
        nextBody = """{"ok":false,"error":"invalid_credentials"}"""
        val res401 = api.listTokens("card-1", "wrong")
        assertTrue(res401.isFailure)
        assertTrue(res401.exceptionOrNull()?.message.orEmpty().contains("Invalid Card ID or password"))

        nextCode = 200
        nextBody = """{"ok":true,"tokens":[{"tokenId":"t9","label":"ChatGPT","prefix":"tab_mcp_9…z","scope":"schedule:read"}]}"""
        val res200 = api.listTokens("card-1", "ok")
        assertTrue(res200.isSuccess)
        assertEquals("t9", res200.getOrThrow().single().tokenId)
    }
}
