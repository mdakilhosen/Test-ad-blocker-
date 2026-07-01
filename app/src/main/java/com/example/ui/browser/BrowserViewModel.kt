package com.example.ui.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Bookmark
import com.example.data.BrowserRepository
import com.example.data.DownloadTask
import com.example.data.FileDownloader
import com.example.data.HistoryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = BrowserRepository(database)
    private val downloader = FileDownloader(application, repository)
    private val okHttpClient = OkHttpClient.Builder().build()

    // UI States
    private val _currentUrl = MutableStateFlow("about:blank")
    val currentUrl: StateFlow<String> = _currentUrl.asStateFlow()

    private val _pageTitle = MutableStateFlow("Lite Browser")
    val pageTitle: StateFlow<String> = _pageTitle.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0)
    val loadingProgress: StateFlow<Int> = _loadingProgress.asStateFlow()

    // Mode Settings
    private val _isAdBlockEnabled = MutableStateFlow(true)
    val isAdBlockEnabled: StateFlow<Boolean> = _isAdBlockEnabled.asStateFlow()

    private val _isNightModeEnabled = MutableStateFlow(false)
    val isNightModeEnabled: StateFlow<Boolean> = _isNightModeEnabled.asStateFlow()

    private val _isIncognitoModeEnabled = MutableStateFlow(false)
    val isIncognitoModeEnabled: StateFlow<Boolean> = _isIncognitoModeEnabled.asStateFlow()

    private val _isDesktopSiteEnabled = MutableStateFlow(false)
    val isDesktopSiteEnabled: StateFlow<Boolean> = _isDesktopSiteEnabled.asStateFlow()

    // Media Detection States
    private val _detectedMediaUrl = MutableStateFlow<String?>(null)
    val detectedMediaUrl: StateFlow<String?> = _detectedMediaUrl.asStateFlow()

    private val _detectedMediaTitle = MutableStateFlow<String?>(null)
    val detectedMediaTitle: StateFlow<String?> = _detectedMediaTitle.asStateFlow()

    private val _detectedMediaDuration = MutableStateFlow(0.0)
    val detectedMediaDuration: StateFlow<Double> = _detectedMediaDuration.asStateFlow()

    private val _detectedIsVideo = MutableStateFlow(true)
    val detectedIsVideo: StateFlow<Boolean> = _detectedIsVideo.asStateFlow()

    private val _detectedMediaSize = MutableStateFlow<Long>(0L)
    val detectedMediaSize: StateFlow<Long> = _detectedMediaSize.asStateFlow()

    private val _isMediaDetected = MutableStateFlow(false)
    val isMediaDetected: StateFlow<Boolean> = _isMediaDetected.asStateFlow()

    // Database flow observation
    val bookmarks: StateFlow<List<Bookmark>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntry>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadTasks: StateFlow<List<DownloadTask>> = repository.downloadTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bookmarked state for the current URL
    private val _isCurrentUrlBookmarked = MutableStateFlow(false)
    val isCurrentUrlBookmarked: StateFlow<Boolean> = _isCurrentUrlBookmarked.asStateFlow()

    init {
        // Observe current URL to check bookmark status
        viewModelScope.launch {
            _currentUrl.collect { url ->
                repository.isBookmarked(url).collect { bookmarked ->
                    _isCurrentUrlBookmarked.value = bookmarked
                }
            }
        }
    }

    // Browsing Control Functions
    fun navigateTo(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return

        val formattedUrl = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else if (trimmed.contains(".") && !trimmed.contains(" ")) {
            "https://$trimmed"
        } else {
            val encodedQuery = try {
                URLEncoder.encode(trimmed, "UTF-8")
            } catch (e: Exception) {
                trimmed
            }
            "https://www.google.com/search?q=$encodedQuery"
        }

        resetMediaDetection()
        _currentUrl.value = formattedUrl
    }

    fun onUrlLoaded(url: String) {
        _currentUrl.value = url
        if (!_isIncognitoModeEnabled.value && url != "about:blank" && !url.startsWith("data:")) {
            saveToHistory(url, _pageTitle.value)
        }
    }

    fun onTitleLoaded(title: String) {
        _pageTitle.value = title
    }

    fun onProgressChanged(progress: Int) {
        _loadingProgress.value = progress
    }

    // Settings toggles
    fun toggleAdBlock() {
        _isAdBlockEnabled.value = !_isAdBlockEnabled.value
    }

    fun toggleNightMode() {
        _isNightModeEnabled.value = !_isNightModeEnabled.value
    }

    fun toggleIncognito() {
        _isIncognitoModeEnabled.value = !_isIncognitoModeEnabled.value
    }

    fun toggleDesktopSite() {
        _isDesktopSiteEnabled.value = !_isDesktopSiteEnabled.value
    }

    // Media sniffer callback
    fun onMediaDetected(title: String, url: String, duration: Double, isVideo: Boolean) {
        // Avoid redundant triggers for same URL
        if (_detectedMediaUrl.value == url) return

        _detectedMediaUrl.value = url
        _detectedMediaTitle.value = title
        _detectedMediaDuration.value = duration
        _detectedIsVideo.value = isVideo
        _isMediaDetected.value = true
        _detectedMediaSize.value = 0L

        // Fetch Content-Length in background safely
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                    .header("Accept", "*/*")
                    .head()
                    .build()
                okHttpClient.newCall(request).execute().use { response ->
                    val len = response.header("Content-Length")?.toLongOrNull()
                    if (len != null && len > 0) {
                        _detectedMediaSize.value = len
                    } else {
                        // try a GET with Range 0-0
                        val getReq = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                            .header("Accept", "*/*")
                            .header("Range", "bytes=0-0")
                            .build()
                        okHttpClient.newCall(getReq).execute().use { getResp ->
                            val rangeHeader = getResp.header("Content-Range")
                            val totalSize = rangeHeader?.substringAfterLast("/")?.toLongOrNull()
                            if (totalSize != null && totalSize > 0) {
                                _detectedMediaSize.value = totalSize
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // If HEAD fails, let it fail silently
            }
        }
    }

    fun resetMediaDetection() {
        _detectedMediaUrl.value = null
        _detectedMediaTitle.value = null
        _detectedMediaDuration.value = 0.0
        _detectedMediaSize.value = 0L
        _isMediaDetected.value = false
    }

    // Bookmarks and History DB triggers
    fun toggleCurrentUrlBookmark() {
        val url = _currentUrl.value
        val title = _pageTitle.value
        viewModelScope.launch {
            if (_isCurrentUrlBookmarked.value) {
                repository.deleteBookmarkByUrl(url)
            } else {
                repository.insertBookmark(Bookmark(title = title, url = url))
            }
        }
    }

    fun addBookmark(title: String, url: String) {
        viewModelScope.launch {
            repository.insertBookmark(Bookmark(title = title, url = url))
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    private fun saveToHistory(url: String, title: String) {
        viewModelScope.launch {
            // Avoid duplicates at the very top of history if possible, or just insert
            repository.insertHistory(HistoryEntry(title = title, url = url))
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteHistory(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    // Downloading Manager
    fun startDownload(title: String, url: String, format: String, isVideo: Boolean): String {
        return downloader.startDownload(title, url, format, isVideo)
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch {
            repository.deleteDownload(id)
        }
    }
}
