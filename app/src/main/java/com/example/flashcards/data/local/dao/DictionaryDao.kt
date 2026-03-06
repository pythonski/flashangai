package com.example.flashcards.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.flashcards.data.local.entity.DictionaryEntry

@Dao
interface DictionaryDao {

    @Query("SELECT * FROM dictionary WHERE traditional = :character LIMIT 20")
    suspend fun findByTraditional(character: String): List<DictionaryEntry>

    @Query("SELECT * FROM dictionary WHERE traditional LIKE :query || '%' LIMIT 20")
    suspend fun searchByTraditional(query: String): List<DictionaryEntry>

    @Query("SELECT * FROM dictionary WHERE english LIKE '%' || :query || '%' LIMIT 20")
    suspend fun searchByEnglish(query: String): List<DictionaryEntry>
}
