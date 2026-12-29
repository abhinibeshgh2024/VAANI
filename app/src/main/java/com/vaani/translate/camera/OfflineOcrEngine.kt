package com.vaani.translate.camera

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.vaani.translate.domain.model.OcrScript
import com.vaani.translate.translation.mlkit.awaitTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable

/**
 * On-device ML Kit Text Recognition v2 engine supporting bundled Latin, Devanagari,
 * Chinese, Japanese, and Korean scripts. Strictly offline.
 */
class OfflineOcrEngine(private val context: Context) : Closeable {

    private val recognizers = mutableMapOf<OcrScript, TextRecognizer>()

    private fun recognizerFor(script: OcrScript): TextRecognizer {
        return recognizers.getOrPut(script) {
            when (script) {
                OcrScript.DEVANAGARI -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
                OcrScript.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
                OcrScript.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
                OcrScript.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
                OcrScript.LATIN, OcrScript.UNSUPPORTED -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            }
        }
    }

    suspend fun recognizeFromUri(uri: Uri, script: OcrScript): Result<String> = withContext(Dispatchers.IO) {
        if (!script.isBundled) {
            return@withContext Result.failure(
                IllegalStateException("On-device OCR script is not bundled for this language.")
            )
        }
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val result = recognizerFor(script).process(image).awaitTask()
            result.text.trim()
        }
    }

    override fun close() {
        recognizers.values.forEach { runCatching { it.close() } }
        recognizers.clear()
    }
}
