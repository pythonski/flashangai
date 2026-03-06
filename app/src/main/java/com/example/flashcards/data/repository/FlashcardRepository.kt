package com.example.flashcards.data.repository

import com.example.flashcards.data.local.dao.FlashcardDao
import com.example.flashcards.data.local.entity.Flashcard
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FlashcardRepository @Inject constructor(
    private val flashcardDao: FlashcardDao
) {
    fun getAllCards(): Flow<List<Flashcard>> = flashcardDao.getAllFlashcards()

    suspend fun addCard(card: Flashcard): Long = flashcardDao.insert(card)

    suspend fun deleteCard(card: Flashcard) = flashcardDao.delete(card)

    suspend fun updateCard(card: Flashcard) = flashcardDao.update(card)

    fun getCount(): Flow<Int> = flashcardDao.getCount()
}
