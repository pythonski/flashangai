package com.example.flashcards.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.flashcards.data.local.entity.Flashcard
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {

    @Query("SELECT * FROM flashcards ORDER BY created_at DESC")
    fun getAllFlashcards(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE deck_id = :deckId ORDER BY created_at DESC")
    fun getCardsByDeck(deckId: Long): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE deck_id = :deckId ORDER BY pinyin ASC")
    fun getCardsByDeckAlpha(deckId: Long): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getById(id: Long): Flashcard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(flashcard: Flashcard): Long

    @Update
    suspend fun update(flashcard: Flashcard)

    @Delete
    suspend fun delete(flashcard: Flashcard)

    @Query("SELECT COUNT(*) FROM flashcards")
    fun getCount(): Flow<Int>

    @Query("SELECT * FROM flashcards WHERE next_review_at <= :now ORDER BY next_review_at ASC")
    fun getDueCards(now: Long = System.currentTimeMillis()): Flow<List<Flashcard>>
}
