package br.com.fiocodex.app.data

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// Only a canonical Access login challenge can open the sign-in dialog.
// Never use a redirect URL or query from the response as the WebView entry point.
class AccessRequired(val origin: String, val teamHost: String) :
    Exception("Renove a sessão do Cloudflare Access.") {
    companion object {
        fun detect(source: HttpUrl, status: Int, location: String?): AccessRequired? {
            if (source.scheme != "https" || status !in listOf(302, 303, 307)) return null
            val target = location?.toHttpUrlOrNull() ?: return null
            if (target.scheme != "https" || target.port != 443 ||
                target.username.isNotEmpty() || target.password.isNotEmpty() ||
                !Regex("[a-z0-9][a-z0-9-]{0,62}[.]cloudflareaccess[.]com").matches(target.host) ||
                target.encodedPath != "/cdn-cgi/access/login/" + source.host) return null
            return AccessRequired(source.newBuilder().encodedPath("/").query(null).fragment(null)
                .build().toString().trimEnd('/'), target.host)
        }
    }
}

// WebView owns the cookie. OkHttp may only use the application's own session
// for a direct HTTPS request. Nothing from Set-Cookie is copied back to WebView.
class AccessCookieJar(
    private val readCookies: (String) -> String? = { CookieManager.getInstance().getCookie(it) }
) : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = Unit

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() ||
            url.password.isNotEmpty() || url.host.endsWith(".cloudflareaccess.com") ||
            !(url.encodedPath == "/health" || url.encodedPath.startsWith("/v1/"))) return emptyList()
        val raw = readCookies(url.toString()) ?: return emptyList()
        val value = raw.split(';').map { it.trim() }.singleOrNull {
            it.startsWith("CF_Authorization=")
        }?.substringAfter('=') ?: return emptyList()
        if (!Regex("[a-zA-Z0-9._=-]{1,16384}").matches(value)) return emptyList()
        return listOf(Cookie.Builder().name("CF_Authorization").value(value)
            .hostOnlyDomain(url.host).secure().httpOnly().path("/").build())
    }
}
