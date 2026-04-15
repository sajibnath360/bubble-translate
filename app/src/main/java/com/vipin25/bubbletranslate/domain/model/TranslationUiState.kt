package com.vipin25.bubbletranslate.domain.model

sealed class TranslationUiState {
    object Idle : TranslationUiState()
    object Loading : TranslationUiState()
    data class Success(val translation: String, val originalText: String) : TranslationUiState()
    data class Error(val message: String) : TranslationUiState()
    object ModelDownloading : TranslationUiState()
    // ── LinkShield additions ────────────────────────
    object LinkScanning : TranslationUiState()

    data class LinkSafe(
        val url: String,
        val reasons: List<String>
    ) : TranslationUiState()

    data class LinkSuspicious(
        val url: String,
        val signals: List<RiskSignal>
    ) : TranslationUiState()

    data class LinkDangerous(
        val url: String,
        val signals: List<RiskSignal>
    ) : TranslationUiState()
}
