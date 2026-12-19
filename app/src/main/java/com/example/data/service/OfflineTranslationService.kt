package com.example.data.service

import android.util.Log
import com.example.data.local.OfflineLexicon
import com.example.data.model.LanguageCatalog
import com.example.data.model.LanguageItem
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await

private const val TAG = "OfflineTranslationSvc"

sealed interface OnDeviceTranslateOutcome {
    data class Translated(
        val translatedText: String,
        val detectedLangCode: String,
        val detectedLangName: String
    ) : OnDeviceTranslateOutcome

    data class ModelNotDownloaded(
        val missingLangCodes: List<String>
    ) : OnDeviceTranslateOutcome

    data class UnsupportedPair(
        val sourceLangCode: String,
        val targetLangCode: String
    ) : OnDeviceTranslateOutcome
}

class OfflineTranslationService {

    private val modelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }
    private val languageIdentifier by lazy {
        LanguageIdentification.getClient(
            LanguageIdentificationOptions.Builder()
                .setConfidenceThreshold(0.45f)
                .build()
        )
    }

    private val _downloadedPacks = MutableStateFlow<Set<String>>(emptySet())
    val downloadedPacks: StateFlow<Set<String>> = _downloadedPacks.asStateFlow()

    private val _downloadingPacks = MutableStateFlow<Set<String>>(emptySet())
    val downloadingPacks: StateFlow<Set<String>> = _downloadingPacks.asStateFlow()

    private val catalogToMlKit: Map<String, String> = mapOf(
        "af" to TranslateLanguage.AFRIKAANS,
        "sq" to TranslateLanguage.ALBANIAN,
        "ar" to TranslateLanguage.ARABIC,
        "be" to TranslateLanguage.BELARUSIAN,
        "bg" to TranslateLanguage.BULGARIAN,
        "bn" to TranslateLanguage.BENGALI,
        "ca" to TranslateLanguage.CATALAN,
        "zh" to TranslateLanguage.CHINESE,
        "zh-TW" to TranslateLanguage.CHINESE,
        "hr" to TranslateLanguage.CROATIAN,
        "cs" to TranslateLanguage.CZECH,
        "da" to TranslateLanguage.DANISH,
        "nl" to TranslateLanguage.DUTCH,
        "en" to TranslateLanguage.ENGLISH,
        "eo" to TranslateLanguage.ESPERANTO,
        "et" to TranslateLanguage.ESTONIAN,
        "fi" to TranslateLanguage.FINNISH,
        "fr" to TranslateLanguage.FRENCH,
        "gl" to TranslateLanguage.GALICIAN,
        "ka" to TranslateLanguage.GEORGIAN,
        "de" to TranslateLanguage.GERMAN,
        "el" to TranslateLanguage.GREEK,
        "gu" to TranslateLanguage.GUJARATI,
        "ht" to TranslateLanguage.HAITIAN_CREOLE,
        "he" to TranslateLanguage.HEBREW,
        "hi" to TranslateLanguage.HINDI,
        "hu" to TranslateLanguage.HUNGARIAN,
        "is" to TranslateLanguage.ICELANDIC,
        "id" to TranslateLanguage.INDONESIAN,
        "ga" to TranslateLanguage.IRISH,
        "it" to TranslateLanguage.ITALIAN,
        "ja" to TranslateLanguage.JAPANESE,
        "kn" to TranslateLanguage.KANNADA,
        "ko" to TranslateLanguage.KOREAN,
        "lv" to TranslateLanguage.LATVIAN,
        "lt" to TranslateLanguage.LITHUANIAN,
        "mk" to TranslateLanguage.MACEDONIAN,
        "ms" to TranslateLanguage.MALAY,
        "mt" to TranslateLanguage.MALTESE,
        "mr" to TranslateLanguage.MARATHI,
        "no" to TranslateLanguage.NORWEGIAN,
        "fa" to TranslateLanguage.PERSIAN,
        "pl" to TranslateLanguage.POLISH,
        "pt" to TranslateLanguage.PORTUGUESE,
        "ro" to TranslateLanguage.ROMANIAN,
        "ru" to TranslateLanguage.RUSSIAN,
        "sk" to TranslateLanguage.SLOVAK,
        "sl" to TranslateLanguage.SLOVENIAN,
        "es" to TranslateLanguage.SPANISH,
        "sw" to TranslateLanguage.SWAHILI,
        "sv" to TranslateLanguage.SWEDISH,
        "tl" to TranslateLanguage.TAGALOG,
        "ta" to TranslateLanguage.TAMIL,
        "te" to TranslateLanguage.TELUGU,
        "th" to TranslateLanguage.THAI,
        "tr" to TranslateLanguage.TURKISH,
        "uk" to TranslateLanguage.UKRAINIAN,
        "ur" to TranslateLanguage.URDU,
        "vi" to TranslateLanguage.VIETNAMESE,
        "cy" to TranslateLanguage.WELSH
    )

    val supportedOfflineLanguages: List<LanguageItem> =
        LanguageCatalog.languages.filter { isLanguageSupported(it.code) }

    fun isLanguageSupported(catalogCode: String): Boolean =
        toMlKitCode(catalogCode) != null

    fun toMlKitCode(catalogCode: String): String? {
        if (catalogCode == LanguageCatalog.AUTO_CODE) return null
        return catalogToMlKit[catalogCode] ?: TranslateLanguage.fromLanguageTag(catalogCode)
    }

    suspend fun refreshDownloadedPacks(): Set<String> {
        return try {
            val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            val mlKitCodes = models.map { it.language }.toSet()
            val catalogCodes = catalogToMlKit
                .filterValues { it in mlKitCodes }
                .keys
                .toSet() + mlKitCodes
            _downloadedPacks.value = catalogCodes
            catalogCodes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query downloaded ML Kit models", e)
            _downloadedPacks.value
        }
    }

    suspend fun isPackDownloaded(catalogCode: String): Boolean {
        val mlKitCode = toMlKitCode(catalogCode) ?: return false
        return try {
            val model = TranslateRemoteModel.Builder(mlKitCode).build()
            modelManager.isModelDownloaded(model).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun downloadLanguagePack(catalogCode: String): Result<Unit> {
        val mlKitCode = toMlKitCode(catalogCode)
            ?: return Result.failure(IllegalArgumentException("Offline pack is not available for $catalogCode yet."))

        _downloadingPacks.update { it + catalogCode }
        return try {
            val conditions = DownloadConditions.Builder().build()
            // ML Kit translates non-English pairs via English pivot; ensure English is present too.
            if (mlKitCode != TranslateLanguage.ENGLISH) {
                val enModel = TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build()
                if (!modelManager.isModelDownloaded(enModel).await()) {
                    modelManager.download(enModel, conditions).await()
                }
            }
            val model = TranslateRemoteModel.Builder(mlKitCode).build()
            modelManager.download(model, conditions).await()
            refreshDownloadedPacks()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download offline pack for $catalogCode", e)
            Result.failure(e)
        } finally {
            _downloadingPacks.update { it - catalogCode }
        }
    }

    suspend fun deleteLanguagePack(catalogCode: String): Result<Unit> {
        val mlKitCode = toMlKitCode(catalogCode)
            ?: return Result.failure(IllegalArgumentException("Unsupported language code: $catalogCode"))
        return try {
            val model = TranslateRemoteModel.Builder(mlKitCode).build()
            modelManager.deleteDownloadedModel(model).await()
            refreshDownloadedPacks()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete offline pack for $catalogCode", e)
            Result.failure(e)
        }
    }

    suspend fun detectLanguageOffline(text: String): Pair<String, String> {
        val clean = text.trim()
        if (clean.isEmpty()) return "en" to "English"

        val mlKitDetected = try {
            val tag = languageIdentifier.identifyLanguage(clean).await()
            if (tag != "und" && tag.isNotBlank()) tag else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ML Kit language identification failed", e)
            null
        }

        val resolvedCode = mlKitDetected
            ?: OfflineLexicon.detectScriptLanguageOffline(clean)
            ?: "en"
        val item = LanguageCatalog.findByCode(resolvedCode)
        return item.code to item.name
    }

    suspend fun translateOnDevice(
        text: String,
        sourceLangCode: String,
        targetLangCode: String
    ): OnDeviceTranslateOutcome {
        val clean = text.trim()
        val (resolvedSourceCode, resolvedSourceName) = if (sourceLangCode == LanguageCatalog.AUTO_CODE) {
            detectLanguageOffline(clean)
        } else {
            val item = LanguageCatalog.findByCode(sourceLangCode)
            item.code to item.name
        }

        if (resolvedSourceCode.equals(targetLangCode, ignoreCase = true)) {
            return OnDeviceTranslateOutcome.Translated(
                translatedText = clean,
                detectedLangCode = resolvedSourceCode,
                detectedLangName = resolvedSourceName
            )
        }

        val mlSource = toMlKitCode(resolvedSourceCode)
        val mlTarget = toMlKitCode(targetLangCode)
        if (mlSource == null || mlTarget == null) {
            return OnDeviceTranslateOutcome.UnsupportedPair(resolvedSourceCode, targetLangCode)
        }

        val srcDownloaded = isPackDownloaded(resolvedSourceCode)
        val tgtDownloaded = isPackDownloaded(targetLangCode)
        val missing = buildList {
            if (!srcDownloaded) add(resolvedSourceCode)
            if (!tgtDownloaded) add(targetLangCode)
        }
        if (missing.isNotEmpty()) {
            return OnDeviceTranslateOutcome.ModelNotDownloaded(missing)
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(mlSource)
            .setTargetLanguage(mlTarget)
            .build()
        val translator = Translation.getClient(options)
        return try {
            val translated = translator.translate(clean).await().trim()
            OnDeviceTranslateOutcome.Translated(
                translatedText = translated.ifBlank { clean },
                detectedLangCode = resolvedSourceCode,
                detectedLangName = resolvedSourceName
            )
        } finally {
            runCatching { translator.close() }
        }
    }

    fun close() {
        runCatching { languageIdentifier.close() }
    }
}
