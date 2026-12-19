package com.example.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.CameraTranslationResult
import com.example.data.model.LanguageCatalog
import com.example.data.model.OcrMode
import com.example.data.model.TranslationTone
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "HybridOcrService"
private const val MAX_IMAGE_DIMENSION = 1600

class HybridOcrService(
    private val geminiAiService: GeminiAiService
) {
    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val devanagariRecognizer by lazy {
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val maxDim = max(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > MAX_IMAGE_DIMENSION * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Could not read the selected image.")

        scaleDownIfNeeded(decoded)
    }

    fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= MAX_IMAGE_DIMENSION) return bitmap
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / maxSide.toFloat()
        val newWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    suspend fun extractAndTranslate(
        bitmap: Bitmap,
        targetLangCode: String,
        ocrMode: OcrMode,
        tone: TranslationTone
    ): CameraTranslationResult {
        val safeBitmap = scaleDownIfNeeded(bitmap)

        if (ocrMode == OcrMode.AI_VISION) {
            return geminiAiService.extractAndTranslateImage(
                bitmap = safeBitmap,
                targetLangCode = targetLangCode,
                tone = tone
            )
        }

        // Hybrid Mode: run fast on-device ML Kit (Latin + Devanagari) first
        val mlKitText = runLocalMlKitOcr(safeBitmap)
        if (mlKitText.isNotBlank()) {
            val translated = geminiAiService.translateText(
                text = mlKitText,
                sourceLangCode = LanguageCatalog.AUTO_CODE,
                targetLangCode = targetLangCode,
                tone = tone,
                preserveFormatting = true
            )
            return CameraTranslationResult(
                extractedText = mlKitText,
                translatedText = translated.translatedText,
                detectedLangCode = translated.detectedLangCode,
                detectedLangName = translated.detectedLangName,
                targetLangCode = targetLangCode,
                transliteration = translated.transliteration,
                engineUsed = "ML Kit OCR + Gemini"
            )
        }

        // Automatic fallback to Gemini Vision for non-Latin/non-Devanagari scripts or stylized signs
        Log.d(TAG, "ML Kit returned empty text; falling back to Gemini AI Vision.")
        return geminiAiService.extractAndTranslateImage(
            bitmap = safeBitmap,
            targetLangCode = targetLangCode,
            tone = tone
        )
    }

    suspend fun extractTextOffline(bitmap: Bitmap): String {
        val safeBitmap = scaleDownIfNeeded(bitmap)
        return runLocalMlKitOcr(safeBitmap)
    }

    private suspend fun runLocalMlKitOcr(bitmap: Bitmap): String {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val devanagariText = try {
            devanagariRecognizer.process(inputImage).await().text.trim()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ML Kit Devanagari OCR failed", e)
            ""
        }

        // Check if Devanagari Unicode characters are genuinely present (\u0900..\u097F)
        val hasDevanagariChars = devanagariText.any { it in '\u0900'..'\u097F' }
        if (hasDevanagariChars && devanagariText.length >= 2) {
            return devanagariText
        }

        val latinText = try {
            latinRecognizer.process(inputImage).await().text.trim()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ML Kit Latin OCR failed", e)
            ""
        }

        return when {
            latinText.length >= devanagariText.length -> latinText
            else -> devanagariText
        }
    }

    fun close() {
        runCatching { latinRecognizer.close() }
        runCatching { devanagariRecognizer.close() }
    }
}
