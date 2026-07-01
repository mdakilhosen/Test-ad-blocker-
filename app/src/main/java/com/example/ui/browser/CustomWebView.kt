package com.example.ui.browser

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.AttributeSet
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

class CustomWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr) {

    private var isAdBlockEnabled = true
    private var isNightModeEnabled = false
    private var isDesktopModeEnabled = false
    
    private var onProgressChangedListener: ((Int) -> Unit)? = null
    private var onPageTitleChangedListener: ((String) -> Unit)? = null
    private var onUrlChangedListener: ((String) -> Unit)? = null
    private var onMediaDetectedListener: ((title: String, url: String, duration: Double, isVideo: Boolean) -> Unit)? = null

    companion object {
        private const val JS_AD_BLOCKER = """
            (function() {
                var selectors = [
                    'iframe[src*="doubleclick"]', 'iframe[src*="googlesyndication"]',
                    'div[id*="google_ads"]', 'div[class*="google_ads"]',
                    '.ad-banner', '.adsbygoogle', 'ins.adsbygoogle',
                    'a[href*="doubleclick.net"]', 'img[src*="doubleclick.net"]'
                ];
                function removeAds() {
                    selectors.forEach(function(selector) {
                        document.querySelectorAll(selector).forEach(function(element) {
                            element.remove();
                        });
                    });
                }
                removeAds();
                setInterval(removeAds, 2000);
            })();
        """

        private const val JS_DETECTOR = """
            (function() {
                function detectMedia() {
                    var videos = document.querySelectorAll('video');
                    videos.forEach(function(video) {
                        var src = video.src || (video.querySelector('source') ? video.querySelector('source').src : '');
                        if (src && src.startsWith('http')) {
                            var title = document.title || 'Video Content';
                            var duration = video.duration || 0;
                            AndroidDetector.onMediaDetected(title, src, duration, true);
                        }
                    });
                    
                    var audios = document.querySelectorAll('audio');
                    audios.forEach(function(audio) {
                        var src = audio.src || (audio.querySelector('source') ? audio.querySelector('source').src : '');
                        if (src && src.startsWith('http')) {
                            var title = document.title || 'Audio Content';
                            var duration = audio.duration || 0;
                            AndroidDetector.onMediaDetected(title, src, duration, false);
                        }
                    });
                }
                detectMedia();
                setInterval(detectMedia, 2500);
                
                document.addEventListener('play', function(e) {
                    if (e.target.tagName === 'VIDEO') {
                        var video = e.target;
                        var src = video.src || (video.querySelector('source') ? video.querySelector('source').src : '');
                        if (src) {
                            AndroidDetector.onMediaDetected(document.title || 'Video Playback', src, video.duration || 0, true);
                        }
                    } else if (e.target.tagName === 'AUDIO') {
                        var audio = e.target;
                        var src = audio.src || (audio.querySelector('source') ? audio.querySelector('source').src : '');
                        if (src) {
                            AndroidDetector.onMediaDetected(document.title || 'Audio Playback', src, audio.duration || 0, false);
                        }
                    }
                }, true);
            })();
        """

        private const val JS_NIGHT_MODE_ON = """
            (function() {
                var styleId = 'night-mode-filter-style';
                var existingStyle = document.getElementById(styleId);
                if (!existingStyle) {
                    var style = document.createElement('style');
                    style.id = styleId;
                    style.innerHTML = `
                        html {
                            filter: invert(0.9) hue-rotate(180deg) !important;
                            background-color: #0f0f0f !important;
                        }
                        img, video, iframe, canvas, [style*="background-image"] {
                            filter: invert(1.1) hue-rotate(180deg) !important;
                        }
                    `;
                    document.head.appendChild(style);
                }
            })();
        """

        private const val JS_NIGHT_MODE_OFF = """
            (function() {
                var styleElement = document.getElementById('night-mode-filter-style');
                if (styleElement) {
                    styleElement.remove();
                }
            })();
        """

        private const val DESKTOP_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36"
        private const val MOBILE_USER_AGENT = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36"
    }

    init {
        configureSettings()
        setupClients()
    }

    private fun configureSettings() {
        val webSettings = settings
        webSettings.javaScriptEnabled = true
        webSettings.domStorageEnabled = true
        webSettings.databaseEnabled = true
        webSettings.allowContentAccess = true
        webSettings.allowFileAccess = true
        webSettings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        webSettings.useWideViewPort = false
        webSettings.loadWithOverviewMode = false
        webSettings.mediaPlaybackRequiresUserGesture = false

        // Enable cookies
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(this, true)
    }

    private fun setupClients() {
        // Register JS interface for media detection
        addJavascriptInterface(object {
            @JavascriptInterface
            fun onMediaDetected(title: String, url: String, duration: Double, isVideo: Boolean) {
                post {
                    onMediaDetectedListener?.invoke(title, url, duration, isVideo)
                }
            }
        }, "AndroidDetector")

        // Set WebViewClient
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                if (isAdBlockEnabled && isAdUrl(url)) {
                    return WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        ByteArrayInputStream("".toByteArray())
                    )
                }
                
                sniffMediaUrl(url)
                
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                url?.let { onUrlChangedListener?.invoke(it) }
                onProgressChangedListener?.invoke(10)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onProgressChangedListener?.invoke(100)
                url?.let { onUrlChangedListener?.invoke(it) }
                view?.title?.let { onPageTitleChangedListener?.invoke(it) }

                // Inject scripts
                if (isAdBlockEnabled) {
                    evaluateJavascript(JS_AD_BLOCKER, null)
                }
                evaluateJavascript(JS_DETECTOR, null)
                applyNightModeStyle()
            }
        }

        // Set WebChromeClient
        webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                onProgressChangedListener?.invoke(newProgress)
                
                // Inject night mode and ads blocker on progress to ensure early application
                if (newProgress > 40) {
                    if (isAdBlockEnabled) {
                        evaluateJavascript(JS_AD_BLOCKER, null)
                    }
                    applyNightModeStyle()
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                title?.let { onPageTitleChangedListener?.invoke(it) }
            }
        }
    }

    private fun isAdUrl(url: String): Boolean {
        val adDomains = listOf(
            "doubleclick.net",
            "googleads.g.doubleclick.net",
            "googlesyndication.com",
            "adservice.google.com",
            "adnxs.com",
            "adsystem.com",
            "adtarget.me",
            "adthor.com",
            "adurl",
            "popads.net",
            "onclickads.net",
            "analytics.google.com",
            "scorecardresearch.com",
            "carbonads.net",
            "buyads.com"
        )
        for (domain in adDomains) {
            if (url.contains(domain, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun applyNightModeStyle() {
        if (isNightModeEnabled) {
            evaluateJavascript(JS_NIGHT_MODE_ON, null)
        } else {
            evaluateJavascript(JS_NIGHT_MODE_OFF, null)
        }
    }

    // Setters for external triggers
    fun setAdBlockEnabled(enabled: Boolean) {
        this.isAdBlockEnabled = enabled
    }

    fun setNightModeEnabled(enabled: Boolean) {
        this.isNightModeEnabled = enabled
        applyNightModeStyle()
    }

    fun setDesktopModeEnabled(enabled: Boolean) {
        this.isDesktopModeEnabled = enabled
        if (enabled) {
            settings.userAgentString = DESKTOP_USER_AGENT
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
        } else {
            settings.userAgentString = MOBILE_USER_AGENT
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
        }
        reload()
    }

    // Listener hookups
    fun setOnProgressChangedListener(listener: (Int) -> Unit) {
        this.onProgressChangedListener = listener
    }

    fun setOnPageTitleChangedListener(listener: (String) -> Unit) {
        this.onPageTitleChangedListener = listener
    }

    fun setOnUrlChangedListener(listener: (String) -> Unit) {
        this.onUrlChangedListener = listener
    }

    fun setOnMediaDetectedListener(listener: (title: String, url: String, duration: Double, isVideo: Boolean) -> Unit) {
        this.onMediaDetectedListener = listener
    }

    private fun sniffMediaUrl(url: String) {
        val lowerUrl = url.lowercase()
        
        // Exclude common assets to avoid false positives
        if (lowerUrl.contains(".js") || lowerUrl.contains(".css") || lowerUrl.contains(".png") || lowerUrl.contains(".jpg") || lowerUrl.contains(".jpeg") || lowerUrl.contains(".gif") || lowerUrl.contains(".woff") || lowerUrl.contains(".svg")) return
        if (lowerUrl.contains("google-analytics") || lowerUrl.contains("doubleclick") || lowerUrl.contains("facebook.com/tr/")) return
        
        var isVideo = false
        var isAudio = false

        if (lowerUrl.contains(".mp4") || lowerUrl.contains("ext=.mp4") || lowerUrl.contains("/mp4/") || 
            lowerUrl.contains(".mkv") || lowerUrl.contains(".avi") || lowerUrl.contains(".flv") || 
            lowerUrl.contains(".mov") || lowerUrl.contains(".3gp") || lowerUrl.contains(".m4v")) {
            isVideo = true
        } else if (lowerUrl.contains(".m3u8") || lowerUrl.contains("ext=.m3u8") || lowerUrl.contains(".mpd") || lowerUrl.contains(".ts")) {
            isVideo = true
        } else if (lowerUrl.contains(".webm") || lowerUrl.contains("/webm/")) {
            isVideo = true
        } else if (lowerUrl.contains(".mp3") || lowerUrl.contains("ext=.mp3") || 
            lowerUrl.contains(".wav") || lowerUrl.contains(".ogg") || 
            lowerUrl.contains(".aac") || lowerUrl.contains(".opus") || lowerUrl.contains(".flac")) {
            isAudio = true
        } else if (lowerUrl.contains(".m4a") || lowerUrl.contains("ext=.m4a") || lowerUrl.contains("/m4a/")) {
            isAudio = true
        } else if (lowerUrl.contains("videoplayback")) {
            if (lowerUrl.contains("mime=audio") || lowerUrl.contains("mime%3daudio")) {
                isAudio = true
            } else {
                isVideo = true
            }
        } else if (lowerUrl.contains("fbcdn.net") && (lowerUrl.contains("/v/") || lowerUrl.contains(".mp4") || lowerUrl.contains("bytestart="))) {
            isVideo = true
        } else if (lowerUrl.contains("twimg.com") && lowerUrl.contains(".mp4")) {
            isVideo = true
        } else if (lowerUrl.contains("tiktokcdn.com") || lowerUrl.contains("vimeocdn.com")) {
            isVideo = true
        }

        if (isVideo || isAudio) {
            post {
                val currentTitle = title ?: "Media Content"
                onMediaDetectedListener?.invoke(currentTitle, url, 0.0, isVideo)
            }
        }
    }
}
