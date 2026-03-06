package com.example.flashcards.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.flashcards.data.local.dao.FlashcardDao
import com.example.flashcards.data.local.entity.Flashcard

@Database(entities = [Flashcard::class], version = 1, exportSchema = true)
abstract class FlashcardDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao
}
