package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.browser.BrowserViewModel

fun getFormatSizeString(
    format: String,
    isVideo: Boolean,
    detectedMediaSize: Long,
    detectedDuration: Double
): String {
    val sizeInBytes: Double = if (detectedMediaSize > 0L) {
        val baseSize = detectedMediaSize.toDouble()
        if (isVideo) {
            when (format) {
                "144P" -> baseSize * 0.2
                "240P" -> baseSize * 0.4
                "360P" -> baseSize * 0.7
                "480P" -> baseSize * 1.0
                "720P HD" -> baseSize * 2.2
                "1080P HD" -> baseSize * 4.5
                else -> baseSize
            }
        } else {
            when (format) {
                "48K (M4A)" -> baseSize * 0.35
                "128K (MP3)" -> baseSize * 1.0
                "256K (MP3)" -> baseSize * 2.0
                else -> baseSize
            }
        }
    } else if (detectedDuration > 0.0) {
        if (isVideo) {
            when (format) {
                "144P" -> detectedDuration * 15 * 1024 // ~120kbps
                "240P" -> detectedDuration * 32 * 1024 // ~256kbps
                "360P" -> detectedDuration * 64 * 1024 // ~512kbps
                "480P" -> detectedDuration * 120 * 1024 // ~960kbps
                "720P HD" -> detectedDuration * 300 * 1024 // ~2.4Mbps
                "1080P HD" -> detectedDuration * 600 * 1024 // ~4.8Mbps
                else -> detectedDuration * 120 * 1024
            }
        } else {
            when (format) {
                "48K (M4A)" -> detectedDuration * 6 * 1024 // ~48kbps
                "128K (MP3)" -> detectedDuration * 16 * 1024 // ~128kbps
                "256K (MP3)" -> detectedDuration * 32 * 1024 // ~256kbps
                else -> detectedDuration * 16 * 1024
            }
        }
    } else {
        if (isVideo) {
            when (format) {
                "144P" -> 3.1 * 1024 * 1024
                "240P" -> 6.8 * 1024 * 1024
                "360P" -> 12.5 * 1024 * 1024
                "480P" -> 25.0 * 1024 * 1024
                "720P HD" -> 58.2 * 1024 * 1024
                "1080P HD" -> 115.0 * 1024 * 1024
                else -> 25.0 * 1024 * 1024
            }
        } else {
            when (format) {
                "48K (M4A)" -> 1.2 * 1024 * 1024
                "128K (MP3)" -> 3.5 * 1024 * 1024
                "256K (MP3)" -> 7.2 * 1024 * 1024
                else -> 3.5 * 1024 * 1024
            }
        }
    }

    val mb = sizeInBytes / (1024.0 * 1024.0)
    return String.format("%.2f MB", mb)
}

@Composable
fun DownloadOptionsSheet(
    viewModel: BrowserViewModel,
    onDownloadTriggered: () -> Unit,
    onDismiss: () -> Unit
) {
    val detectedUrl by viewModel.detectedMediaUrl.collectAsState()
    val detectedTitle by viewModel.detectedMediaTitle.collectAsState()
    val detectedDuration by viewModel.detectedMediaDuration.collectAsState()
    val detectedMediaSize by viewModel.detectedMediaSize.collectAsState()
    val isVideo by viewModel.detectedIsVideo.collectAsState()

    var userTitle by remember { mutableStateOf(detectedTitle ?: "Downloaded Media") }
    var selectedFormat by remember { mutableStateOf(if (isVideo) "720P HD" else "128K (MP3)") }

    val videoFormats = listOf("144P", "240P", "360P", "480P", "720P HD", "1080P HD")
    val audioFormats = listOf("48K (M4A)", "128K (MP3)", "256K (MP3)")

    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
                .testTag("download_options_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
            )

            Text(
                text = "Configure Media Download",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Info box with media type
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = if (isVideo) Icons.Default.VideoFile else Icons.Default.AudioFile,
                        contentDescription = if (isVideo) "Video File" else "Audio File",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Column {
                        Text(
                            text = if (isVideo) "Detected Video Source" else "Detected Audio Source",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (detectedDuration > 0.0) {
                            val minutes = (detectedDuration / 60).toInt()
                            val seconds = (detectedDuration % 60).toInt()
                            Text(
                                text = "Duration: ${String.format("%02d:%02d", minutes, seconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Duration: Stream link",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Inline Rename option
            OutlinedTextField(
                value = userTitle,
                onValueChange = { userTitle = it },
                label = { Text("Filename Title", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("download_title_input")
            )

            // Format Selector Grid of Pills (Beautiful and High Contrast)
            Column {
                Text(
                    text = "Select Quality / Format",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                val formats = if (isVideo) videoFormats else audioFormats
                val columnsCount = 3
                val rows = formats.chunked(columnsCount)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { format ->
                                val sizeStr = getFormatSizeString(
                                    format = format,
                                    isVideo = isVideo,
                                    detectedMediaSize = detectedMediaSize,
                                    detectedDuration = detectedDuration
                                )
                                FormatChip(
                                    title = format,
                                    subtitle = sizeStr,
                                    selected = (format == selectedFormat),
                                    onClick = { selectedFormat = format },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < columnsCount) {
                                repeat(columnsCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val url = detectedUrl ?: ""
                        viewModel.startDownload(
                            title = userTitle,
                            url = url,
                            format = selectedFormat,
                            isVideo = isVideo
                        )
                        onDownloadTriggered()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("confirm_download_button")
                ) {
                    Text(
                        text = "DOWNLOAD",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FormatChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        selected = selected,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = bgColor,
        contentColor = contentColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = modifier.height(60.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = if (selected) contentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
