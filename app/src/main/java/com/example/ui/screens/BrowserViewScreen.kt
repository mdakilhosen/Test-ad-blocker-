package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.browser.BrowserViewModel
import com.example.ui.browser.CustomWebView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserViewScreen(
    viewModel: BrowserViewModel,
    onNavigateHome: () -> Unit,
    onShowDownloadOptions: () -> Unit,
    onShowMenuSheet: () -> Unit
) {
    val currentUrl by viewModel.currentUrl.collectAsState()
    val pageTitle by viewModel.pageTitle.collectAsState()
    val loadingProgress by viewModel.loadingProgress.collectAsState()
    val isBookmarked by viewModel.isCurrentUrlBookmarked.collectAsState()

    val isAdBlock by viewModel.isAdBlockEnabled.collectAsState()
    val isNightMode by viewModel.isNightModeEnabled.collectAsState()
    val isDesktop by viewModel.isDesktopSiteEnabled.collectAsState()
    val isMediaDetected by viewModel.isMediaDetected.collectAsState()

    var searchInput by remember { mutableStateOf(currentUrl) }
    var webViewInstance: CustomWebView? by remember { mutableStateOf(null) }
    val focusManager = LocalFocusManager.current

    // Keep input field updated with page navigations inside WebView
    LaunchedEffect(currentUrl) {
        if (currentUrl != "about:blank") {
            searchInput = currentUrl
        }
    }

    // Handle back clicks inside WebView
    BackHandler(enabled = webViewInstance?.canGoBack() == true) {
        webViewInstance?.goBack()
    }

    // Pulse animation for Download FAB
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val fabScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("browser_view_screen"),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Back to home button
                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier.testTag("browser_back_to_home")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back to Home"
                        )
                    }

                    // URL/Title Search Box
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { searchInput = it },
                        singleLine = true,
                        maxLines = 1,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchInput.trim().isNotEmpty()) {
                                    viewModel.navigateTo(searchInput)
                                    focusManager.clearFocus()
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = MaterialTheme.shapes.extraLarge,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("browser_url_input")
                    )

                    // Bookmark toggle
                    IconButton(
                        onClick = { viewModel.toggleCurrentUrlBookmark() },
                        modifier = Modifier.testTag("browser_bookmark_toggle")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Toggle Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Progressive Page Loading indicator
                if (loadingProgress > 0 && loadingProgress < 100) {
                    LinearProgressIndicator(
                        progress = loadingProgress / 100f,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .testTag("browser_loading_progress")
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.5.dp))
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { webViewInstance?.goBack() },
                        enabled = webViewInstance?.canGoBack() == true,
                        modifier = Modifier.testTag("browser_nav_back")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = { webViewInstance?.goForward() },
                        enabled = webViewInstance?.canGoForward() == true,
                        modifier = Modifier.testTag("browser_nav_forward")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Forward",
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = { webViewInstance?.reload() },
                        modifier = Modifier.testTag("browser_nav_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier.testTag("browser_nav_home")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home",
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onShowMenuSheet,
                        modifier = Modifier.testTag("browser_nav_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu Tools",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = isMediaDetected,
                enter = scaleIn(),
                exit = scaleOut()
            ) {
                FloatingActionButton(
                    onClick = onShowDownloadOptions,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .scale(fabScale)
                        .size(64.dp)
                        .testTag("pulsing_download_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.DownloadForOffline,
                        contentDescription = "Download detected media",
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                factory = { ctx ->
                    CustomWebView(ctx).apply {
                        setOnProgressChangedListener { progress ->
                            viewModel.onProgressChanged(progress)
                        }
                        setOnPageTitleChangedListener { title ->
                            viewModel.onTitleLoaded(title)
                        }
                        setOnUrlChangedListener { url ->
                            viewModel.onUrlLoaded(url)
                        }
                        setOnMediaDetectedListener { title, url, duration, isVideo ->
                            viewModel.onMediaDetected(title, url, duration, isVideo)
                        }
                        webViewInstance = this
                    }
                },
                update = { webView ->
                    // Synchronize core browser modes
                    webView.setAdBlockEnabled(isAdBlock)
                    webView.setNightModeEnabled(isNightMode)

                    // Desktop mode user agent syncing
                    val desktopUA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36"
                    val mobileUA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36"
                    val targetUA = if (isDesktop) desktopUA else mobileUA
                    if (webView.settings.userAgentString != targetUA) {
                        webView.setDesktopModeEnabled(isDesktop)
                    }

                    // Trigger direct page loads
                    if (currentUrl != "about:blank" && webView.url != currentUrl) {
                        webView.loadUrl(currentUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
