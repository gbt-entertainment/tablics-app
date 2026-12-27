package com.example.data.mcp

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.TablicsApplication
import com.example.ui.NavTab
import com.example.ui.OAuthConsentUiState
import com.example.ui.ScheduleViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.lang.reflect.Field

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OAuthPasswordLifecycleTest {

    private val baseUrl = "https://tablics.shamxalrasul.workers.dev"
    private val validChallenge = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
    private val validRedirect = "https://chatgpt.com/connector_platform_oauth_redirect"
    private val testPassword = "ultra-secret-test-password-987"
    private val createdVms = mutableListOf<ScheduleViewModel>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<TablicsApplication>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("com.gbtent.tablics")
                    .setProjectId("tablics-unit-test")
                    .setApiKey("unit-test-placeholder-key")
                    .build()
            )
        }
    }

    @After
    fun tearDown() {
        val onCleared = androidx.lifecycle.ViewModel::class.java.getDeclaredMethod("onCleared")
            .apply { isAccessible = true }
        createdVms.forEach { vm ->
            vm.clearEphemeralMcpPassword()
            onCleared.invoke(vm)
        }
        createdVms.clear()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun validRequest(): OAuthAuthorizationRequest {
        val url = "$baseUrl/oauth/authorize?response_type=code&client_id=tb_abc123&redirect_uri=$validRedirect" +
            "&code_challenge=$validChallenge&code_challenge_method=S256&state=state_pw_1" +
            "&scope=schedule%3Aread+homework%3Aread"
        return (OAuthAppLinkParser.parseUrlString(url, baseUrl) as OAuthParseResult.Valid).request
    }

    private fun createViewModel(client: OAuthAuthorizeClient): ScheduleViewModel {
        val app = ApplicationProvider.getApplicationContext<TablicsApplication>()
        val vm = ScheduleViewModel(app)
        getField(ScheduleViewModel::class.java, "oauthAuthorizeClient").set(vm, client)
        createdVms.add(vm)
        return vm
    }

    private fun getField(clazz: Class<*>, name: String): Field =
        clazz.getDeclaredField(name).apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun setConsentState(vm: ScheduleViewModel, state: OAuthConsentUiState?) {
        val flow = getField(ScheduleViewModel::class.java, "_oauthConsentState").get(vm) as MutableStateFlow<OAuthConsentUiState?>
        flow.value = state
    }

    private fun awaitMainUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20L)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun fakeAuthClient(handler: (okhttp3.Request) -> Response): OAuthAuthorizeClient =
        OAuthAuthorizeClient(
            OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .addInterceptor(Interceptor { chain -> handler(chain.request()) })
                .build()
        )

    private fun assertPasswordNotInPrefs(context: Context, secret: String) {
        listOf("tablics_prefs", SecureOAuthTokenStore.PREFS_NAME).forEach { name ->
            val allValues = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
            for ((k, v) in allValues) {
                assertFalse("Password leaked into $name[$k]", v?.toString()?.contains(secret) == true)
            }
        }
    }

    @Test
    fun passwordClearedAfterOAuthApprovedAndNotPersistedToDisk() {
        val context = ApplicationProvider.getApplicationContext<TablicsApplication>()
        val vm = createViewModel(fakeAuthClient { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(302)
                .message("Found")
                .header("Location", "$validRedirect?code=auth_code_98765432&state=state_pw_1")
                .body("".toResponseBody("text/plain".toMediaType()))
                .build()
        })

        val authReq = validRequest()
        vm.setEphemeralMcpPassword(testPassword)
        assertTrue(vm.hasEphemeralMcpPassword.value)
        assertPasswordNotInPrefs(context, testPassword)

        setConsentState(
            vm,
            OAuthConsentUiState(
                request = authReq,
                sessionId = "tbs_ok_1",
                csrfToken = "tbcsrf_ok_1",
                csrfFieldName = "csrf_token"
            )
        )

        var redirected: String? = null
        vm.approveOAuthConsent("CARD1", testPassword) { redirected = it }
        awaitMainUntil { redirected != null }

        assertEquals("$validRedirect?code=auth_code_98765432&state=state_pw_1", redirected)
        assertNull(vm.oauthConsentState.value)
        assertFalse(vm.hasEphemeralMcpPassword.value)
        assertPasswordNotInPrefs(context, testPassword)
    }

    @Test
    fun passwordClearedAfterOAuthDeniedAndDismissAndLeavingSettings() {
        val context = ApplicationProvider.getApplicationContext<TablicsApplication>()
        val vm = createViewModel(fakeAuthClient { req ->
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(302)
                .message("Found")
                .header("Location", "$validRedirect?error=access_denied&state=state_pw_1")
                .body("".toResponseBody("text/plain".toMediaType()))
                .build()
        })

        vm.setEphemeralMcpPassword(testPassword)
        setConsentState(
            vm,
            OAuthConsentUiState(
                request = validRequest(),
                sessionId = "tbs_deny_1",
                csrfToken = "tbcsrf_deny_1"
            )
        )
        var deniedUrl: String? = null
        vm.denyOAuthConsent { deniedUrl = it }
        awaitMainUntil { deniedUrl != null }
        assertFalse(vm.hasEphemeralMcpPassword.value)

        vm.setEphemeralMcpPassword(testPassword)
        vm.dismissOAuthConsent()
        assertFalse(vm.hasEphemeralMcpPassword.value)

        vm.selectTab(NavTab.SETTINGS)
        vm.setEphemeralMcpPassword(testPassword)
        assertTrue(vm.hasEphemeralMcpPassword.value)
        vm.selectTab(NavTab.TODAY)
        assertFalse(vm.hasEphemeralMcpPassword.value)
        assertPasswordNotInPrefs(context, testPassword)
    }

    @Test
    fun passwordRetainedOnHttp401RetryAndClearedOnInvalidSessionError() {
        val context = ApplicationProvider.getApplicationContext<TablicsApplication>()
        var calls = 0
        val vm = createViewModel(fakeAuthClient { req ->
            calls++
            if (calls == 1) {
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body(
                        """
                        <div class="err">Неверный пароль</div>
                        <input type="hidden" name="session" value="tbs_retry_1"/>
                        <input type="hidden" name="csrf_token" value="tbcsrf_rotated_2"/>
                        """.trimIndent().toResponseBody("text/html".toMediaType())
                    )
                    .build()
            } else {
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""<div class="err">OAuth-сессия истекла</div>""".toResponseBody("text/html".toMediaType()))
                    .build()
            }
        })

        vm.setEphemeralMcpPassword(testPassword)
        setConsentState(
            vm,
            OAuthConsentUiState(
                request = validRequest(),
                sessionId = "tbs_retry_1",
                csrfToken = "tbcsrf_init_1"
            )
        )

        vm.approveOAuthConsent("CARD1", testPassword) {}
        awaitMainUntil { vm.oauthConsentState.value?.isSubmitting == false && vm.oauthConsentState.value?.error != null }

        val after401 = vm.oauthConsentState.value!!
        assertEquals("tbcsrf_rotated_2", after401.csrfToken)
        assertFalse(after401.sessionRejected)
        assertTrue(vm.hasEphemeralMcpPassword.value)

        vm.approveOAuthConsent("CARD1", testPassword) {}
        awaitMainUntil { vm.oauthConsentState.value?.sessionRejected == true }

        assertFalse(vm.hasEphemeralMcpPassword.value)
        assertPasswordNotInPrefs(context, testPassword)
    }

    @Test
    fun approveOAuthConsentWithoutSessionIdOrCsrfDoesNotPostAndClearsPassword() {
        var networkCalls = 0
        val vm = createViewModel(fakeAuthClient {
            networkCalls++
            throw AssertionError("POST must not be sent without sessionId/csrfToken")
        })

        vm.setEphemeralMcpPassword(testPassword)
        setConsentState(
            vm,
            OAuthConsentUiState(
                request = validRequest(),
                sessionId = null,
                csrfToken = "tbcsrf_1"
            )
        )
        vm.approveOAuthConsent("CARD1", testPassword) {}
        assertEquals(0, networkCalls)
        assertTrue(vm.oauthConsentState.value?.sessionRejected == true)
        assertFalse(vm.hasEphemeralMcpPassword.value)
    }
}
