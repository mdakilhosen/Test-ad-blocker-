package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.browser.BrowserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BrowserViewModel,
    onNavigateToBrowser: () -> Unit,
    onNavigateToDownloads: () -> Unit,
    onShowSettingsSheet: () -> Unit
) {
    val isNightMode by viewModel.isNightModeEnabled.collectAsState()
    val isIncognito by viewModel.isIncognitoModeEnabled.collectAsState()
    val isDesktop by viewModel.isDesktopSiteEnabled.collectAsState()
    val downloadTasks by viewModel.downloadTasks.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val activeDownloadsCount = downloadTasks.count { it.status == "DOWNLOADING" || it.status == "PENDING" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Stylized Brand Logo & App Name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                // Diagonal Color Ribbons Logo
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .rotate(-15f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Ribbon 1 (Blue)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF2979FF), Color(0xFF1565C0))),
                            topLeft = Offset(w * 0.15f, h * 0.15f),
                            size = Size(w * 0.18f, h * 0.7f),
                            cornerRadius = CornerRadius(24f, 24f)
                        )

                        // Ribbon 2 (Orange/Red)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFF3D00), Color(0xFFD84315))),
                            topLeft = Offset(w * 0.41f, h * 0.05f),
                            size = Size(w * 0.18f, h * 0.9f),
                            cornerRadius = CornerRadius(24f, 24f)
                        )

                        // Ribbon 3 (Yellow)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFEA00), Color(0xFFFBC02D))),
                            topLeft = Offset(w * 0.67f, h * 0.25f),
                            size = Size(w * 0.18f, h * 0.5f),
                            cornerRadius = CornerRadius(24f, 24f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "LITE BROWSER",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "High-Performance Media Downloader",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Search Area & Quick Links
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Unified Outlined Search Box - Styled to match "Elegant Dark"
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Google or enter web address", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchQuery.trim().isNotEmpty()) {
                                viewModel.navigateTo(searchQuery)
                                focusManager.clearFocus()
                                onNavigateToBrowser()
                            }
                        }
                    ),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )

                // Quick Links Panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickLinkItem(
                        name = "Google",
                        bgColor = MaterialTheme.colorScheme.surface,
                        textColor = Color(0xFF4285F4),
                        iconText = "G",
                        onClick = {
                            viewModel.navigateTo("https://www.google.com")
                            onNavigateToBrowser()
                        }
                    )
                    QuickLinkItem(
                        name = "Facebook",
                        bgColor = MaterialTheme.colorScheme.surface,
                        textColor = Color(0xFF1877F2),
                        iconText = "F",
                        onClick = {
                            viewModel.navigateTo("https://www.facebook.com")
                            onNavigateToBrowser()
                        }
                    )
                    QuickLinkItem(
                        name = "YouTube",
                        bgColor = Color(0xFF3D1212),
                        textColor = Color(0xFFFF0000),
                        isYouTube = true,
                        onClick = {
                            viewModel.navigateTo("https://www.youtube.com")
                            onNavigateToBrowser()
                        }
                    )
                    QuickLinkItem(
                        name = "Dailymotion",
                        bgColor = MaterialTheme.colorScheme.surface,
                        textColor = Color(0xFF0066DC),
                        iconText = "d",
                        onClick = {
                            viewModel.navigateTo("https://www.dailymotion.com")
                            onNavigateToBrowser()
                        }
                    )
                }
            }

            // Tools Dashboard (Bottom Card Panel)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Tools & Settings",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        // Night Mode Toggle
                        DashboardToolButton(
                            icon = if (isNightMode) Icons.Default.DarkMode else Icons.Outlined.DarkMode,
                            label = "Night Mode",
                            bgColor = if (isNightMode) com.example.ui.theme.ActiveContainerColor else com.example.ui.theme.SurfaceVariantColor,
                            iconTint = if (isNightMode) com.example.ui.theme.OnActiveContainerColor else com.example.ui.theme.OnSurfaceVariantColor,
                            onClick = { viewModel.toggleNightMode() },
                            modifier = Modifier.testTag("dashboard_night_toggle")
                        )

                        // Private Incognito Toggle
                        DashboardToolButton(
                            icon = if (isIncognito) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            label = "Incognito",
                            bgColor = if (isIncognito) com.example.ui.theme.ActiveContainerColor else com.example.ui.theme.SurfaceVariantColor,
                            iconTint = if (isIncognito) com.example.ui.theme.OnActiveContainerColor else com.example.ui.theme.OnSurfaceVariantColor,
                            onClick = { viewModel.toggleIncognito() },
                            modifier = Modifier.testTag("dashboard_incognito_toggle")
                        )

                        // Desktop Toggle
                        DashboardToolButton(
                            icon = if (isDesktop) Icons.Default.Computer else Icons.Outlined.Computer,
                            label = "Desktop Mode",
                            bgColor = if (isDesktop) com.example.ui.theme.ActiveContainerColor else com.example.ui.theme.SurfaceVariantColor,
                            iconTint = if (isDesktop) com.example.ui.theme.OnActiveContainerColor else com.example.ui.theme.OnSurfaceVariantColor,
                            onClick = { viewModel.toggleDesktopSite() },
                            modifier = Modifier.testTag("dashboard_desktop_toggle")
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        // Bookmarks/History Config Menu
                        DashboardToolButton(
                            icon = Icons.Default.Settings,
                            label = "Config Menu",
                            bgColor = com.example.ui.theme.SurfaceVariantColor,
                            iconTint = com.example.ui.theme.OnSurfaceVariantColor,
                            onClick = onShowSettingsSheet,
                            modifier = Modifier.testTag("dashboard_config_sheet")
                        )

                        // Downloads Manager (with integrated dynamic badge)
                        DashboardToolButton(
                            icon = Icons.Default.Download,
                            label = "Downloads",
                            bgColor = if (activeDownloadsCount > 0) com.example.ui.theme.AlertBadgeColor else com.example.ui.theme.SurfaceVariantColor,
                            iconTint = if (activeDownloadsCount > 0) com.example.ui.theme.OnAlertBadgeColor else com.example.ui.theme.OnSurfaceVariantColor,
                            onClick = onNavigateToDownloads,
                            modifier = Modifier.testTag("dashboard_downloads_nav"),
                            badgeCount = activeDownloadsCount
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickLinkItem(
    name: String,
    bgColor: Color,
    textColor: Color = Color.White,
    iconText: String = "",
    isYouTube: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("quick_link_$name")
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (isYouTube) {
                // YouTube custom Red play button
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "YouTube",
                    tint = textColor,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Text(
                    text = iconText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DashboardToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(80.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onTertiary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
