package com.vipin25.bubbletranslate.data

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.vipin25.bubbletranslate.domain.TranslationRepository
import kotlinx.coroutines.tasks.await

class MlKitTranslationRepository : TranslationRepository {

    private var activeTranslator: Translator? = null
    private var currentSourceLang = TranslateLanguage.ENGLISH
    private var currentTargetLang = TranslateLanguage.SPANISH

    private var activeSourceLang: String? = null
    private var activeTargetLang: String? = null

    override fun setTargetLanguage(tag: String) {
        currentTargetLang = tag
    }

    private fun getTranslator(source: String, target: String): Translator {
        if (activeTranslator != null && activeSourceLang == source && activeTargetLang == target) {
            return activeTranslator!!
        }
        activeTranslator?.close()
        
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(target)
            .build()
        
        activeTranslator = Translation.getClient(options)
        activeSourceLang = source
        activeTargetLang = target
        return activeTranslator!!
    }

    override suspend fun translate(text: String): Result<String> {
        return try {
            val translator = getTranslator(currentSourceLang, currentTargetLang)
            val result = translator.translate(text).await()
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun isModelDownloaded(): Boolean {
        val modelManager = RemoteModelManager.getInstance()
        val downloadedModels = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        return downloadedModels.any { it.language == currentSourceLang } && downloadedModels.any { it.language == currentTargetLang }
    }

    override suspend fun downloadModel() {
        val translator = getTranslator(currentSourceLang, currentTargetLang)
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).await()
    }
}
