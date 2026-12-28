package br.com.fiocodex.app.security

import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.theme.FioTheme
import java.io.ByteArrayInputStream
import java.util.Locale

@Composable
fun AccessLogin(
    origin: String,
    teamHost: String,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = FioTheme.palette
    val currentOnSuccess by rememberUpdatedState(onSuccess)
    val currentOnCancel by rememberUpdatedState(onCancel)

    val validatedOrigin = remember(origin) { parseValidatedOrigin(origin) }
    val validatedTeamHost = remember(teamHost) { normalizeExactHost(teamHost) }

    var isLoading by remember { mutableStateOf(true) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { view ->
                view.stopLoading()
                view.loadUrl("about:blank")
                view.clearHistory()
                view.clearCache(true)
                view.removeAllViews()
                view.destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = { currentOnCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(min = 320.dp, max = 680.dp),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verificação Cloudflare Access",
                            color = palette.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = validatedOrigin?.host ?: "Origem inválida",
                            color = palette.textSec,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FioButton(
                        text = "Cancelar",
                        onClick = { currentOnCancel() },
                        style = FioButtonStyle.SECONDARY
                    )
                }

                if (validatedOrigin == null || validatedTeamHost == null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Origem HTTPS ou hostname de equipe inválido. Acesso bloqueado.",
                            color = palette.err,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    if (isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.primary,
                            trackColor = palette.subtle
                        )
                    }

                    statusError?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.errBg,
                            border = BorderStroke(1.dp, palette.errBorder)
                        ) {
                            Text(
                                text = message,
                                color = palette.err,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    val healthUrl = remember(validatedOrigin) {
                        buildOriginHealthUrl(validatedOrigin)
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.canvas,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                WebView(context).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    configureIsolatedSettings(settings)

                                    val cookieManager = CookieManager.getInstance()
                                    cookieManager.setAcceptCookie(true)
                                    cookieManager.setAcceptThirdPartyCookies(this, false)

                                    var completed = false
                                    var healthRequestFailed = false

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onCreateWindow(
                                            view: WebView?,
                                            isDialog: Boolean,
                                            isUserGesture: Boolean,
                                            resultMsg: Message?
                                        ): Boolean = false

                                        override fun onShowFileChooser(
                                            webView: WebView?,
                                            filePathCallback: ValueCallback<Array<Uri>>?,
                                            fileChooserParams: FileChooserParams?
                                        ): Boolean {
                                            filePathCallback?.onReceiveValue(null)
                                            return true
                                        }

                                        override fun onGeolocationPermissionsShowPrompt(
                                            origin: String?,
                                            callback: GeolocationPermissions.Callback?
                                        ) {
                                            callback?.invoke(origin, false, false)
                                        }

                                        override fun onPermissionRequest(request: PermissionRequest?) {
                                            request?.deny()
                                        }

                                        override fun onJsAlert(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: JsResult?
                                        ): Boolean {
                                            result?.cancel()
                                            return true
                                        }

                                        override fun onJsConfirm(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: JsResult?
                                        ): Boolean {
                                            result?.cancel()
                                            return true
                                        }

                                        override fun onJsPrompt(
                                            view: WebView?,
                                            url: String?,
                                            message: String?,
                                            defaultValue: String?,
                                            result: JsPromptResult?
                                        ): Boolean {
                                            result?.cancel()
                                            return true
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView,
                                            request: WebResourceRequest
                                        ): Boolean {
                                            val uri = request.url
                                            if (!isAllowedNavigationUri(uri, validatedOrigin, validatedTeamHost)) {
                                                statusError = "Navegação bloqueada fora da origem HTTPS ou do domínio de equipe."
                                                return true
                                            }
                                            statusError = null
                                            return false
                                        }

                                        override fun shouldInterceptRequest(
                                            view: WebView,
                                            request: WebResourceRequest
                                        ): WebResourceResponse? {
                                            val uri = request.url
                                            val scheme = uri.scheme?.lowercase(Locale.US)
                                            if (scheme != "https") {
                                                return forbiddenResponse()
                                            }
                                            if (request.isForMainFrame &&
                                                !isAllowedNavigationUri(uri, validatedOrigin, validatedTeamHost)
                                            ) {
                                                return forbiddenResponse()
                                            }
                                            return null
                                        }

                                        override fun onPageStarted(
                                            view: WebView,
                                            url: String?,
                                            favicon: Bitmap?
                                        ) {
                                            isLoading = true
                                            val uri = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                            if (uri != null && !isAllowedNavigationUri(uri, validatedOrigin, validatedTeamHost)) {
                                                view.stopLoading()
                                                statusError = "Domínio não autorizado bloqueado."
                                                return
                                            }
                                            if (uri != null && isOriginHealthUri(uri, validatedOrigin)) {
                                                healthRequestFailed = false
                                            }
                                        }

                                        override fun onReceivedHttpError(
                                            view: WebView,
                                            request: WebResourceRequest,
                                            errorResponse: WebResourceResponse
                                        ) {
                                            if (request.isForMainFrame &&
                                                isOriginHealthUri(request.url, validatedOrigin)
                                            ) {
                                                healthRequestFailed = true
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView,
                                            request: WebResourceRequest,
                                            error: WebResourceError
                                        ) {
                                            if (request.isForMainFrame) {
                                                if (isOriginHealthUri(request.url, validatedOrigin)) {
                                                    healthRequestFailed = true
                                                }
                                                isLoading = false
                                                statusError = "Falha ao carregar a página de verificação."
                                            }
                                        }

                                        override fun onReceivedSslError(
                                            view: WebView,
                                            handler: SslErrorHandler,
                                            error: SslError
                                        ) {
                                            handler.cancel()
                                            healthRequestFailed = true
                                            isLoading = false
                                            statusError = "Certificado TLS inválido. Conexão encerrada."
                                        }

                                        override fun onPageFinished(view: WebView, url: String?) {
                                            isLoading = false
                                            if (completed || url.isNullOrBlank()) return
                                            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
                                            if (!isOriginHealthUri(uri, validatedOrigin) || healthRequestFailed) {
                                                return
                                            }
                                            cookieManager.flush()
                                            if (hasCfAuthorizationCookie(cookieManager, healthUrl)) {
                                                completed = true
                                                currentOnSuccess()
                                            }
                                        }
                                    }

                                    webViewRef = this
                                    loadUrl(healthUrl)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun configureIsolatedSettings(settings: WebSettings) {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.allowFileAccessFromFileURLs = false
    settings.allowUniversalAccessFromFileURLs = false
    settings.setSupportMultipleWindows(false)
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.cacheMode = WebSettings.LOAD_NO_CACHE
    settings.saveFormData = false
    settings.databaseEnabled = false
    settings.setGeolocationEnabled(false)
    settings.safeBrowsingEnabled = true
}

private fun parseValidatedOrigin(rawOrigin: String): Uri? {
    val trimmed = rawOrigin.trim().trimEnd('/')
    if (trimmed.isBlank()) return null
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true)) return null
    val host = normalizeExactHost(uri.host.orEmpty()) ?: return null
    if (!uri.userInfo.isNullOrEmpty()) return null
    if (!uri.path.isNullOrEmpty() && uri.path != "/") return null
    if (!uri.query.isNullOrEmpty() || !uri.fragment.isNullOrEmpty()) return null
    val port = uri.port
    return Uri.Builder()
        .scheme("https")
        .encodedAuthority(if (port in 1..65535 && port != 443) "$host:$port" else host)
        .build()
}

private fun normalizeExactHost(rawHost: String): String? {
    val host = rawHost.trim().lowercase(Locale.US)
    if (host.isBlank()) return null
    if (host.contains("://") || host.contains("/") || host.contains("?") ||
        host.contains("#") || host.contains("@") || host.contains("*") ||
        host.any { it.isWhitespace() }
    ) {
        return null
    }
    return host
}

private fun buildOriginHealthUrl(validatedOrigin: Uri): String {
    return validatedOrigin.buildUpon()
        .path("/health")
        .build()
        .toString()
}

private fun isAllowedNavigationUri(
    uri: Uri,
    validatedOrigin: Uri,
    validatedTeamHost: String
): Boolean {
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    if (!uri.userInfo.isNullOrEmpty()) return false
    val host = uri.host?.lowercase(Locale.US) ?: return false
    val originHost = validatedOrigin.host?.lowercase(Locale.US) ?: return false
    val originPort = effectiveHttpsPort(validatedOrigin.port)
    val requestPort = effectiveHttpsPort(uri.port)

    if (host == originHost && requestPort == originPort) {
        return true
    }
    return host == validatedTeamHost && requestPort == 443
}

private fun isOriginHealthUri(uri: Uri, validatedOrigin: Uri): Boolean {
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase(Locale.US) ?: return false
    val originHost = validatedOrigin.host?.lowercase(Locale.US) ?: return false
    if (host != originHost) return false
    if (effectiveHttpsPort(uri.port) != effectiveHttpsPort(validatedOrigin.port)) return false
    return uri.path == "/health"
}

private fun effectiveHttpsPort(port: Int): Int = if (port == -1) 443 else port

private fun hasCfAuthorizationCookie(cookieManager: CookieManager, url: String): Boolean {
    val rawCookies = cookieManager.getCookie(url) ?: return false
    return rawCookies.split(';').any { entry ->
        val parts = entry.trim().split('=', limit = 2)
        parts.size == 2 && parts[0].trim() == "CF_Authorization" && parts[1].trim().isNotEmpty()
    }
}

private fun forbiddenResponse(): WebResourceResponse {
    return WebResourceResponse(
        "text/plain",
        "utf-8",
        403,
        "Forbidden",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )
}
