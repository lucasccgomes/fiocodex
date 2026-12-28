package br.com.fiocodex.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class EventsWebSocketClient(
    private val httpClient: OkHttpClient
) {
    private var activeSocket: WebSocket? = null

    fun connect(
        baseUrl: String,
        token: String,
        onConnected: () -> Unit,
        onEventReceived: () -> Unit,
        onUpdate: () -> Unit = {},
        onDisconnected: () -> Unit
    ) {
        disconnect()
        val wsUrl = toWebSocketUrl(baseUrl) ?: return
        val request = Request.Builder()
            .url("$wsUrl/v1/events")
            .header("Authorization", "Bearer $token")
            .build()

        activeSocket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    onConnected()
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (runCatching { org.json.JSONObject(text).optString("type") }.getOrNull() == "update") {
                        onUpdate()
                    } else onEventReceived()
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    onDisconnected()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    onDisconnected()
                }
            }
        )
    }

    fun disconnect() {
        activeSocket?.close(1000, "client_closed")
        activeSocket = null
    }

    companion object {
        fun toWebSocketUrl(baseUrl: String): String? {
            val trimmed = baseUrl.trim().trimEnd('/')
            return when {
                trimmed.startsWith("https://", ignoreCase = true) ->
                    "wss://" + trimmed.removePrefix("https://").removePrefix("HTTPS://")
                trimmed.startsWith("http://", ignoreCase = true) ->
                    "ws://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
                else -> null
            }
        }
    }
}
