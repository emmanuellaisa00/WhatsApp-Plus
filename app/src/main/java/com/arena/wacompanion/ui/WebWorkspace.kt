package com.arena.wacompanion.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import java.util.Locale

private const val WHATSAPP_WEB = "https://web.whatsapp.com/"
private const val DESKTOP_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

/** The companion never implements either flow; it only explains the official page's choices. */
private enum class LinkMethod { QR_CODE, PHONE_NUMBER }

/**
 * Hosts the unmodified official WhatsApp Web page. It has no JavaScript bridge, injects no scripts,
 * declines invalid TLS certificates, and sends non-WhatsApp top-level navigation to the browser.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebWorkspace(
    reloadNonce: Int,
    onWebVisited: () -> Unit,
    onSynced: () -> Unit,
    viewModel: WebViewViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLinkHelp by rememberSaveable { mutableStateOf(true) }
    var linkMethod by rememberSaveable { mutableStateOf(LinkMethod.QR_CODE) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingWebPermission by remember { mutableStateOf<PermissionRequest?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        fileCallback?.onReceiveValue(uris.toTypedArray())
        fileCallback = null
    }
    val runtimePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        pendingWebPermission?.let { request ->
            val resources = request.resources.filter { resource ->
                when (resource) {
                    PermissionRequest.RESOURCE_VIDEO_CAPTURE -> grants[Manifest.permission.CAMERA] == true
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE -> grants[Manifest.permission.RECORD_AUDIO] == true
                    else -> false
                }
            }.toTypedArray()
            if (resources.isNotEmpty() && isOfficialWhatsAppUrl(request.origin.toString())) request.grant(resources) else request.deny()
        }
        pendingWebPermission = null
        pendingGeoCallback?.invoke(
            pendingGeoOrigin,
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true,
            false
        )
        pendingGeoCallback = null
        pendingGeoOrigin = null
    }

    LaunchedEffect(reloadNonce) { if (reloadNonce > 0) webView?.reload() }
    DisposableEffect(Unit) {
        onDispose {
            fileCallback?.onReceiveValue(null)
            webView?.destroy()
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { appContext ->
                WebView(appContext).also { view ->
                    webView = view
                    configureWebView(view)
                    view.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val target = request.url.toString()
                            if (isOfficialWhatsAppUrl(target)) return false
                            openExternalUrl(context, request.url)
                            return true
                        }
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            loading = true
                            errorMessage = null
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            loading = false
                            onWebVisited()
                            onSynced()
                        }
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) {
                                loading = false
                                errorMessage = "Couldn’t reach WhatsApp Web. Check your connection and try again."
                            }
                        }
                        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                            handler.cancel() // Never allow bypass of TLS errors for a messaging session.
                            loading = false
                            errorMessage = "A secure connection could not be established. For your safety, this page was not opened."
                        }
                    }
                    view.webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            view: WebView,
                            callback: ValueCallback<Array<Uri>>,
                            params: WebChromeClient.FileChooserParams
                        ): Boolean {
                            fileCallback?.onReceiveValue(null)
                            fileCallback = callback
                            val types = params.acceptTypes.filter { it.isNotBlank() }.toTypedArray()
                            filePicker.launch(if (types.isEmpty()) arrayOf("*/*") else types)
                            return true
                        }
                        override fun onPermissionRequest(request: PermissionRequest) {
                            if (!isOfficialWhatsAppUrl(request.origin.toString())) {
                                request.deny()
                                return
                            }
                            val permissions = request.resources.flatMap { resource ->
                                when (resource) {
                                    PermissionRequest.RESOURCE_VIDEO_CAPTURE -> listOf(Manifest.permission.CAMERA)
                                    PermissionRequest.RESOURCE_AUDIO_CAPTURE -> listOf(Manifest.permission.RECORD_AUDIO)
                                    else -> emptyList()
                                }
                            }.toTypedArray()
                            if (permissions.isEmpty()) {
                                request.deny()
                                return
                            }
                            val missing = permissions.filter {
                                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                            }
                            if (missing.isEmpty()) request.grant(request.resources)
                            else {
                                pendingWebPermission = request
                                runtimePermissions.launch(missing.toTypedArray())
                            }
                        }
                        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                            if (!isOfficialWhatsAppUrl(origin)) {
                                callback.invoke(origin, false, false)
                                return
                            }
                            val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            val allowed = permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
                            if (allowed) callback.invoke(origin, true, false)
                            else {
                                pendingGeoCallback = callback
                                pendingGeoOrigin = origin
                                runtimePermissions.launch(permissions)
                            }
                        }
                    }
                    view.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                        if (URLUtil.isValidUrl(url) && isOfficialWhatsAppUrl(url)) {
                            viewModel.enqueueDownload(url, userAgent, contentDisposition, mimeType, CookieManager.getInstance().getCookie(url))
                        } else {
                            openExternalUrl(context, Uri.parse(url))
                        }
                    }
                    view.loadUrl(WHATSAPP_WEB)
                }
            },
            update = { webView = it }
        )
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        if (showLinkHelp) {
            LinkGuide(
                method = linkMethod,
                onMethodSelected = { linkMethod = it },
                modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp, vertical = 12.dp),
                onDismiss = { showLinkHelp = false }
            )
        }
        errorMessage?.let { message ->
            ErrorOverlay(
                message = message,
                onRetry = { errorMessage = null; loading = true; webView?.loadUrl(WHATSAPP_WEB) },
                onBrowser = { openExternalUrl(context, Uri.parse(WHATSAPP_WEB)) }
            )
        }
    }
}

@Composable
private fun LinkGuide(
    method: LinkMethod,
    onMethodSelected: (LinkMethod) -> Unit,
    modifier: Modifier,
    onDismiss: () -> Unit
) = Card(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
) {
    Column(Modifier.fillMaxWidth().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (method == LinkMethod.QR_CODE) Icons.Outlined.QrCodeScanner else Icons.Outlined.Dialpad,
                null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Text("Link an official WhatsApp Web session", Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Hide linking instructions") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = method == LinkMethod.QR_CODE,
                onClick = { onMethodSelected(LinkMethod.QR_CODE) },
                label = { Text("Scan QR") },
                leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, null) }
            )
            FilterChip(
                selected = method == LinkMethod.PHONE_NUMBER,
                onClick = { onMethodSelected(LinkMethod.PHONE_NUMBER) },
                label = { Text("Phone number") },
                leadingIcon = { Icon(Icons.Outlined.Dialpad, null) }
            )
        }
        Spacer(Modifier.height(8.dp))
        val instructions = when (method) {
            LinkMethod.QR_CODE -> "The official page below shows the QR code. On your primary phone, open WhatsApp → Linked devices → Link a device, then scan that code."
            LinkMethod.PHONE_NUMBER -> "On the official page below, select “Link with phone number” below the QR code. Choose your country and enter the number registered to your primary WhatsApp account. WhatsApp will show an 8-character code on this page; approve the linking prompt or use Linked devices → Link a device → Link with phone number on your primary phone, then enter that code there."
        }
        Text(instructions, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "This companion never asks for, stores, sends, or verifies your phone number or linking code. Both paths are completed only by WhatsApp’s official web page and your primary WhatsApp app.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorOverlay(message: String, onRetry: () -> Unit, onBrowser: () -> Unit) = Box(
    Modifier.fillMaxSize(), contentAlignment = Alignment.Center
) {
    Card(Modifier.padding(24.dp), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.ErrorOutline, null, Modifier.height(38.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Text("Connection problem", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onBrowser) {
                    Icon(Icons.Outlined.OpenInBrowser, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Browser")
                }
                Button(onClick = onRetry) {
                    Icon(Icons.Outlined.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Retry")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configureWebView(view: WebView) = with(view.settings) {
    javaScriptEnabled = true // Required by the official web client.
    domStorageEnabled = true
    databaseEnabled = false
    userAgentString = DESKTOP_USER_AGENT
    mediaPlaybackRequiresUserGesture = true
    allowFileAccess = false
    allowContentAccess = true // Only Android's picker can supply a content URI.
    setSupportMultipleWindows(false)
    javaScriptCanOpenWindowsAutomatically = false
    cacheMode = WebSettings.LOAD_DEFAULT
    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)
}

private fun isOfficialWhatsAppUrl(value: String): Boolean = runCatching {
    val uri = Uri.parse(value)
    val host = uri.host?.lowercase(Locale.ROOT) ?: return false
    uri.scheme == "https" && (host == "whatsapp.com" || host.endsWith(".whatsapp.com") || host.endsWith(".whatsapp.net"))
}.getOrDefault(false)

private fun openExternalUrl(context: Context, uri: Uri) {
    if (uri.scheme != "https") return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

/** Clears only this WebView profile's local state; it cannot affect WhatsApp installed on the phone. */
fun clearOfficialWebSession(context: Context, onCleared: () -> Unit) {
    CookieManager.getInstance().removeAllCookies {
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        // HTTP cache, form state, and history are separate from cookies and WebStorage.
        WebView(context.applicationContext).apply {
            clearCache(true)
            clearHistory()
            clearFormData()
            destroy()
        }
        onCleared()
    }
}
