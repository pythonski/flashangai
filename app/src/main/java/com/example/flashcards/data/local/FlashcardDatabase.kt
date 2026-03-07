package com.example.flashcards.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.flashcards.data.local.dao.DeckDao
import com.example.flashcards.data.local.dao.FlashcardDao
import com.example.flashcards.data.local.entity.Deck
import com.example.flashcards.data.local.entity.Flashcard

@Database(entities = [Flashcard::class, Deck::class], version = 2, exportSchema = true)
abstract class FlashcardDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao
    abstract fun deckDao(): DeckDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `decks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "INSERT INTO `decks` (`id`, `name`, `created_at`) VALUES (1, 'Default', 0)"
                )
                database.execSQL(
                    "ALTER TABLE `flashcards` ADD COLUMN `deck_id` INTEGER NOT NULL DEFAULT 1"
                )
            }
        }
    }
}
