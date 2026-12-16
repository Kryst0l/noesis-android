package com.noesis.app.feature.chess

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

/**
 * Lightweight zero-dependency O(1) Domain Ad & Tracker Blocker (uBlock-style network filter)
 * for the built-in NOESIS Chess / Web Browser tab.
 */
object WebAdBlocker {
    private val blockedSuffixes = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "google-analytics.com",
        "googletagmanager.com",
        "an.yandex.ru",
        "mc.yandex.ru",
        "yastatic.net/pcode",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "adsrvr.org",
        "moatads.com",
        "popads.net",
        "popcash.net",
        "adnxs.com",
        "rubiconproject.com",
        "openx.net",
        "scorecardresearch.com",
        "amazon-adsystem.com",
        "ads.yahoo.com",
        "adcolony.com",
        "applovin.com",
        "unityads.unity3d.com",
        "mgid.com",
        "propellerads.com",
        "exoclick.com",
        "adsterra.com",
        "hotjar.com",
        "mixpanel.com",
        "amplitude.com",
        "connect.facebook.net",
        "ads-twitter.com",
        "analytics.tiktok.com",
        "top-fwz1.mail.ru",
        "counter.yadro.ru"
    )

    fun shouldBlockHost(host: String?): Boolean {
        val h = host?.trim()?.lowercase()?.removePrefix("www.") ?: return false
        if (h.isEmpty()) return false
        if (h in blockedSuffixes) return true
        return blockedSuffixes.any { suffix -> h.endsWith(".$suffix") }
    }

    fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
}

/**
 * Process-safe reusable WebView cache (0ms tab switch) with optional built-in AdBlocker.
 */
private object ChessWebViewHolder {
    private var cached: WebView? = null
    private var cachedMode: String = ""

    @Volatile
    var adBlockEnabled: Boolean = true

    @SuppressLint("SetJavaScriptEnabled")
    fun obtain(
        context: Context,
        mode: String,
        initialUrl: String,
        onProgress: (Int) -> Unit,
        onUrlChanged: (String, String) -> Unit,
        onCanGoBackChanged: (Boolean) -> Unit
    ): WebView {
        val existing = cached
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            attachClients(existing, onProgress, onUrlChanged, onCanGoBackChanged)
            if (cachedMode != mode) {
                cachedMode = mode
                existing.loadUrl(initialUrl)
            }
            onCanGoBackChanged(existing.canGoBack())
            return existing
        }

        val wv = WebView(context.applicationContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isHorizontalScrollBarEnabled = false
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            this.settings.javaScriptEnabled = true
            this.settings.domStorageEnabled = true
            this.settings.databaseEnabled = true
            this.settings.cacheMode = WebSettings.LOAD_DEFAULT
            // True 1:1 mobile viewport width so Lichess & websites never shift sideways!
            this.settings.useWideViewPort = false
            this.settings.loadWithOverviewMode = false
            this.settings.textZoom = 100
            this.settings.setSupportZoom(false)
            this.settings.builtInZoomControls = false
            this.settings.displayZoomControls = false
            attachClients(this, onProgress, onUrlChanged, onCanGoBackChanged)
            loadUrl(initialUrl)
        }
        cached = wv
        cachedMode = mode
        return wv
    }

    private fun attachClients(
        wv: WebView,
        onProgress: (Int) -> Unit,
        onUrlChanged: (String, String) -> Unit,
        onCanGoBackChanged: (Boolean) -> Unit
    ) {
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) = onProgress(newProgress)
            override fun onReceivedTitle(view: WebView?, title: String?) {
                val u = view?.url.orEmpty()
                if (!title.isNullOrBlank() && u.startsWith("http")) onUrlChanged(u, title)
            }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                if (adBlockEnabled && WebAdBlocker.shouldBlockHost(request?.url?.host)) {
                    return WebAdBlocker.emptyBlockedResponse()
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                onCanGoBackChanged(view?.canGoBack() == true)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                onCanGoBackChanged(view?.canGoBack() == true)
                if (!url.isNullOrBlank() && url.startsWith("http")) {
                    onUrlChanged(url, view?.title?.takeIf { it.isNotBlank() } ?: "Web")
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onCanGoBackChanged(view?.canGoBack() == true)
                if (!url.isNullOrBlank() && url.startsWith("http")) {
                    onUrlChanged(url, view?.title?.takeIf { it.isNotBlank() } ?: "Web")
                }
            }
        }
    }
}

/**
 * Dual-Mode Instant-Resume Mobile WebView:
 * - `webTabMode == "chess"`: Lichess / Listudy quick courses + slide memory
 * - `webTabMode == "browser"`: Clean standalone focus browser with URL bar + page memory
 * - Built-in toggleable Ad & Tracker Blocker (`WebAdBlocker`)
 */
@Composable
fun ChessWebScreen(
    repository: CognitiveRepository,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val lifecycleOwner = LocalLifecycleOwner.current
    val isBrowserOnly = settings.webTabMode == "browser"
    ChessWebViewHolder.adBlockEnabled = settings.webAdBlockEnabled

    // Log active chess training minutes to the Calendar while Chess tab is visible & resumed
    LaunchedEffect(isBrowserOnly, lifecycleOwner) {
        if (!isBrowserOnly) {
            while (true) {
                delay(60_000L)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    val today = settings.todayDate()
                    repository.addDailyChessMinutes(today.toString(), 1)
                    repository.prefs.touchDisciplineStreak(today)
                }
            }
        }
    }

    val quickCourses = remember(isRu) {
        if (isRu) listOf(
            "Основы" to "https://lichess.org/learn",
            "Практика" to "https://lichess.org/practice",
            "Задачи" to "https://lichess.org/training",
            "Дебюты" to "https://listudy.org/en/studies"
        ) else listOf(
            "Basics" to "https://lichess.org/learn",
            "Practice" to "https://lichess.org/practice",
            "Puzzles" to "https://lichess.org/training",
            "Openings" to "https://listudy.org/en/studies"
        )
    }

    val initialUrl = remember(isBrowserOnly) {
        val latest = GatekeeperRuntimeCache.latestSettings
        if (isBrowserOnly) latest.lastBrowserUrl.ifBlank { "https://en.wikipedia.org" }
        else latest.lastChessUrl.ifBlank { "https://lichess.org/learn" }
    }
    var currentUrl by remember(isBrowserOnly) { mutableStateOf(initialUrl) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember(isBrowserOnly) { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }

    // System Back gesture / hardware Back button navigates inside the website first (never exits app while WebView has history)
    BackHandler(enabled = canGoBack) {
        val wv = webView
        if (wv != null && wv.canGoBack()) {
            haptics.tick()
            wv.goBack()
            canGoBack = wv.canGoBack()
        } else {
            canGoBack = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(colors.surface1)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val wv = webView
                    if (wv != null && wv.canGoBack()) {
                        haptics.tick()
                        wv.goBack()
                        canGoBack = wv.canGoBack()
                    }
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = if (canGoBack) colors.textPrimary else colors.textTertiary,
                    modifier = Modifier.size(19.dp)
                )
            }

            if (isBrowserOnly) {
                val hostLabel = remember(currentUrl) {
                    runCatching { Uri.parse(currentUrl).host?.removePrefix("www.") }.getOrNull().orEmpty().ifBlank { currentUrl }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
                        .clickable { haptics.tick(); showCustomUrlDialog = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.webAdBlockEnabled) {
                        Icon(Icons.Rounded.Shield, contentDescription = "AdBlock", tint = colors.accentChess, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = hostLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickCourses.forEach { (label, url) ->
                        val active = currentUrl.startsWith(url)
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                                .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(8.dp))
                                .clickable { haptics.tick(); currentUrl = url; webView?.loadUrl(url) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) colors.accentStrategy else colors.textSecondary, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
                            .clickable { haptics.tick(); showCustomUrlDialog = true }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isRu) "Свой URL" else "URL", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                    }
                }
            }

            IconButton(
                onClick = { webView?.reload() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = colors.accentStrategy,
                trackColor = colors.surface2,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        } else {
            NoesisDivider()
        }

        AndroidView(
            factory = { ctx ->
                ChessWebViewHolder.obtain(
                    context = ctx,
                    mode = if (isBrowserOnly) "browser" else "chess",
                    initialUrl = initialUrl,
                    onProgress = { loadProgress = it },
                    onUrlChanged = { url, title ->
                        currentUrl = url
                        scope.launch {
                            if (isBrowserOnly) {
                                repository.prefs.saveLastBrowserPosition(url, title)
                            } else {
                                repository.prefs.saveLastChessPosition(url, title)
                            }
                            repository.syncGatekeeperRuntimeCache()
                        }
                    },
                    onCanGoBackChanged = { canGoBack = it }
                ).also { wv ->
                    currentUrl = wv.url?.takeIf { it.startsWith("http") } ?: initialUrl
                    canGoBack = wv.canGoBack()
                    webView = wv
                }
            },
            onRelease = { wv -> (wv.parent as? ViewGroup)?.removeView(wv) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }

    if (showCustomUrlDialog) {
        var customUrl by remember { mutableStateOf(currentUrl) }
        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Открыть сайт" else "Open URL", color = colors.textPrimary, style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    placeholder = { Text("https://...", color = colors.textTertiary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = customUrl.isNotBlank(),
                    onClick = {
                        val trimmed = customUrl.trim()
                        val normalized = if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
                        showCustomUrlDialog = false
                        currentUrl = normalized
                        webView?.loadUrl(normalized)
                    }
                ) { Text(if (isRu) "Перейти" else "Go", color = colors.accentStrategy, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomUrlDialog = false }) { Text(if (isRu) "Отмена" else "Cancel", color = colors.textSecondary) }
            }
        )
    }
}
