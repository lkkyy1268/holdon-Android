package com.example.data.ocr

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

interface TextRecognizerEngine {
    suspend fun recognizeText(imagePaths: List<String>): Result<String>
}

class MlKitTextRecognizerEngine(
    private val context: Context,
) : TextRecognizerEngine {

    private val appContext = context.applicationContext

    override suspend fun recognizeText(imagePaths: List<String>): Result<String> =
        withContext(Dispatchers.IO) {
            if (imagePaths.isEmpty()) return@withContext Result.success("")
            runCatching {
                val recognizer = TextRecognition.getClient(
                    ChineseTextRecognizerOptions.Builder().build(),
                )
                try {
                    val sections = mutableListOf<String>()
                    for (path in imagePaths) {
                        val file = File(path)
                        if (!file.exists() || file.length() <= 0L) continue
                        val image = InputImage.fromFilePath(appContext, Uri.fromFile(file))
                        val result = recognizer.process(image).await()
                        val cleaned = result.text
                            .lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .joinToString("\n")
                        if (cleaned.isNotEmpty()) {
                            sections.add(cleaned)
                        }
                    }
                    sections.joinToString("\n\n").take(MAX_OCR_LENGTH)
                } finally {
                    runCatching { recognizer.close() }
                }
            }.onFailure { err ->
                Log.w(TAG, "OCR recognition failed gracefully", err)
            }
        }

    companion object {
        private const val TAG = "HoldOnOCR"
        private const val MAX_OCR_LENGTH = 8000
    }
}
