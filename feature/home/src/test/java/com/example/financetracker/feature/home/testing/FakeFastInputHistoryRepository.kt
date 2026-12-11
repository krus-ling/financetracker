package com.example.financetracker.feature.home.testing

import com.example.financetracker.core.model.repository.FastInputHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeFastInputHistoryRepository : FastInputHistoryRepository {

    private val phrasesFlow = MutableStateFlow<List<String>>(emptyList())
    val addedPhrases = mutableListOf<String>()
    var wasCleared = false

    override fun observeRecentPhrases(): Flow<List<String>> = phrasesFlow.asStateFlow()

    override suspend fun addPhrase(phrase: String) {
        val clean = phrase.trim()
        if (clean.isBlank()) return
        addedPhrases.add(clean)
        phrasesFlow.update { current ->
            (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(6)
        }
    }

    override suspend fun clearHistory() {
        wasCleared = true
        phrasesFlow.value = emptyList()
    }
}