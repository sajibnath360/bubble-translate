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

@OptIn(FlowPreview::class)
class TranslationViewModel(
    private val repository: TranslationRepository,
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
                    if (text.isBlank()) {
                        _uiState.value = TranslationUiState.Idle
                        return@collectLatest
                    }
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
        }
    }

    fun onTextSelected(text: String) {
        textInputFlow.tryEmit(text)
    }

    fun translate(text: String) {
        onTextSelected(text)
    }

    fun checkLink(text: String) {
        // Will be implemented in Phase B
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
