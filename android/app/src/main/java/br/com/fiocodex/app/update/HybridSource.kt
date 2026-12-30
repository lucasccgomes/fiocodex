package br.com.fiocodex.app.update

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal class HybridSource(
    baseUrl: String,
    token: String,
    client: OkHttpClient
) {
    private val origin: HttpUrl = validateOrigin(baseUrl)
    private val bearerToken: String = validateToken(token)
    private val httpClient: OkHttpClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    internal fun address(path: String): HttpUrl {
        val validatedPath = validatePath(path)
        val targetUrl = origin.newBuilder()
            .encodedPath(validatedPath)
            .query(null)
            .fragment(null)
            .build()

        if (!targetUrl.isHttps ||
            targetUrl.host != origin.host ||
            targetUrl.port != REQUIRED_PORT ||
            targetUrl.encodedQuery != null ||
            targetUrl.encodedFragment != null ||
            targetUrl.encodedUsername.isNotEmpty() ||
            targetUrl.encodedPassword.isNotEmpty()
        ) {
            throw SecurityException("Destino de atualização inválido.")
        }

        return targetUrl
    }

    fun open(path: String): Response {
        val targetUrl = address(path)
        val accept = if (path == LATEST_PATH) {
            "application/json"
        } else {
            "application/octet-stream"
        }

        val request = Request.Builder()
            .url(targetUrl)
            .get()
            .header("Authorization", "Bearer $bearerToken")
            .header("Accept", accept)
            .build()

        val response = httpClient.newCall(request).execute()
        if (response.isRedirect || response.code in 300..399) {
            response.close()
            throw SecurityException("Redirecionamento não permitido na fonte autenticada.")
        }
        return response
    }

    override fun toString(): String = "HybridSource(origin=${origin.host})"

    companion object {
        private const val REQUIRED_PORT = 443
        private const val LATEST_PATH = "/v1/updates/latest"
        private val APK_PATH_REGEX = Regex("^/v1/updates/v\\d+\\.\\d+\\.\\d+\\.apk$")

        private fun validateOrigin(rawBaseUrl: String): HttpUrl {
            val trimmed = rawBaseUrl.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = true)) {
                throw IllegalArgumentException("A origem deve usar HTTPS.")
            }
            val afterScheme = trimmed.substring("https://".length)
            if (afterScheme.isEmpty() ||
                afterScheme.contains('/') ||
                afterScheme.contains('?') ||
                afterScheme.contains('#') ||
                afterScheme.contains('@')
            ) {
                throw IllegalArgumentException("A origem não pode conter caminho, credenciais, query ou fragmento.")
            }

            val parsed = trimmed.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("URL de origem inválida.")

            if (!parsed.isHttps ||
                parsed.host.isBlank() ||
                parsed.port != REQUIRED_PORT ||
                parsed.encodedPath != "/" ||
                parsed.encodedQuery != null ||
                parsed.encodedFragment != null ||
                parsed.encodedUsername.isNotEmpty() ||
                parsed.encodedPassword.isNotEmpty()
            ) {
                throw IllegalArgumentException("Origem HTTPS inválida para atualizações.")
            }
            return parsed
        }

        private fun validateToken(rawToken: String): String {
            val trimmed = rawToken.trim()
            if (trimmed.isEmpty() || trimmed.any { it.code < 0x21 || it.code == 0x7F }) {
                throw IllegalArgumentException("Token inválido.")
            }
            return trimmed
        }

        private fun validatePath(rawPath: String): String {
            if (rawPath == LATEST_PATH || APK_PATH_REGEX.matches(rawPath)) {
                return rawPath
            }
            throw IllegalArgumentException("Caminho de atualização não permitido.")
        }
    }
}
