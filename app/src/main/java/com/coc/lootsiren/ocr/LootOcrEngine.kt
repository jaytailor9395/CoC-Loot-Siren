package com.coc.lootsiren.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ParsedLoot(
    val gold: Int = 0,
    val elixir: Int = 0,
    val darkElixir: Int = 0,
    val trophies: Int = 0,
    val rawText: String = ""
)

class LootOcrEngine {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private suspend fun processImage(image: InputImage): Text =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result) }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }

    suspend fun analyzeBitmap(bitmap: Bitmap): ParsedLoot {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = processImage(image)
            val lines = mutableListOf<Int>()
            for (block in result.textBlocks) {
                for (line in block.lines) {
                    val num = cleanDigits(line.text)
                    if (num > 0) lines.add(num)
                }
            }

            val gold = lines.getOrElse(0) { 0 }
            val elixir = lines.getOrElse(1) { 0 }
            val dark = if (lines.size >= 3 && lines[2] < 35000) lines[2] else 0
            val trophies = lines.lastOrNull { it in 1..65 } ?: 0

            ParsedLoot(
                gold = gold,
                elixir = elixir,
                darkElixir = dark,
                trophies = trophies,
                rawText = result.text.replace("\n", " | ")
            )
        } catch (e: Exception) {
            ParsedLoot()
        }
    }

    private fun cleanDigits(raw: String): Int {
        val normalized = raw
            .replace("O", "0", ignoreCase = true)
            .replace("I", "1")
            .replace("l", "1")
            .replace("S", "5")
            .replace("B", "8")
            .replace(Regex("[^0-9]"), "")
        return normalized.toIntOrNull() ?: 0
    }
}
