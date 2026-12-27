package com.example.data.mcp

import android.net.Uri
import kotlinx.coroutines.runBlocking
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OAuthAppLinkManagerTest {

    private val baseUrl = "https://tablics.shamxalrasul.workers.dev"
    private val validChallenge = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
    private val validRedirect = "https://chatgpt.com/connector_platform_oauth_redirect"

    private fun validAuthorizeUrl(extra: String = ""): String =
        "$baseUrl/oauth/authorize?response_type=code&client_id=tb_abc123&redirect_uri=$validRedirect" +
            "&code_challenge=$validChallenge&code_challenge_method=S256&state=state_xyz_123" +
            "&scope=schedule%3Aread+homework%3Aread+events%3Aread+profile%3Aread$extra"

    private fun formParams(body: FormBody): Map<String, String> =
        (0 until body.size).associate { body.name(it) to body.value(it) }

    private fun fakeClient(handler: (okhttp3.Request) -> Response): OkHttpClient =
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()

    @Test
    fun parsesValidHttpsAppLink() {
        val uri = Uri.parse(validAuthorizeUrl())
        assertTrue(OAuthAppLinkParser.isOAuthAppLink(uri, baseUrl))

        val res = OAuthAppLinkParser.parseUri(uri, baseUrl, nowMs = 1_000L)
        assertTrue(res is OAuthParseResult.Valid)
        val req = (res as OAuthParseResult.Valid).request
        assertEquals("tb_abc123", req.clientId)
        assertEquals("chatgpt.com", req.redirectHost)
        assertEquals("S256", req.codeChallengeMethod)
        assertEquals("state_xyz_123", req.state)
        assertEquals(listOf("schedule:read", "homework:read", "events:read", "profile:read"), req.scopes)
        assertNull(req.resource)
        assertFalse(req.isExpired(1_000L + 60_000L))
        assertTrue(req.isExpired(1_000L + OAuthAuthorizationRequest.SESSION_TTL_MS))
    }

    @Test
    fun rejectsUnsafeSchemesWrongHostDuplicatesMalformedEncodingAndEmbeddedTokens() {
        assertFalse(OAuthAppLinkParser.isOAuthAppLink(Uri.parse("http://tablics.shamxalrasul.workers.dev/oauth/authorize"), baseUrl))
        assertFalse(OAuthAppLinkParser.isOAuthAppLink(Uri.parse("https://evil.example.com/oauth/authorize"), baseUrl))

        val withToken = OAuthAppLinkParser.parseUrlString(validAuthorizeUrl("&access_token=secret123"), baseUrl)
        assertTrue(withToken is OAuthParseResult.Invalid)

        val withFragmentToken = OAuthAppLinkParser.parseUrlString("${validAuthorizeUrl()}#access_token=secret123", baseUrl)
        assertTrue(withFragmentToken is OAuthParseResult.Invalid)

        val badMethod = validAuthorizeUrl().replace("code_challenge_method=S256", "code_challenge_method=plain")
        assertTrue(OAuthAppLinkParser.parseUrlString(badMethod, baseUrl) is OAuthParseResult.Invalid)

        val badRedirect = validAuthorizeUrl().replace(validRedirect, "javascript:alert(1)")
        assertTrue(OAuthAppLinkParser.parseUrlString(badRedirect, baseUrl) is OAuthParseResult.Invalid)

        val duplicateState = OAuthAppLinkParser.parseUrlString(validAuthorizeUrl("&state=extra"), baseUrl)
        assertTrue(duplicateState is OAuthParseResult.Invalid)

        val malformedPct = OAuthAppLinkParser.parseUrlString(validAuthorizeUrl("&state=%ZZ"), baseUrl)
        assertTrue(malformedPct is OAuthParseResult.Invalid)

        val badResource = OAuthAppLinkParser.parseUrlString(validAuthorizeUrl("&resource=javascript%3Aalert(1)"), baseUrl)
        assertTrue(badResource is OAuthParseResult.Invalid)
    }

    @Test
    fun parsesAndForwardsOptionalResourceParameter() = runBlocking {
        val resourceUrl = "https://tablics.shamxalrasul.workers.dev/mcp"
        val res = OAuthAppLinkParser.parseUrlString(
            validAuthorizeUrl("&resource=https%3A%2F%2Ftablics.shamxalrasul.workers.dev%2Fmcp"),
            baseUrl
        )
        assertTrue(res is OAuthParseResult.Valid)
        val req = (res as OAuthParseResult.Valid).request
        assertEquals(resourceUrl, req.resource)

        var seenResource: String? = null
        val client = OAuthAuthorizeClient(fakeClient { httpReq ->
            seenResource = httpReq.url.queryParameter("resource")
            Response.Builder()
                .request(httpReq)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(
                    """
                    <h1>Разрешить TablicsAuditProbe доступ к расписанию и домашним заданиям?</h1>
                    <ul><li><strong>schedule:read</strong> — Расписание</li></ul>
                    <input type="hidden" name="session" value="tbs_res_1"/>
                    <input type="hidden" name="csrf_token" value="tbcsrf_res_1"/>
                    """.trimIndent().toResponseBody("text/html".toMediaType())
                )
                .build()
        })

        val sessionRes = client.fetchSessionInfo(req)
        assertTrue(sessionRes.isSuccess)
        assertEquals(resourceUrl, seenResource)
        assertEquals("tbs_res_1", sessionRes.getOrThrow().sessionId)
        assertEquals("tbcsrf_res_1", sessionRes.getOrThrow().csrfToken)
    }

    @Test
    fun validatesCallbackLocationStateAndBlocksTokenLeak() {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request

        val ok = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "$validRedirect?code=one_time_code_987654&state=state_xyz_123",
            request = req,
            expectCode = true
        )
        assertTrue(ok is OAuthCallbackResult.Approved)

        val wrongState = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "$validRedirect?code=one_time_code_987654&state=tampered",
            request = req,
            expectCode = true
        )
        assertTrue(wrongState is OAuthCallbackResult.Error)

        val wrongHost = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "https://evil.example.com/cb?code=one_time_code_987654&state=state_xyz_123",
            request = req,
            expectCode = true
        )
        assertTrue(wrongHost is OAuthCallbackResult.Error)

        val leakedToken = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "$validRedirect?code=one_time_code_987654&access_token=leak&state=state_xyz_123",
            request = req,
            expectCode = true
        )
        assertTrue(leakedToken is OAuthCallbackResult.Error)

        val malformedCb = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "$validRedirect?code=one_time_code_987654&state=%ZZ",
            request = req,
            expectCode = true
        )
        assertTrue(malformedCb is OAuthCallbackResult.Error)

        val denied = OAuthAppLinkParser.validateCallbackUrl(
            locationHeader = "$validRedirect?error=access_denied&error_description=Cancelled+by+user&state=state_xyz_123",
            request = req,
            expectCode = false
        )
        assertTrue(denied is OAuthCallbackResult.Denied)
    }

    @Test
    fun parsesLiveWorkerHtmlConsentReverseAttrsAndLegacyCsrf() {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request
        val liveHtml = """
            <html><body>
            <h1>Разрешить TablicsAuditProbe доступ к расписанию и домашним заданиям?</h1>
            <ul>
              <li><strong>schedule:read</strong> — школьное расписание</li>
              <li><strong>homework:read</strong> — домашние задания</li>
              <li><strong>events:read</strong> — мероприятия</li>
            </ul>
            <div class="err">Неверный Card ID / Email или пароль Tablics.</div>
            <form method="POST" action="/oauth/authorize">
              <input value="tbs_live_001" type="hidden" name="session"/>
              <input value="tbcsrf_live_001" type="hidden" name="csrf_token"/>
            </form>
            </body></html>
        """.trimIndent()

        val liveSession = OAuthAuthorizeClient.parseConsentHtml(liveHtml, req)
        assertEquals("TablicsAuditProbe", liveSession.clientName)
        assertEquals("tbs_live_001", liveSession.sessionId)
        assertEquals("tbcsrf_live_001", liveSession.csrfToken)
        assertEquals("csrf_token", liveSession.csrfFieldName)
        assertEquals(listOf("schedule:read", "homework:read", "events:read"), liveSession.scopes)

        val errText = OAuthAuthorizeClient.extractHtmlError(liveHtml)
        assertNotNull(errText)
        assertEquals("Неверный Card ID / Email или пароль Tablics.", errText)

        val legacyHtml = """
            <h1>Подключить ChatGPT &amp; MCP</h1>
            <form method="POST" action="/oauth/authorize">
              <input type="hidden" name="csrf" value="legacy_csrf_1"/>
              <input type="hidden" name="scope" value="schedule:read events:read"/>
            </form>
        """.trimIndent()
        val legacySession = OAuthAuthorizeClient.parseConsentHtml(legacyHtml, req)
        assertEquals("ChatGPT & MCP", legacySession.clientName)
        assertNull(legacySession.sessionId)
        assertEquals("legacy_csrf_1", legacySession.csrfToken)
        assertEquals("csrf", legacySession.csrfFieldName)
        assertEquals(listOf("schedule:read", "events:read"), legacySession.scopes)
    }

    @Test
    fun submitDecisionUsesSessionCsrfTokenAndRotatesOnHttp401() = runBlocking {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request
        val captured = mutableListOf<Map<String, String>>()
        val client = OAuthAuthorizeClient(fakeClient { httpReq ->
            val params = formParams(httpReq.body as FormBody)
            captured.add(params)
            if (params["action"] == "approve") {
                val rotatedHtml = """
                    <div class="err">Неверный Card ID / Email или пароль Tablics.</div>
                    <form method="POST" action="/oauth/authorize">
                      <input type="hidden" name="session" value="tbs_session_1"/>
                      <input type="hidden" name="csrf_token" value="tbcsrf_rotated_2"/>
                    </form>
                """.trimIndent()
                Response.Builder()
                    .request(httpReq)
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body(rotatedHtml.toResponseBody("text/html".toMediaType()))
                    .build()
            } else {
                Response.Builder()
                    .request(httpReq)
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header("Location", "$validRedirect?error=access_denied&error_description=Cancelled+by+user&state=state_xyz_123")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
        })

        val approveRes = client.submitDecision(
            request = req,
            approve = true,
            identifier = "CARD123",
            password = "wrong-password",
            sessionId = "tbs_session_1",
            csrfToken = "tbcsrf_initial_1",
            csrfFieldName = "csrf_token"
        )
        assertTrue(approveRes is OAuthCallbackResult.Error)
        val err = approveRes as OAuthCallbackResult.Error
        assertEquals(401, err.httpCode)
        assertEquals("tbs_session_1", err.updatedSessionId)
        assertEquals("tbcsrf_rotated_2", err.updatedCsrfToken)
        assertEquals("csrf_token", err.updatedCsrfFieldName)

        assertEquals("tbs_session_1", captured[0]["session"])
        assertEquals("tbcsrf_initial_1", captured[0]["csrf_token"])
        assertEquals("approve", captured[0]["action"])
        assertEquals("CARD123", captured[0]["identifier"])
        assertEquals("wrong-password", captured[0]["password"])
        assertFalse(captured[0].containsKey("csrf"))
        assertFalse(captured[0].containsKey("client_id"))

        val denyRes = client.submitDecision(
            request = req,
            approve = false,
            sessionId = err.updatedSessionId,
            csrfToken = err.updatedCsrfToken,
            csrfFieldName = err.updatedCsrfFieldName ?: "csrf_token"
        )
        assertTrue(denyRes is OAuthCallbackResult.Denied)
        assertEquals("tbs_session_1", captured[1]["session"])
        assertEquals("tbcsrf_rotated_2", captured[1]["csrf_token"])
        assertEquals("deny", captured[1]["action"])
        assertFalse(captured[1].containsKey("password"))
    }

    @Test
    fun submitDecisionRejectsMissingOrBlankSessionIdWithoutSendingRequest() = runBlocking {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request
        var networkCalls = 0
        val client = OAuthAuthorizeClient(fakeClient { httpReq ->
            networkCalls++
            throw AssertionError("Network request must not be sent when sessionId is missing: ${httpReq.url}")
        })

        val resNull = client.submitDecision(
            request = req,
            approve = true,
            identifier = "CARD123",
            password = "secret-password",
            sessionId = null,
            csrfToken = "tbcsrf_1"
        )
        assertTrue(resNull is OAuthCallbackResult.Error)
        assertTrue((resNull as OAuthCallbackResult.Error).message.contains("restart authorization", ignoreCase = true))

        val resBlank = client.submitDecision(
            request = req,
            approve = false,
            sessionId = "   ",
            csrfToken = "tbcsrf_1"
        )
        assertTrue(resBlank is OAuthCallbackResult.Error)
        assertTrue((resBlank as OAuthCallbackResult.Error).message.contains("invalid", ignoreCase = true))
        assertEquals(0, networkCalls)
    }

    @Test
    fun submitDecisionRejectsMissingOrBlankCsrfTokenWithoutSendingRequest() = runBlocking {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request
        var networkCalls = 0
        val client = OAuthAuthorizeClient(fakeClient { httpReq ->
            networkCalls++
            throw AssertionError("Network request must not be sent when csrfToken is missing: ${httpReq.url}")
        })

        val resNull = client.submitDecision(
            request = req,
            approve = true,
            identifier = "CARD123",
            password = "secret-password",
            sessionId = "tbs_1",
            csrfToken = null
        )
        assertTrue(resNull is OAuthCallbackResult.Error)
        assertTrue((resNull as OAuthCallbackResult.Error).message.contains("restart authorization", ignoreCase = true))

        val resBlank = client.submitDecision(
            request = req,
            approve = false,
            sessionId = "tbs_1",
            csrfToken = ""
        )
        assertTrue(resBlank is OAuthCallbackResult.Error)
        assertTrue((resBlank as OAuthCallbackResult.Error).message.contains("invalid", ignoreCase = true))
        assertEquals(0, networkCalls)
    }

    @Test
    fun submitDecisionApproveAndDenyWorkWithValidSession() = runBlocking {
        val req = (OAuthAppLinkParser.parseUrlString(validAuthorizeUrl(), baseUrl) as OAuthParseResult.Valid).request
        val captured = mutableListOf<Map<String, String>>()
        val client = OAuthAuthorizeClient(fakeClient { httpReq ->
            val params = formParams(httpReq.body as FormBody)
            captured.add(params)
            val location = if (params["action"] == "approve") {
                "$validRedirect?code=auth_code_12345678&state=state_xyz_123"
            } else {
                "$validRedirect?error=access_denied&error_description=Cancelled+by+user&state=state_xyz_123"
            }
            Response.Builder()
                .request(httpReq)
                .protocol(Protocol.HTTP_1_1)
                .code(302)
                .message("Found")
                .header("Location", location)
                .body("".toResponseBody("text/plain".toMediaType()))
                .build()
        })

        val approveRes = client.submitDecision(
            request = req,
            approve = true,
            identifier = "CARD123",
            password = "correct-password",
            sessionId = "tbs_valid_1",
            csrfToken = "tbcsrf_valid_1",
            csrfFieldName = "csrf_token"
        )
        assertTrue(approveRes is OAuthCallbackResult.Approved)
        assertEquals("approve", captured[0]["action"])
        assertEquals("tbs_valid_1", captured[0]["session"])
        assertEquals("tbcsrf_valid_1", captured[0]["csrf_token"])
        assertEquals("CARD123", captured[0]["identifier"])
        assertEquals("correct-password", captured[0]["password"])

        val denyRes = client.submitDecision(
            request = req,
            approve = false,
            sessionId = "tbs_valid_2",
            csrfToken = "tbcsrf_valid_2",
            csrfFieldName = "csrf_token"
        )
        assertTrue(denyRes is OAuthCallbackResult.Denied)
        assertEquals("deny", captured[1]["action"])
        assertEquals("tbs_valid_2", captured[1]["session"])
        assertEquals("tbcsrf_valid_2", captured[1]["csrf_token"])
        assertFalse(captured[1].containsKey("password"))
    }
}
