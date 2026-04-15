package com.vipin25.bubbletranslate.ui.bubble

import androidx.compose.animation.core.*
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
import androidx.compose.runtime.getValue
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
                    ShieldScanningIndicator()
                }
                is TranslationUiState.LinkSafe -> {
                    LinkShieldCard(uiState, onDismiss)
                }
                is TranslationUiState.LinkSuspicious -> {
                    LinkShieldCard(uiState, onDismiss)
                }
                is TranslationUiState.LinkDangerous -> {
                    LinkShieldCard(uiState, onDismiss)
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

@Composable
fun ShieldScanningIndicator() {
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Scanning",
            tint = Color.White.copy(alpha = alpha),
            modifier = Modifier.size(32.dp)
        )
    }
}
