package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color as ComposeColor
import com.example.audio.WebAudioKeepAliveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

@Immutable
data class BrowserBookmark(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val startColor: ComposeColor,
    val endColor: ComposeColor
)

@Immutable
data class DetectedWebMedia(
    val url: String,
    val title: String,
    val artist: String,
    val formatLabel: String
)

@Immutable
data class BrowserUiState(
    val currentUrl: String = "",
    val pageTitle: String = "",
    val isLoading: Boolean = false,
    val loadingProgress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isHomeVisible: Boolean = true,
    val isWebMediaPlaying: Boolean = false,
    val activeWebMediaTitle: String = "",
    val detectedMedia: DetectedWebMedia? = null,
    val webViewGeneration: Int = 0
)

/**
 * Custom WebView subclass that keeps Chromium's media playback pipeline active
 * even when the app is minimized or the device screen is locked.
 */
class BackgroundWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        // Keep WebView media pipeline thinking the window is visible so HTML5 audio/video
        // continues playing smoothly in the background or when the screen locks.
        super.onWindowVisibilityChanged(View.VISIBLE)
    }
}

/**
 * Persistent holder for the app's built-in [BackgroundWebView].
 *
 * Lives inside [com.example.ui.MusicViewModel] so switching tabs or minimizing the app
 * never destroys or pauses the WebView.
 */
class BrowserSessionManager(
    context: Context,
    private val onWebMediaStarted: () -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(BrowserUiState())
    val state: StateFlow<BrowserUiState> = _state.asStateFlow()

    private var webViewInstance: BackgroundWebView? = null
    private var defaultUserAgent: String = ""
    private var dismissedUrl: String? = null
    private var lastRenderCrashElapsedMs: Long = 0L

    val bookmarks: List<BrowserBookmark> = listOf(
        BrowserBookmark(
            id = "bm_soundcloud",
            title = "SoundCloud",
            subtitle = "Independent tracks & mixes",
            url = "https://m.soundcloud.com",
            startColor = ComposeColor(0xFF7A2810),
            endColor = ComposeColor(0xFFE85D1A)
        ),
        BrowserBookmark(
            id = "bm_bandcamp",
            title = "Bandcamp",
            subtitle = "Discover indie albums",
            url = "https://bandcamp.com/discover",
            startColor = ComposeColor(0xFF103E52),
            endColor = ComposeColor(0xFF1E9BB8)
        ),
        BrowserBookmark(
            id = "bm_somafm",
            title = "SomaFM Radio",
            subtitle = "Commercial-free ambient streams",
            url = "https://somafm.com/listen/",
            startColor = ComposeColor(0xFF28194E),
            endColor = ComposeColor(0xFF6B3FA0)
        ),
        BrowserBookmark(
            id = "bm_archive",
            title = "Internet Archive",
            subtitle = "Free lossless & MP3 audio",
            url = "https://archive.org/details/audio",
            startColor = ComposeColor(0xFF1C2C38),
            endColor = ComposeColor(0xFF446B84)
        ),
        BrowserBookmark(
            id = "bm_mixcloud",
            title = "Mixcloud",
            subtitle = "DJ sets & radio shows",
            url = "https://www.mixcloud.com",
            startColor = ComposeColor(0xFF1A214A),
            endColor = ComposeColor(0xFF4B5EC9)
        ),
        BrowserBookmark(
            id = "bm_youtube_music",
            title = "YouTube",
            subtitle = "Music videos & live sets",
            url = "https://m.youtube.com",
            startColor = ComposeColor(0xFF5A1220),
            endColor = ComposeColor(0xFFD6223B)
        ),
        BrowserBookmark(
            id = "bm_audiocom",
            title = "Audio.com",
            subtitle = "Share & stream lossless audio",
            url = "https://audio.com",
            startColor = ComposeColor(0xFF0B4A4F),
            endColor = ComposeColor(0xFF14B89A)
        )
    )

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun getOrCreateWebView(): BackgroundWebView {
        webViewInstance?.let { return it }

        val wv = BackgroundWebView(appContext).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                allowFileAccess = false
                allowContentAccess = false
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportMultipleWindows(false)
                defaultUserAgent = userAgentString
            }

            addJavascriptInterface(WebMediaJsBridge(), JS_BRIDGE_NAME)

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    _state.value = _state.value.copy(
                        loadingProgress = newProgress,
                        isLoading = newProgress in 1..99
                    )
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    val cleanTitle = title?.trim().orEmpty()
                    if (cleanTitle.isNotEmpty()) {
                        _state.value = _state.value.copy(pageTitle = cleanTitle)
                        if (_state.value.isWebMediaPlaying) {
                            WebAudioKeepAliveService.startOrUpdate(
                                appContext,
                                cleanTitle,
                                extractHost(_state.value.currentUrl)
                            )
                        }
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    val scheme = request.url?.scheme?.lowercase(Locale.US) ?: return true
                    // Restrict WebView navigation strictly to http / https
                    if (scheme != "http" && scheme != "https") {
                        return true
                    }

                    detectDirectMediaUrl(url, _state.value.pageTitle)?.let { detected ->
                        offerDetectedMedia(detected)
                    }
                    // Keep all navigation inside our in-app WebView
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val url = request?.url?.toString()
                    if (!url.isNullOrBlank()) {
                        val detected = detectDirectMediaUrl(url, _state.value.pageTitle)
                        if (detected != null) {
                            scope.launch {
                                offerDetectedMedia(detected)
                            }
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val safeUrl = url.orEmpty()
                    dismissedUrl = null
                    _state.value = _state.value.copy(
                        currentUrl = safeUrl,
                        isLoading = true,
                        isHomeVisible = false,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val safeUrl = url.orEmpty()
                    val title = view?.title?.takeIf { it.isNotBlank() } ?: extractHost(safeUrl)
                    _state.value = _state.value.copy(
                        currentUrl = safeUrl,
                        pageTitle = title,
                        isLoading = false,
                        loadingProgress = 100,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true
                    )
                    // Inject lightweight observer for HTML5 <audio> and <video> elements
                    view?.evaluateJavascript(MEDIA_OBSERVER_JS, null)
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    // Gracefully recover instead of terminating Sonora if Chromium's renderer exits
                    WebAudioKeepAliveService.stop(appContext)
                    val previousUrl = _state.value.currentUrl
                    val now = SystemClock.elapsedRealtime()
                    val crashedRecently = (now - lastRenderCrashElapsedMs) < 12_000L
                    lastRenderCrashElapsedMs = now

                    if (view == webViewInstance) {
                        runCatching { (view?.parent as? ViewGroup)?.removeView(view) }
                        runCatching { view?.removeJavascriptInterface(JS_BRIDGE_NAME) }
                        runCatching { view?.stopLoading() }
                        runCatching { view?.destroy() }
                        webViewInstance = null

                        val nextGen = _state.value.webViewGeneration + 1
                        if (!crashedRecently && previousUrl.isNotBlank() && !_state.value.isHomeVisible) {
                            _state.value = _state.value.copy(
                                isLoading = true,
                                isWebMediaPlaying = false,
                                activeWebMediaTitle = "",
                                webViewGeneration = nextGen
                            )
                            scope.launch {
                                runCatching { getOrCreateWebView().loadUrl(previousUrl) }
                            }
                        } else {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                isHomeVisible = true,
                                isWebMediaPlaying = false,
                                activeWebMediaTitle = "",
                                webViewGeneration = nextGen
                            )
                        }
                    }
                    return true
                }
            }
        }

        webViewInstance = wv
        return wv
    }

    fun navigateToInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val resolvedUrl = resolveUserUrlOrSearch(trimmed)
        dismissedUrl = null
        _state.value = _state.value.copy(
            isHomeVisible = false,
            currentUrl = resolvedUrl,
            detectedMedia = detectDirectMediaUrl(resolvedUrl, trimmed)
        )
        getOrCreateWebView().loadUrl(resolvedUrl)
    }

    fun openBookmark(url: String) {
        navigateToInput(url)
    }

    fun goBack() {
        val wv = webViewInstance ?: return
        if (_state.value.isHomeVisible && _state.value.currentUrl.isNotBlank()) {
            _state.value = _state.value.copy(isHomeVisible = false)
            return
        }
        if (wv.canGoBack()) {
            wv.goBack()
            _state.value = _state.value.copy(
                canGoBack = wv.canGoBack(),
                canGoForward = wv.canGoForward()
            )
        } else {
            _state.value = _state.value.copy(isHomeVisible = true)
        }
    }

    fun goForward() {
        val wv = webViewInstance ?: return
        if (wv.canGoForward()) {
            _state.value = _state.value.copy(isHomeVisible = false)
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val wv = webViewInstance ?: return
        if (_state.value.isHomeVisible) return
        if (_state.value.isLoading) {
            wv.stopLoading()
            _state.value = _state.value.copy(isLoading = false)
        } else {
            wv.reload()
        }
    }

    fun toggleHome() {
        val cur = _state.value
        if (cur.currentUrl.isBlank()) {
            _state.value = cur.copy(isHomeVisible = true)
        } else {
            _state.value = cur.copy(isHomeVisible = !cur.isHomeVisible)
        }
    }

    fun toggleDesktopMode() {
        val nextDesktop = !_state.value.isDesktopMode
        val wv = getOrCreateWebView()
        wv.settings.userAgentString = if (nextDesktop) DESKTOP_USER_AGENT else defaultUserAgent
        wv.settings.useWideViewPort = true
        wv.settings.loadWithOverviewMode = true
        _state.value = _state.value.copy(isDesktopMode = nextDesktop)
        if (!_state.value.isHomeVisible && _state.value.currentUrl.isNotBlank()) {
            wv.reload()
        }
    }

    fun dismissDetectedMedia() {
        dismissedUrl = _state.value.detectedMedia?.url
        _state.value = _state.value.copy(detectedMedia = null)
    }

    fun pauseWebMedia() {
        webViewInstance?.evaluateJavascript(PAUSE_ALL_MEDIA_JS, null)
        updateWebMediaPlayingState(playing = false, title = "")
    }

    fun toggleWebMediaPlayback() {
        val wv = webViewInstance ?: return
        if (_state.value.isWebMediaPlaying) {
            wv.evaluateJavascript(PAUSE_ALL_MEDIA_JS, null)
            updateWebMediaPlayingState(playing = false, title = "")
        } else {
            wv.evaluateJavascript(RESUME_PRIMARY_MEDIA_JS, null)
            updateWebMediaPlayingState(
                playing = true,
                title = _state.value.pageTitle.ifBlank { extractHost(_state.value.currentUrl) }
            )
        }
    }

    fun stopWebMediaAndKeepPage() {
        webViewInstance?.evaluateJavascript(PAUSE_ALL_MEDIA_JS, null)
        updateWebMediaPlayingState(playing = false, title = "")
        WebAudioKeepAliveService.stop(appContext)
    }

    private fun offerDetectedMedia(media: DetectedWebMedia) {
        if (dismissedUrl == media.url) return
        val existing = _state.value.detectedMedia
        if (existing?.url != media.url) {
            _state.value = _state.value.copy(detectedMedia = media)
        }
    }

    private fun updateWebMediaPlayingState(playing: Boolean, title: String) {
        val prevPlaying = _state.value.isWebMediaPlaying
        val displayTitle = title.ifBlank {
            _state.value.pageTitle.ifBlank { extractHost(_state.value.currentUrl) }
        }

        _state.value = _state.value.copy(
            isWebMediaPlaying = playing,
            activeWebMediaTitle = if (playing) displayTitle else ""
        )

        if (playing) {
            if (!prevPlaying) {
                onWebMediaStarted()
            }
            WebAudioKeepAliveService.startOrUpdate(
                appContext,
                displayTitle.ifBlank { "Web Audio Playing" },
                extractHost(_state.value.currentUrl)
            )
        } else if (prevPlaying) {
            WebAudioKeepAliveService.stop(appContext)
        }
    }

    private inner class WebMediaJsBridge {
        @JavascriptInterface
        fun onMediaStateChanged(isPlaying: Boolean, mediaSrc: String?, pageTitle: String?) {
            scope.launch {
                val safeTitle = pageTitle?.trim().orEmpty()
                updateWebMediaPlayingState(isPlaying, safeTitle)
                if (!mediaSrc.isNullOrBlank()) {
                    detectDirectMediaUrl(mediaSrc, safeTitle)?.let { detected ->
                        offerDetectedMedia(detected)
                    }
                }
            }
        }
    }

    fun destroy() {
        WebAudioKeepAliveService.stop(appContext)
        webViewInstance?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.removeJavascriptInterface(JS_BRIDGE_NAME)
            wv.stopLoading()
            wv.destroy()
        }
        webViewInstance = null
        scope.cancel()
    }

    companion object {
        private const val JS_BRIDGE_NAME = "SonoraWebBridge"

        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Safari/605.1.15"

        private val DIRECT_MEDIA_EXTENSIONS = mapOf(
            ".mp3" to "MP3 Stream",
            ".m4a" to "M4A Stream",
            ".wav" to "WAV Lossless",
            ".flac" to "FLAC Lossless",
            ".ogg" to "OGG Audio",
            ".m3u8" to "HLS Stream",
            ".mp4" to "MP4 Media"
        )

        private const val MEDIA_OBSERVER_JS = """
            (function() {
                if (window.__sonoraMediaHooked) return;
                window.__sonoraMediaHooked = true;
                function reportMedia() {
                    try {
                        var els = document.querySelectorAll('audio, video');
                        var playing = false;
                        var src = '';
                        for (var i = 0; i < els.length; i++) {
                            var el = els[i];
                            var current = el.currentSrc || el.src || '';
                            if (!src && current) src = current;
                            if (!el.paused && !el.ended && el.readyState >= 2) {
                                playing = true;
                                if (current) src = current;
                                break;
                            }
                        }
                        if (window.SonoraWebBridge) {
                            window.SonoraWebBridge.onMediaStateChanged(playing, src, document.title || '');
                        }
                    } catch (e) {}
                }
                document.addEventListener('play', reportMedia, true);
                document.addEventListener('pause', reportMedia, true);
                document.addEventListener('ended', reportMedia, true);
                document.addEventListener('loadedmetadata', reportMedia, true);
                setInterval(reportMedia, 2000);
                reportMedia();
            })();
        """

        private const val PAUSE_ALL_MEDIA_JS = """
            (function() {
                try {
                    var els = document.querySelectorAll('audio, video');
                    for (var i = 0; i < els.length; i++) {
                        els[i].pause();
                    }
                } catch (e) {}
            })();
        """

        private const val RESUME_PRIMARY_MEDIA_JS = """
            (function() {
                try {
                    var els = document.querySelectorAll('video, audio');
                    for (var i = 0; i < els.length; i++) {
                        var el = els[i];
                        if (el.readyState >= 1 || el.currentSrc || el.src) {
                            var p = el.play();
                            if (p && p.catch) p.catch(function(){});
                            break;
                        }
                    }
                } catch (e) {}
            })();
        """

        fun resolveUserUrlOrSearch(input: String): String {
            val trimmed = input.trim()
            if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return trimmed
            }
            val looksLikeDomain = !trimmed.contains(" ") && trimmed.contains(".")
            return if (looksLikeDomain) {
                "https://$trimmed"
            } else {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                "https://www.google.com/search?q=$encoded"
            }
        }

        fun extractHost(url: String): String {
            if (url.isBlank()) return ""
            return runCatching {
                Uri.parse(url).host?.removePrefix("www.").orEmpty()
            }.getOrDefault("")
        }

        fun detectDirectMediaUrl(rawUrl: String, fallbackPageTitle: String): DetectedWebMedia? {
            val lower = rawUrl.lowercase(Locale.US)
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null

            val pathOnly = runCatching { Uri.parse(rawUrl).path.orEmpty().lowercase(Locale.US) }
                .getOrDefault(lower.substringBefore('?').substringBefore('#'))

            val matchedEntry = DIRECT_MEDIA_EXTENSIONS.entries.firstOrNull { (ext, _) ->
                pathOnly.endsWith(ext)
            } ?: return null

            val rawFileName = runCatching {
                Uri.parse(rawUrl).lastPathSegment.orEmpty()
            }.getOrDefault("")

            val cleanFileTitle = rawFileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .replace("%20", " ")
                .trim()

            val title = when {
                cleanFileTitle.length >= 3 -> cleanFileTitle
                fallbackPageTitle.isNotBlank() -> fallbackPageTitle
                else -> "Web Stream"
            }
            val host = extractHost(rawUrl).ifBlank { "Web Stream" }

            return DetectedWebMedia(
                url = rawUrl,
                title = title,
                artist = host,
                formatLabel = matchedEntry.value
            )
        }
    }
}
