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
            val extracted = mutableListOf<Int>()

            for (block in result.textBlocks) {
                for (line in block.lines) {
                    val tokens = line.text.split(Regex("\\s+"))
                    for (tok in tokens) {
                        val parsed = parseLootToken(tok)
                        if (parsed >= 100) extracted.add(parsed)
                    }
                    val fullLineParsed = parseLootToken(line.text)
                    if (fullLineParsed >= 100 && fullLineParsed !in extracted) {
                        extracted.add(fullLineParsed)
                    }
                }
            }

            val mainResources = extracted.filter { it >= 10_000 }.sortedDescending()
            val darkCandidates = extracted.filter { it in 200..49_999 }.sortedDescending()

            val gold = mainResources.getOrElse(0) { 0 }
            val elixir = mainResources.getOrElse(1) {
                if (mainResources.isNotEmpty()) mainResources[0] else 0
            }
            val dark = darkCandidates.firstOrNull { it != gold && it != elixir } ?: 0

            ParsedLoot(
                gold = gold,
                elixir = elixir,
                darkElixir = dark,
                trophies = 0,
                rawText = result.text.replace("\n", " | ")
            )
        } catch (_: Exception) {
            ParsedLoot()
        }
    }

    private fun parseLootToken(raw: String): Int {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0

        val lower = trimmed.lowercase()
        val hasMillion = lower.endsWith("m") || lower.contains("m ")
        val hasThousand = lower.endsWith("k") || lower.contains("k ")

        val cleaned = lower
            .replace("o", "0")
            .replace("i", "1")
            .replace("l", "1")
            .replace("s", "5")
            .replace("b", "8")
            .replace(",", "")
            .replace(" ", "")
            .replace("k", "")
            .replace("m", "")
            .replace(Regex("[^0-9.]"), "")

        if (cleaned.isEmpty()) return 0

        return try {
            if (hasMillion) {
                val v = cleaned.toDoubleOrNull() ?: 0.0
                (v * 1_000_000.0).toInt()
            } else if (hasThousand) {
                val v = cleaned.toDoubleOrNull() ?: 0.0
                (v * 1_000.0).toInt()
            } else {
                cleaned.replace(".", "").toIntOrNull() ?: 0
            }
        } catch (_: Exception) {
            0
        }
    }
}
