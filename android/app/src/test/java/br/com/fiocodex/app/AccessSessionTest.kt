package br.com.fiocodex.app

import br.com.fiocodex.app.data.AccessRequired
import br.com.fiocodex.app.data.AccessCookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Test
import org.junit.Assert.*

class AccessSessionTest {
    private val source = "https://app.example.org/v1/items".toHttpUrl()
    private val team = "teste.cloudflareaccess.com"
    private val login = "https://$team/cdn-cgi/access/login/app.example.org"

    @Test fun recognizesAccessWithoutKeepingQuery() {
        val challenge = AccessRequired.detect(source,302,"$login?example=1")!!
        assertEquals("https://app.example.org", challenge.origin)
        assertEquals(team, challenge.teamHost)
    }

    @Test fun rejectsForeignLoginTargets() {
        listOf(login.replace("https:", "http:"), login.replace(team,"$team.invalid"),
            login.replace(team,"evil@$team"),login.replace(team,"$team:8080"),
            login.replace("app.example.org","other.example.org"), "//example.org").forEach {
            assertNull(AccessRequired.detect(source,302,it))
        }
        assertNull(AccessRequired.detect(source,401,login))
    }

    @Test fun usesOnlyTheAccessCookieOverHttps() {
        val jar = AccessCookieJar { if (it.startsWith("https://app.example.org/")) "other=test; CF_Authorization=fixture" else null }
        val cookie = jar.loadForRequest(source).single()
        assertEquals("CF_Authorization",cookie.name)
        assertTrue(cookie.secure && cookie.hostOnly && cookie.httpOnly)
        assertTrue(jar.loadForRequest("https://other.example.org/v1/state".toHttpUrl()).isEmpty())
        assertTrue(jar.loadForRequest("http://app.example.org/v1/state".toHttpUrl()).isEmpty())
        assertTrue(jar.loadForRequest("https://app.example.org/not-api".toHttpUrl()).isEmpty())
    }

    @Test fun rejectsAmbiguousSession() {
        val jar = AccessCookieJar { "CF_Authorization=fixture; CF_Authorization=second" }
        assertTrue(jar.loadForRequest(source).isEmpty())
    }
}
