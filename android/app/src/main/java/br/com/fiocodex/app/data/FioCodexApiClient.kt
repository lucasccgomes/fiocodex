package br.com.fiocodex.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class FioCodexApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val allowInsecureForTests: Boolean = false
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        require(trimmed.isNotBlank()) { "Informe a URL HTTPS do servidor." }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("URL do servidor inválida.")
        if (!allowInsecureForTests && !parsed.isHttps) {
            throw IllegalArgumentException("A URL do servidor deve usar HTTPS.")
        }
        require(parsed.username.isEmpty() && parsed.password.isEmpty() &&
            parsed.encodedPath == "/" && parsed.query == null && parsed.fragment == null) {
            "Use apenas a origem do servidor, sem credenciais, caminho ou parâmetros."
        }
        return parsed.toString().trimEnd('/')
    }

    fun extractHost(rawUrl: String): String? {
        return rawUrl.trim().trimEnd('/').toHttpUrlOrNull()?.host
    }

    fun parseQrPayload(rawText: String): PairingQrPayload? {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val payload = json.decodeFromString<PairingQrPayload>(trimmed)
            if (payload.url.isNotBlank() && payload.code.isNotBlank()) payload else null
        }.getOrNull()
    }

    suspend fun health(baseUrl: String): HealthResponse {
        val normalized = normalizeBaseUrl(baseUrl)
        val request = Request.Builder()
            .url("$normalized/health")
            .get()
            .header("Accept", "application/json")
            .build()
        val body = executeRequest(request, isSensitiveMutation = false)
        return json.decodeFromString(body)
    }

    suspend fun pair(baseUrl: String, code: String, deviceName: String = "Android"): PairResponse {
        val normalized = normalizeBaseUrl(baseUrl)
        val payload = json.encodeToString(PairRequest(code = code.trim(), name = deviceName.trim().ifBlank { "Android" }))
        val request = Request.Builder()
            .url("$normalized/v1/pair")
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()
        val body = executeRequest(request, isSensitiveMutation = false)
        return json.decodeFromString(body)
    }

    suspend fun fetchState(baseUrl: String, token: String): AppStateResponse {
        val normalized = normalizeBaseUrl(baseUrl)
        val request = Request.Builder()
            .url("$normalized/v1/state")
            .get()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        val body = executeRequest(request, isSensitiveMutation = false)
        return json.decodeFromString(body)
    }

    suspend fun createItem(baseUrl: String, token: String, payload: CreateItemRequest) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encoded = json.encodeToString(payload)
        val request = Request.Builder()
            .url("$normalized/v1/items")
            .post(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun organize(baseUrl: String, token: String, id: String, operation: String) {
        val request = Request.Builder()
            .url("${normalizeBaseUrl(baseUrl)}/v1/items/${encodePathSegment(id)}/notice/${encodePathSegment(operation)}")
            .post("{}".toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun sendMessage(baseUrl: String, token: String, itemId: String, messageBody: String) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encodedId = encodePathSegment(itemId)
        val encoded = json.encodeToString(CreateMessageRequest(body = messageBody.trim()))
        val request = Request.Builder()
            .url("$normalized/v1/items/$encodedId/messages")
            .post(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun submitDecision(
        baseUrl: String,
        token: String,
        itemId: String,
        decision: DecisionRequest
    ) {
        if (decision.decision == "revise" && decision.comment.isBlank()) {
            throw ApiException.ValidationError("Comentário obrigatório ao solicitar alteração.")
        }
        val normalized = normalizeBaseUrl(baseUrl)
        val encodedId = encodePathSegment(itemId)
        val encoded = json.encodeToString(decision)
        val request = Request.Builder()
            .url("$normalized/v1/items/$encodedId/decision")
            .post(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = true)
    }

    suspend fun createCategory(baseUrl: String, token: String, payload: CreateCategoryRequest) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encoded = json.encodeToString(payload)
        val request = Request.Builder()
            .url("$normalized/v1/categories")
            .post(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun updateCategory(
        baseUrl: String,
        token: String,
        categoryId: String,
        payload: UpdateCategoryRequest
    ) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encodedId = encodePathSegment(categoryId)
        val encoded = json.encodeToString(payload)
        val request = Request.Builder()
            .url("$normalized/v1/categories/$encodedId")
            .patch(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun revokeDevice(baseUrl: String, token: String, deviceId: String) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encodedId = encodePathSegment(deviceId)
        val request = Request.Builder()
            .url("$normalized/v1/devices/$encodedId")
            .delete()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    suspend fun setPaused(baseUrl: String, token: String, paused: Boolean) {
        val normalized = normalizeBaseUrl(baseUrl)
        val encoded = json.encodeToString(PauseRequest(paused = paused))
        val request = Request.Builder()
            .url("$normalized/v1/pause")
            .post(encoded.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()
        executeRequest(request, isSensitiveMutation = false)
    }

    fun getOkHttpClient(): OkHttpClient = httpClient

    private suspend fun executeRequest(
        request: Request,
        isSensitiveMutation: Boolean
    ): String = withContext(Dispatchers.IO) {
        try {
            httpClient.newCall(request).execute().use { response ->
                AccessRequired.detect(request.url, response.code, response.header("Location"))?.let { throw it }
                val rawBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    return@withContext rawBody
                }
                val detail = extractErrorDetail(rawBody)
                throw when (response.code) {
                    401 -> ApiException.Unauthorized(detail)
                    403 -> ApiException.Forbidden(detail)
                    409 -> ApiException.Conflict(detail)
                    422 -> ApiException.ValidationError(detail)
                    429 -> ApiException.RateLimited(detail)
                    else -> ApiException.ServerFailure(response.code, detail)
                }
            }
        } catch (ex: ApiException) {
            throw ex
        } catch (ex: IOException) {
            if (isSensitiveMutation) {
                throw ApiException.UncertainOutcome(
                    "Conexão perdida após enviar a decisão. Consulte o estado no servidor antes de repetir.",
                    ex
                )
            }
            throw ApiException.NetworkFailure("Falha de conexão com o servidor.", ex)
        }
    }

    private fun extractErrorDetail(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return runCatching {
            json.decodeFromString<ApiErrorEnvelope>(rawBody).detail.orEmpty()
        }.getOrDefault("")
    }

    private fun encodePathSegment(segment: String): String {
        return URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")
    }

    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .cookieJar(AccessCookieJar())
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build()
    }
}
