package br.com.fiocodex.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.security.MessageDigest

private val imageClient by lazy { FioCodexApiClient.defaultHttpClient() }

internal fun matchesImage(bytes: ByteArray, digest: String): Boolean =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
        "%02x".format(it)
    } == digest

internal suspend fun loadPrivateImage(context: Context, ref: String) = withContext(Dispatchers.IO) {
    val digest = ref.removePrefix("fio:sha256:")
    require(digest.matches(Regex("[0-9a-f]{64}")))
    val session = requireNotNull(SecureSessionStore(context).loadSession())
    val base = FioCodexApiClient(imageClient).normalizeBaseUrl(session.serverUrl)
    val request = Request.Builder().url("$base/v1/images/$digest")
        .header("Authorization", "Bearer ${session.token}").build()
    imageClient.newCall(request).execute().use { response ->
        check(response.code == 200)
        val body = requireNotNull(response.body)
        check(body.contentLength() in 1L..8388608L)
        body.bytes().also { check(matchesImage(it, digest)) }
    }
}
