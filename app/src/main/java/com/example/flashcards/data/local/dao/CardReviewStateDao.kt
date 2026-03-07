package com.example.flashcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.flashcards.data.local.entity.CardReviewState
import kotlinx.coroutines.flow.Flow

@Dao
interface CardReviewStateDao {

    @Query("""
        SELECT crs.* FROM card_review_states crs
        INNER JOIN flashcards f ON crs.flashcard_id = f.id
        WHERE f.deck_id = :deckId AND crs.review_mode = :mode
        AND crs.next_review_at <= :now
        AND crs.srs_state IN ('LEARNING', 'RELEARNING')
        ORDER BY crs.next_review_at ASC
    """)
    suspend fun getDueLearningStates(deckId: Long, mode: String, now: Long): List<CardReviewState>

    @Query("""
        SELECT crs.* FROM card_review_states crs
        INNER JOIN flashcards f ON crs.flashcard_id = f.id
        WHERE f.deck_id = :deckId AND crs.review_mode = :mode
        AND crs.next_review_at <= :now
        AND crs.srs_state = 'REVIEW'
        ORDER BY crs.next_review_at ASC
    """)
    suspend fun getDueReviewStates(deckId: Long, mode: String, now: Long): List<CardReviewState>

    @Query("""
        SELECT f.id FROM flashcards f
        WHERE f.deck_id = :deckId
        AND f.id NOT IN (
            SELECT crs.flashcard_id FROM card_review_states crs WHERE crs.review_mode = :mode
        )
        ORDER BY f.created_at ASC
    """)
    suspend fun getNewCardIds(deckId: Long, mode: String): List<Long>

    @Query("SELECT * FROM card_review_states WHERE flashcard_id = :flashcardId AND review_mode = :mode")
    suspend fun getState(flashcardId: Long, mode: String): CardReviewState?

    @Insert
    suspend fun insert(state: CardReviewState): Long

    @Update
    suspend fun update(state: CardReviewState)

    // Counts for review mode select screen
    @Query("""
        SELECT COUNT(*) FROM card_review_states crs
        INNER JOIN flashcards f ON crs.flashcard_id = f.id
        WHERE f.deck_id = :deckId AND crs.review_mode = :mode
        AND crs.next_review_at <= :now
        AND crs.srs_state IN ('REVIEW', 'RELEARNING', 'LEARNING')
    """)
    fun getDueCount(deckId: Long, mode: String, now: Long): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM flashcards f
        WHERE f.deck_id = :deckId
        AND f.id NOT IN (
            SELECT crs.flashcard_id FROM card_review_states crs WHERE crs.review_mode = :mode
        )
    """)
    fun getNewCount(deckId: Long, mode: String): Flow<Int>
}
