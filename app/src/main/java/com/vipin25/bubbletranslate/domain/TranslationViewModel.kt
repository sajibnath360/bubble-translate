package com.vipin25.bubbletranslate.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipin25.bubbletranslate.data.MlKitTranslationRepository
import com.vipin25.bubbletranslate.data.PrefsDataStore
import com.vipin25.bubbletranslate.domain.model.TranslationUiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

import com.vipin25.bubbletranslate.data.NoOpLinkCheckRepository

@OptIn(FlowPreview::class)
class TranslationViewModel(
    private val repository: TranslationRepository,
    private val linkCheckRepo: LinkCheckRepository = NoOpLinkCheckRepository(),
    private val urlDetector: UrlDetector = object : UrlDetector { override fun isWebUrl(text: String) = false },
    private val prefsDataStore: PrefsDataStore? = null // Nullable for tests
) : ViewModel() {

    private val _uiState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val uiState: StateFlow<TranslationUiState> = _uiState.asStateFlow()

    private val textInputFlow = MutableSharedFlow<String>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    
    private var lastText = ""

    init {
        // Collect language changes
        viewModelScope.launch {
            prefsDataStore?.targetLanguageTag?.collectLatest { tag ->
                repository.setTargetLanguage(tag)
                if (lastText.isNotBlank()) {
                    textInputFlow.tryEmit(lastText)
                }
            }
        }

        // Collect text selection
        viewModelScope.launch {
            textInputFlow
                .debounce(300L)
                .collectLatest { text ->
                    translateInternal(text)
                }
        }
    }

    private suspend fun translateInternal(text: String) {
        if (text.isBlank()) {
            _uiState.value = TranslationUiState.Idle
            return
        }
        
        if (isUrl(text)) {
            println("Routing to link check")
            checkLink(text)
            return
        }
        
        println("Routing to translation")
        lastText = text
        _uiState.value = TranslationUiState.Loading
        try {
            if (!repository.isModelDownloaded()) {
                _uiState.value = TranslationUiState.ModelDownloading
                repository.downloadModel()
            }
            val result = repository.translate(text)
            if (result.isSuccess) {
                _uiState.value = TranslationUiState.Success(
                    translation = result.getOrNull() ?: "",
                    originalText = text
                )
            } else {
                val exception = result.exceptionOrNull()
                if (exception is kotlinx.coroutines.CancellationException) throw exception
                _uiState.value = TranslationUiState.Error(exception?.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            _uiState.value = TranslationUiState.Error(e.message ?: "Unknown error")
        }
    }

    fun onTextSelected(text: String) {
        textInputFlow.tryEmit(text)
    }

    fun translate(text: String) {
        onTextSelected(text)
    }

    fun checkLink(text: String) {
        viewModelScope.launch {
            _uiState.value = TranslationUiState.LinkScanning
            val result = linkCheckRepo.checkUrl(text)
            _uiState.value = when (result.verdict) {
                com.vipin25.bubbletranslate.domain.model.Verdict.SAFE -> TranslationUiState.LinkSafe(
                    result.url,
                    result.signals.map { it.detail }
                )
                com.vipin25.bubbletranslate.domain.model.Verdict.SUSPICIOUS -> TranslationUiState.LinkSuspicious(result.url, result.signals)
                com.vipin25.bubbletranslate.domain.model.Verdict.PHISHING -> TranslationUiState.LinkDangerous(result.url, result.signals)
            }
        }
    }

    private fun isUrl(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 10) return false
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        return urlDetector.isWebUrl(trimmed)
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsDataStore?.setTargetLanguageTag(lang)
        }
    }

    fun dismiss() {
        _uiState.value = TranslationUiState.Idle
    }
}
