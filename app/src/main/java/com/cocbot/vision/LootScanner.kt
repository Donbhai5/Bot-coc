package com.cocbot.vision

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class LootData(
    val gold: Long = 0,
    val elixir: Long = 0,
    val darkElixir: Long = 0
) {
    fun meetsTarget(minGold: Long, minElixir: Long, minDark: Long): Boolean {
        return gold >= minGold || elixir >= minElixir || darkElixir >= minDark
    }

    override fun toString() = "G: ${"%,d".format(gold)} | E: ${"%,d".format(elixir)} | DE: ${"%,d".format(darkElixir)}"
}

class LootScanner {

    companion object {
        private const val TAG = "LootScanner"

        // Koordinat area loot di layar scouting (landscape 1612x720)
        // "Rampasan Tersedia" muncul di kiri atas saat scouting
        val REGION_LOOT = Rect(74, 71, 252, 165)
        val REGION_RESULT = Rect(610, 330, 855, 426)
    }

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Scan loot dari screenshot layar scouting
     */
    suspend fun scanLoot(screenshot: Bitmap, result: Boolean = false): LootData = suspendCancellableCoroutine { cont ->
        try {
            val region = if (result) REGION_RESULT else REGION_LOOT
            val cropped = Bitmap.createBitmap(
                screenshot,
                region.left,
                region.top,
                region.width(),
                region.height()
            )

            val image = InputImage.fromBitmap(Bitmap.createScaledBitmap(cropped, cropped.width * 2, cropped.height * 3, true), 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val text = visionText.text
                    Log.d(TAG, "OCR result: $text")
                    val loot = parseLootText(text)
                    Log.d(TAG, "Parsed loot: $loot")
                    if (cont.isActive) cont.resume(loot)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "OCR failed", e)
                    if (cont.isActive) cont.resume(LootData())
                }
        } catch (e: Exception) {
            Log.e(TAG, "Scan error", e)
            if (cont.isActive) cont.resume(LootData())
        }
    }

    /**
     * Parse teks OCR jadi angka loot
     * Format COC: "118 215" atau "118.215" atau "118,215"
     */
    private fun parseLootText(text: String): LootData {
        val numbers = mutableListOf<Long>()

        // Cari semua angka (termasuk yang ada spasi/titik/koma sebagai separator ribuan)
        val pattern = Regex("""[0-9][0-9 .,]*[0-9]""")
        val matches = pattern.findAll(text)

        for (match in matches) {
            val clean = match.value
                .replace(" ", "")
                .replace(".", "")
                .replace(",", "")
                .trim()
            try {
                val num = clean.toLong()
                if (num in 0..99_999_999) {
                    numbers.add(num)
                }
            } catch (e: NumberFormatException) {
                // skip
            }
        }

        Log.d(TAG, "Numbers found: $numbers")

        // COC urutan: Gold, Elixir, Dark Elixir
        return LootData(
            gold = numbers.getOrElse(0) { 0 },
            elixir = numbers.getOrElse(1) { 0 },
            darkElixir = numbers.getOrElse(2) { 0 }
        )
    }

    private suspend fun amount(b:Bitmap,top:Int):Int? = suspendCancellableCoroutine { cont ->
        val crop=Bitmap.createBitmap(b,822,top,182,27)
        val scaled=Bitmap.createScaledBitmap(crop,546,108,true)
        crop.recycle()
        recognizer.process(InputImage.fromBitmap(scaled,0)).addOnCompleteListener { task ->
            val s=if(task.isSuccessful) task.result.text.trim() else ""
            val valid=Regex("""(?:[0-9]{1,8}|[0-9]{1,3}(?:[ ,.][0-9]{3}){1,2})""").matches(s)
            val value=if(valid) s.filter { it in '0'..'9' }.toIntOrNull() else null
            scaled.recycle()
            if(cont.isActive) cont.resume(value?.takeIf { it in 0..99999999 })
        }
    }
    suspend fun wallet(b:Bitmap):Pair<Int,Int>? {
        val gold=amount(b,18) ?: return null
        val elixir=amount(b,58) ?: return null
        return gold to elixir
    }

    fun close() {
        recognizer.close()
    }
}
