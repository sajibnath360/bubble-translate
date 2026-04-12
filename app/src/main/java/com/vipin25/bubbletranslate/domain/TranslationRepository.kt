package com.vipin25.bubbletranslate.domain

class ModelNotDownloadedException(message: String = "Translation model not downloaded") : Exception(message)

interface TranslationRepository {
    suspend fun translate(text: String): Result<String>
    suspend fun isModelDownloaded(): Boolean
    suspend fun downloadModel()
    fun setTargetLanguage(tag: String)
}
