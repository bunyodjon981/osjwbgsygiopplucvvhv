package com.example.ui.i18n

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

enum class PhoneCountry(
    val language: AppLanguage,
    val dialCode: String,
    val isoCode: String,
    val flagEmoji: String,
    val displayName: String,
    val maxDigits: Int,
    val placeholder: String
) {
    UZ(
        language = AppLanguage.UZ,
        dialCode = "+998",
        isoCode = "UZ",
        flagEmoji = "🇺🇿",
        displayName = "O'zbekiston",
        maxDigits = 9,
        placeholder = "94 123 45 67"
    ),
    TG(
        language = AppLanguage.TG,
        dialCode = "+992",
        isoCode = "TG",
        flagEmoji = "🇹🇯",
        displayName = "Тоҷикистон",
        maxDigits = 9,
        placeholder = "90 123 45 67"
    ),
    RU(
        language = AppLanguage.RU,
        dialCode = "+7",
        isoCode = "RU",
        flagEmoji = "🇷🇺",
        displayName = "Россия",
        maxDigits = 10,
        placeholder = "999 123 45 67"
    ),
    US(
        language = AppLanguage.EN,
        dialCode = "+1",
        isoCode = "US",
        flagEmoji = "🇺🇸",
        displayName = "United States",
        maxDigits = 10,
        placeholder = "415 555 01 99"
    );

    private val dialDigits: String
        get() = dialCode.filter { it.isDigit() }

    private fun groupBreaks(): IntArray =
        if (maxDigits == 10) intArrayOf(3, 6, 8) else intArrayOf(2, 5, 7)

    fun extractLocalDigits(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        val normalized = if (digitsOnly.length > maxDigits && digitsOnly.startsWith(dialDigits)) {
            digitsOnly.removePrefix(dialDigits)
        } else {
            digitsOnly
        }
        return normalized.take(maxDigits)
    }

    fun formatDigits(digits: String): String {
        val d = digits.filter { it.isDigit() }.take(maxDigits)
        val breaks = groupBreaks()
        return buildString {
            for (i in d.indices) {
                if (i in breaks) append(' ')
                append(d[i])
            }
        }
    }

    fun visualTransformation(): VisualTransformation = PhoneGroupingVisualTransformation(groupBreaks())

    fun formatFull(digits: String): String = "$dialCode ${formatDigits(digits)}".trim()

    companion object {
        fun fromLanguage(language: AppLanguage): PhoneCountry = when (language) {
            AppLanguage.UZ -> UZ
            AppLanguage.TG -> TG
            AppLanguage.RU -> RU
            AppLanguage.EN -> US
        }
    }
}

private class PhoneGroupingVisualTransformation(
    private val breaks: IntArray
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val formatted = buildString {
            for (i in raw.indices) {
                if (i in breaks) append(' ')
                append(raw[i])
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                var spacesBefore = 0
                for (b in breaks) {
                    if (b < clamped) spacesBefore++
                }
                return (clamped + spacesBefore).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                var digits = 0
                for (i in 0 until clamped) {
                    if (formatted[i] != ' ') digits++
                }
                return digits.coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
