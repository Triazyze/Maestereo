package com.maestereo.musicplayer.music.search

import java.text.Normalizer
import java.util.Locale

object SearchNormalizer {
    fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .replace(PUNCTUATION, "")
            .trim()
            .replace(WHITESPACE, " ")

    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val PUNCTUATION = Regex("[^\\p{L}\\p{N}\\s]+")
    private val WHITESPACE = Regex("\\s+")
}
