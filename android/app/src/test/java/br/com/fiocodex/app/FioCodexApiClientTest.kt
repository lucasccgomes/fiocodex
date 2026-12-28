package br.com.fiocodex.app

import br.com.fiocodex.app.data.ApiException
import br.com.fiocodex.app.data.DecisionRequest
import br.com.fiocodex.app.data.FioCodexApiClient
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class FioCodexApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: FioCodexApiClient

    @Test
    fun rejectsAmbiguousPairingOrigins() {
        val strict = FioCodexApiClient()
        listOf("https://a.example@b.example", "https://a.example/other",
            "https://a.example/?x=1", "https://a.example/#frag").forEach { url ->
            org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
                strict.normalizeBaseUrl(url)
            }
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = FioCodexApiClient(allowInsecureForTests = true)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun enforcesHttpsByDefault() {
        val strictClient = FioCodexApiClient(allowInsecureForTests = false)
        assertEquals("https://codex.local.example", strictClient.normalizeBaseUrl("https://codex.local.example/"))
        try {
            strictClient.normalizeBaseUrl("http://codex.local.example")
            fail("Expected IllegalArgumentException for non-HTTPS URL")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("HTTPS"))
        }
    }

    @Test
    fun parsesQrPayloadAndExtractsHost() {
        val payload = client.parseQrPayload("""{"url":"https://codex.local.example/","code":"482-917"}""")
        assertNotNull(payload)
        assertEquals("https://codex.local.example/", payload?.url)
        assertEquals("482-917", payload?.code)
        assertEquals("codex.local.example", client.extractHost(payload!!.url))
    }

    @Test
    fun sendsBearerHeaderAndParsesState() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "items": [
                        {
                          "id": "it-1",
                          "category": "LinkedIn",
                          "subcategory": "Syncra Web",
                          "title": "Post teste",
                          "body": "Corpo",
                          "action": "publish",
                          "status": "pending",
                          "version": 2,
                          "digest": "abc12345"
                        }
                      ],
                      "categories": [],
                      "devices": [],
                      "models": [{"name": "Codex", "status": "active"}],
                      "events": [],
                      "messages": [],
                      "server": {"paused": false, "services": ["codex-daemon"]}
                    }
                    """.trimIndent()
                )
        )

        val baseUrl = server.url("").toString().trimEnd('/')
        val state = client.fetchState(baseUrl, "secret-token-value")
        val recorded = server.takeRequest()

        assertEquals("Bearer secret-token-value", recorded.getHeader("Authorization"))
        assertEquals("/v1/state", recorded.path)
        assertEquals(1, state.items.size)
        assertEquals(2, state.items.first().version)
        assertEquals(null, state.models.first().quotaPercent)
    }

    @Test
    fun maps409ConflictAnd401Unauthorized() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"detail":"Versão desatualizada"}"""))
        try {
            client.submitDecision(
                baseUrl = baseUrl,
                token = "tok",
                itemId = "it-1",
                decision = DecisionRequest(1, "hash", "approve", "", "req-1", true)
            )
            fail("Expected Conflict")
        } catch (ex: ApiException.Conflict) {
            assertEquals(409, ex.httpCode)
            assertEquals("Versão desatualizada", ex.message)
        }

        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"detail":"Token revogado"}"""))
        try {
            client.fetchState(baseUrl, "tok")
            fail("Expected Unauthorized")
        } catch (ex: ApiException.Unauthorized) {
            assertEquals(401, ex.httpCode)
            assertEquals("Token revogado", ex.message)
        }
    }

    @Test
    fun lostResponseOnDecisionThrowsUncertainOutcome() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        try {
            client.submitDecision(
                baseUrl = baseUrl,
                token = "tok",
                itemId = "it-1",
                decision = DecisionRequest(1, "hash", "approve", "", "req-2", true)
            )
            fail("Expected UncertainOutcome")
        } catch (ex: ApiException.UncertainOutcome) {
            assertTrue(ex.message.contains("Consulte o estado"))
        }
    }
}
