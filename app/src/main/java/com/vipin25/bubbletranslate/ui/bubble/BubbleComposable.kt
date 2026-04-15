package com.vipin25.bubbletranslate.ui.bubble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vipin25.bubbletranslate.domain.model.TranslationUiState

@Composable
fun BubbleComposable(
    uiState: TranslationUiState,
    onDismiss: () -> Unit,
    onLanguageChange: (String) -> Unit
) {
    if (uiState is TranslationUiState.Success || uiState is TranslationUiState.Error) {
        val translated = if (uiState is TranslationUiState.Success) uiState.translation else (uiState as TranslationUiState.Error).message
        val original = if (uiState is TranslationUiState.Success) uiState.originalText else ""
        TranslationCard(
            originalText = original,
            translatedText = translated,
            onDismiss = onDismiss,
            onLanguageChange = onLanguageChange
        )
    } else {
        val isDownloading = uiState is TranslationUiState.ModelDownloading
        Box(
            modifier = Modifier
                .clip(if (isDownloading) RoundedCornerShape(16.dp) else CircleShape)
                .background(Color.Blue),
            contentAlignment = Alignment.Center
        ) {
            when (uiState) {
                is TranslationUiState.Loading -> {
                    Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
                is TranslationUiState.LinkScanning -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Scanning Link...",
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                is TranslationUiState.LinkSafe -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Checked:\n${uiState.url}",
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }
                is TranslationUiState.LinkSuspicious -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Suspicious Link!\n${uiState.url}",
                            color = Color.Yellow,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }
                is TranslationUiState.LinkDangerous -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Phishing Detected!\n${uiState.url}",
                            color = Color.Red,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }
                is TranslationUiState.ModelDownloading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Downloading Model",
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White)
                        }
                    }
                }
                else -> {
                    // Just the blue circle for Idle
                    Box(modifier = Modifier.size(60.dp))
                }
            }
        }
    }
}
