package com.example.financetracker.feature.home.testing

import com.example.financetracker.core.model.repository.KeywordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeKeywordRepository : KeywordRepository {
    private val categoryKeywordsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    private val accountAliasesFlow = MutableStateFlow<Map<String, String>>(emptyMap())

    val learnedCategoryKeywords = mutableListOf<Pair<List<String>, String>>()
    val learnedAccountAliases = mutableListOf<Pair<List<String>, String>>()

    fun setCategoryKeywords(map: Map<String, String>) {
        categoryKeywordsFlow.value = map
    }

    fun setAccountAliases(map: Map<String, String>) {
        accountAliasesFlow.value = map
    }

    override fun observeCategoryKeywords(): Flow<Map<String, String>> = categoryKeywordsFlow

    override fun observeAccountAliases(): Flow<Map<String, String>> = accountAliasesFlow

    override suspend fun learnCategoryKeywords(stems: List<String>, categoryId: String) {
        learnedCategoryKeywords += Pair(stems, categoryId)
        val updated = categoryKeywordsFlow.value.toMutableMap()
        stems.forEach { updated[it] = categoryId }
        categoryKeywordsFlow.value = updated
    }

    override suspend fun learnAccountAliases(stems: List<String>, accountId: String) {
        learnedAccountAliases += Pair(stems, accountId)
        val updated = accountAliasesFlow.value.toMutableMap()
        stems.forEach { updated[it] = accountId }
        accountAliasesFlow.value = updated
    }

    override suspend fun forgetCategoryKeyword(stem: String, categoryId: String) {
        val updated = categoryKeywordsFlow.value.toMutableMap()
        if (updated[stem] == categoryId) {
            updated.remove(stem)
        }
        categoryKeywordsFlow.value = updated
    }

    override suspend fun forgetAccountAlias(stem: String, accountId: String) {
        val updated = accountAliasesFlow.value.toMutableMap()
        if (updated[stem] == accountId) {
            updated.remove(stem)
        }
        accountAliasesFlow.value = updated
    }
}
