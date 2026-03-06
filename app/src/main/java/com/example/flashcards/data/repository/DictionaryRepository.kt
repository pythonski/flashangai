package com.example.flashcards.data.repository

import com.example.flashcards.data.local.dao.DictionaryDao
import com.example.flashcards.data.local.entity.DictionaryEntry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DictionaryRepository @Inject constructor(
    private val dictionaryDao: DictionaryDao
) {
    suspend fun lookup(character: String): List<DictionaryEntry> =
        dictionaryDao.findByTraditional(character)

    suspend fun search(query: String): List<DictionaryEntry> =
        dictionaryDao.searchByTraditional(query)

    suspend fun searchEnglish(query: String): List<DictionaryEntry> =
        dictionaryDao.searchByEnglish(query)
}
