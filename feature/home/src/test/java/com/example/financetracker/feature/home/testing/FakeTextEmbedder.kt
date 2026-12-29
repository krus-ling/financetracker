package com.example.financetracker.feature.home.testing

import com.example.financetracker.feature.home.domain.parser.ai.TextEmbedder

class FakeTextEmbedder(
    private val dimensions: Int = 128
) : TextEmbedder {
    var wasWarmedUp = false
    val embeddedTexts = mutableListOf<String>()

    override fun embed(text: String): FloatArray {
        embeddedTexts += text
        val vector = FloatArray(dimensions)
        if (text.isBlank()) return vector
        val hash = (text.lowercase().hashCode() and 0x7fffffff) % dimensions
        vector[hash] = 1.0f
        return vector
    }

    override suspend fun warmUp() {
        wasWarmedUp = true
    }
}
