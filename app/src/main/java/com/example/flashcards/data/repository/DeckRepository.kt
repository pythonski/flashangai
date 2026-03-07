package com.example.flashcards.data.repository

import com.example.flashcards.data.local.dao.DeckDao
import com.example.flashcards.data.local.entity.Deck
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeckRepository @Inject constructor(
    private val deckDao: DeckDao
) {
    fun getAllDecks(): Flow<List<Deck>> = deckDao.getAllDecks()

    fun getDeckById(deckId: Long): Flow<Deck?> = deckDao.getDeckById(deckId)

    fun getCardCount(deckId: Long): Flow<Int> = deckDao.getCardCount(deckId)

    suspend fun createDeck(name: String): Long =
        deckDao.insert(Deck(name = name, createdAt = System.currentTimeMillis()))

    suspend fun update(deck: Deck) = deckDao.update(deck)

    suspend fun delete(deck: Deck) = deckDao.delete(deck)
}
