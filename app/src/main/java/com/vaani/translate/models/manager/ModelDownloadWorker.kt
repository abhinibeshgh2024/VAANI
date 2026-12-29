package com.vaani.translate.models.manager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.util.NetworkAndStorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * WorkManager background worker that downloads and safely extracts verified Vosk offline
 * speech recognition models with storage checks, zip-slip protection, and temp cleanup.
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val langCode = inputData.getString(KEY_LANG_CODE) ?: return@withContext Result.failure(
            workDataOf(KEY_ERROR to "Missing language code")
        )
        val wifiOnly = inputData.getBoolean(KEY_WIFI_ONLY, true)
        val lang = LanguageCatalogue.findByCode(langCode)
        val spec = lang?.voskModel ?: return@withContext Result.failure(
            workDataOf(KEY_ERROR to "No verified offline speech model available for $langCode")
        )

        if (!NetworkAndStorageUtils.isOnline(applicationContext)) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No internet connection. Connect to download this language pack.")
            )
        }
        if (wifiOnly && !NetworkAndStorageUtils.isWifiConnected(applicationContext)) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Wi-Fi-only downloads enabled. Connect to Wi-Fi or adjust Settings.")
            )
        }

        // Require ~3x zip size for download + extraction headroom
        val neededBytes = spec.approxSizeMb.toLong() * 1024L * 1024L * 3L
        val available = NetworkAndStorageUtils.availableInternalBytes(applicationContext)
        if (available in 1 until neededBytes) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Low storage: need at least ${NetworkAndStorageUtils.formatBytes(neededBytes)} free.")
            )
        }

        val modelsRoot = File(applicationContext.filesDir, VOSK_MODELS_DIR).apply { mkdirs() }
        val targetDir = File(modelsRoot, spec.modelId)
        val tempZip = File(applicationContext.cacheDir, "${spec.modelId}.zip.part")
        val tempExtractDir = File(applicationContext.cacheDir, "${spec.modelId}_extract")

        try {
            if (tempZip.exists()) tempZip.delete()
            if (tempExtractDir.exists()) tempExtractDir.deleteRecursively()

            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder().url(spec.downloadUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Download failed (HTTP ${response.code}).")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Empty response body from model repository.")
                )
                val totalBytes = body.contentLength().takeIf { it > 0 }
                    ?: (spec.approxSizeMb.toLong() * 1024L * 1024L)

                body.byteStream().use { input ->
                    FileOutputStream(tempZip).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReported = -1
                        while (true) {
                            if (isStopped) {
                                return@withContext Result.failure(workDataOf(KEY_ERROR to "Download cancelled."))
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val pct = ((downloaded * 85L) / totalBytes).toInt().coerceIn(0, 85)
                            if (pct != lastReported) {
                                lastReported = pct
                                setProgress(workDataOf(KEY_PROGRESS to pct, KEY_PHASE to "DOWNLOADING"))
                            }
                        }
                    }
                }
            }

            if (tempZip.length() < 1024L) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Downloaded archive failed integrity check.")
                )
            }

            setProgress(workDataOf(KEY_PROGRESS to 90, KEY_PHASE to "EXTRACTING"))
            tempExtractDir.mkdirs()
            extractZipSafely(tempZip, tempExtractDir)

            // Resolve inner directory created by Vosk ZIPs (e.g., extractDir/vosk-model-small-hi-0.22/)
            val extractedModelRoot = tempExtractDir.listFiles()
                ?.firstOrNull { it.isDirectory && isValidVoskModelDir(it) }
                ?: tempExtractDir.takeIf { isValidVoskModelDir(it) }
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Model archive did not pass Vosk directory verification.")
                )

            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!extractedModelRoot.renameTo(targetDir)) {
                extractedModelRoot.copyRecursively(targetDir, overwrite = true)
            }

            if (!isValidVoskModelDir(targetDir)) {
                targetDir.deleteRecursively()
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Installed speech model failed final verification.")
                )
            }

            setProgress(workDataOf(KEY_PROGRESS to 100, KEY_PHASE to "DONE"))
            Result.success(workDataOf(KEY_LANG_CODE to langCode, KEY_MODEL_ID to spec.modelId))
        } catch (e: Exception) {
            targetDir.deleteRecursively()
            Result.failure(
                workDataOf(KEY_ERROR to (e.localizedMessage ?: "Speech model download failed."))
            )
        } finally {
            runCatching { if (tempZip.exists()) tempZip.delete() }
            runCatching { if (tempExtractDir.exists()) tempExtractDir.deleteRecursively() }
        }
    }

    private fun extractZipSafely(zipFile: File, destDir: File) {
        val canonicalDest = destDir.canonicalPath + File.separator
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(16 * 1024)
            while (entry != null) {
                val outFile = File(destDir, entry.name)
                val canonicalOut = outFile.canonicalPath
                // Zip-slip path traversal guard
                if (!canonicalOut.startsWith(canonicalDest) && canonicalOut != destDir.canonicalPath) {
                    throw SecurityException("Blocked unsafe path in model archive: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        while (true) {
                            val count = zis.read(buffer)
                            if (count == -1) break
                            fos.write(buffer, 0, count)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    companion object {
        const val VOSK_MODELS_DIR = "vosk_models"
        const val KEY_LANG_CODE = "lang_code"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_PROGRESS = "progress"
        const val KEY_PHASE = "phase"
        const val KEY_MODEL_ID = "model_id"
        const val KEY_ERROR = "error"

        fun isValidVoskModelDir(dir: File): Boolean {
            if (!dir.exists() || !dir.isDirectory) return false
            val hasAm = File(dir, "am").isDirectory
            val hasConf = File(dir, "conf").isDirectory
            val hasGraph = File(dir, "graph").isDirectory
            return hasAm && hasConf && hasGraph
        }
    }
}
