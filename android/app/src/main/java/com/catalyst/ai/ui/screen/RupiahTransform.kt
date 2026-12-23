package com.catalyst.ai.ui.screen

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.DecimalFormat

/**
 * VisualTransformation untuk menampilkan angka dengan pemisah ribuan (titik),
 * tanpa mengubah nilai mentah di state. Mencegah cursor melompat.
 *
 * State menyimpan digit murni (mis. "250000"), tampilan jadi "250.000".
 */
class RupiahVisualTransformation : VisualTransformation {
    private val formatter = DecimalFormat("#,###")

    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val formatted = formatter.format(digits.toLong()).replace(",", ".")

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                // jumlah titik yang muncul sebelum posisi offset
                if (offset <= 0) return 0
                val digitsBefore = offset.coerceAtMost(digits.length)
                val dotsBefore = (digitsBefore - 1) / 3
                return digitsBefore + dotsBefore
            }

            override fun transformedToOriginal(offset: Int): Int {
                // hitung berapa digit (bukan titik) sampai posisi offset di teks terformat
                var digitCount = 0
                var i = 0
                while (i < offset && i < formatted.length) {
                    if (formatted[i].isDigit()) digitCount++
                    i++
                }
                return digitCount.coerceIn(0, digits.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
