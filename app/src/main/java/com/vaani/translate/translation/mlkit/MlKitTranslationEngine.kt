package com.vaani.translate.translation.mlkit

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class TranslationResult {
    data class Success(
        val translatedText: String,
        val detectedSourceTag: String? = null
    ) : TranslationResult()

    data class Failure(
        val reason: String,
        val missingModel: Boolean = false,
        val unsupportedPair: Boolean = false
    ) : TranslationResult()
}

/**
 * On-device ML Kit Translation engine using Translation.getClient(TranslatorOptions),
 * RemoteModelManager.getInstance(), and on-device LanguageIdentification.
 *
 * Strictly never falls back to cloud services.
 */
class MlKitTranslationEngine : Closeable {

    private val modelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }
    private val languageIdentifier by lazy { LanguageIdentification.getClient() }
    private val translatorMutex = Mutex()
    private val maxCachedTranslators = 4
    private val translatorCache = object : LinkedHashMap<String, Translator>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Translator>?): Boolean {
            val shouldRemove = size > maxCachedTranslators
            if (shouldRemove) {
                runCatching { eldest?.value?.close() }
            }
            return shouldRemove
        }
    }

    suspend fun getDownloadedModelTags(): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).awaitTask()
            models.map { it.language }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun isModelDownloaded(languageTag: String): Boolean {
        val tag = runCatching { TranslateLanguage.fromLanguageTag(languageTag) }.getOrNull()
            ?: return false
        val model = TranslateRemoteModel.Builder(tag).build()
        return withContext(Dispatchers.IO) {
            runCatching { modelManager.isModelDownloaded(model).awaitTask() }.getOrDefault(false)
        }
    }

    suspend fun downloadModel(
        languageTag: String,
        requireWifi: Boolean,
        offlineOnlyMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (offlineOnlyMode) {
            return@withContext Result.failure(
                IllegalStateException("Offline-only mode is enabled. Disable it in Settings to download language models.")
            )
        }
        val tag = runCatching { TranslateLanguage.fromLanguageTag(languageTag) }.getOrNull()
            ?: return@withContext Result.failure(
                IllegalArgumentException("Language '$languageTag' is not supported by on-device ML Kit Translation.")
            )
        val model = TranslateRemoteModel.Builder(tag).build()
        val conditions = DownloadConditions.Builder().apply {
            if (requireWifi) requireWifi()
        }.build()
        runCatching {
            modelManager.download(model, conditions).awaitTask()
            Unit
        }
    }

    suspend fun deleteModel(languageTag: String): Result<Unit> = withContext(Dispatchers.IO) {
        val tag = runCatching { TranslateLanguage.fromLanguageTag(languageTag) }.getOrNull()
            ?: return@withContext Result.success(Unit)
        translatorMutex.withLock {
            val keysToRemove = translatorCache.keys.filter { it.startsWith("$tag->") || it.endsWith("->$tag") }
            keysToRemove.forEach { key ->
                runCatching { translatorCache.remove(key)?.close() }
            }
        }
        val model = TranslateRemoteModel.Builder(tag).build()
        runCatching {
            modelManager.deleteDownloadedModel(model).awaitTask()
            Unit
        }
    }

    suspend fun detectLanguageCode(text: String): String? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext null
        runCatching {
            val tag = languageIdentifier.identifyLanguage(text).awaitTask()
            if (tag == "und") null else tag
        }.getOrNull()
    }

    suspend fun translateOffline(
        text: String,
        sourceTag: String,
        targetTag: String
    ): TranslationResult = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return@withContext TranslationResult.Success("")
        if (sourceTag == targetTag) return@withContext TranslationResult.Success(cleanText, sourceTag)

        val srcMl = runCatching { TranslateLanguage.fromLanguageTag(sourceTag) }.getOrNull()
        val tgtMl = runCatching { TranslateLanguage.fromLanguageTag(targetTag) }.getOrNull()
        if (srcMl == null || tgtMl == null) {
            return@withContext TranslationResult.Failure(
                reason = "This language pair is not supported by on-device ML Kit Translation.",
                unsupportedPair = true
            )
        }

        // Strict offline verification: never trigger silent network downloads during translation
        val srcReady = srcMl == TranslateLanguage.ENGLISH || isModelDownloaded(srcMl)
        val tgtReady = tgtMl == TranslateLanguage.ENGLISH || isModelDownloaded(tgtMl)
        if (!srcReady || !tgtReady) {
            val missing = buildList {
                if (!srcReady) add(sourceTag.uppercase())
                if (!tgtReady) add(targetTag.uppercase())
            }.joinToString(", ")
            return@withContext TranslationResult.Failure(
                reason = "Required offline translation model not installed ($missing). Open Language Packs to download.",
                missingModel = true
            )
        }

        try {
            val translator = getOrCreateTranslator(srcMl, tgtMl)
            val result = translator.translate(cleanText).awaitTask()
            TranslationResult.Success(translatedText = result, detectedSourceTag = srcMl)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            TranslationResult.Failure(
                reason = e.localizedMessage ?: "On-device translation failed."
            )
        }
    }

    private suspend fun getOrCreateTranslator(srcMl: String, tgtMl: String): Translator =
        translatorMutex.withLock {
            val key = "$srcMl->$tgtMl"
            translatorCache[key]?.let { return@withLock it }
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(srcMl)
                .setTargetLanguage(tgtMl)
                .build()
            Translation.getClient(options).also { translatorCache[key] = it }
        }

    override fun close() {
        translatorCache.values.forEach { runCatching { it.close() } }
        translatorCache.clear()
        runCatching { languageIdentifier.close() }
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { e ->
        if (cont.isActive) cont.resumeWithException(e)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
