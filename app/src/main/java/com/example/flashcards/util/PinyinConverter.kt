package com.example.flashcards.util

import com.example.flashcards.data.local.entity.Flashcard

object PinyinConverter {

    private val toneMap = mapOf(
        'a' to "āáǎàa",
        'e' to "ēéěèe",
        'i' to "īíǐìi",
        'o' to "ōóǒòo",
        'u' to "ūúǔùu",
        'ü' to "ǖǘǚǜü"
    )

    fun convert(numbered: String): String =
        numbered.split(" ").joinToString(" ") { convertSyllable(it) }

    private fun convertSyllable(syllable: String): String {
        if (syllable.isEmpty()) return syllable
        val lastChar = syllable.last()
        if (lastChar !in '1'..'5') return syllable

        val toneIndex = lastChar - '1' // 0–4; 4 = neutral
        var body = syllable.dropLast(1)
        val isCapitalized = body.isNotEmpty() && body[0].isUpperCase()
        body = body.lowercase()
        body = body.replace("u:", "ü").replace("v", "ü")

        val result = if (toneIndex == 4) {
            body // neutral tone — no diacritic
        } else {
            val accentIdx = findAccentIndex(body)
            if (accentIdx < 0) body
            else {
                val vowel = body[accentIdx]
                val tones = toneMap[vowel] ?: return syllable
                body.substring(0, accentIdx) + tones[toneIndex] + body.substring(accentIdx + 1)
            }
        }

        return if (isCapitalized) result.replaceFirstChar { it.uppercase() } else result
    }

    private fun findAccentIndex(body: String): Int {
        // Rule 1: 'a' or 'e' always gets the mark
        val aIdx = body.indexOf('a')
        if (aIdx >= 0) return aIdx
        val eIdx = body.indexOf('e')
        if (eIdx >= 0) return eIdx
        // Rule 2: 'o' in "ou"
        val ouIdx = body.indexOf("ou")
        if (ouIdx >= 0) return ouIdx
        // Rule 3: last vowel
        val vowels = setOf('a', 'e', 'i', 'o', 'u', 'ü')
        for (i in body.indices.reversed()) {
            if (body[i] in vowels) return i
        }
        return -1
    }
}

fun Flashcard.toDisplayPinyin(): String = PinyinConverter.convert(pinyin)
