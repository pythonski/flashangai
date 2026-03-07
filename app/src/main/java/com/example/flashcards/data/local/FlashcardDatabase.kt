package com.example.flashcards.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.flashcards.data.local.dao.CardReviewStateDao
import com.example.flashcards.data.local.dao.DeckDao
import com.example.flashcards.data.local.dao.FlashcardDao
import com.example.flashcards.data.local.entity.CardReviewState
import com.example.flashcards.data.local.entity.Deck
import com.example.flashcards.data.local.entity.Flashcard

@Database(entities = [Flashcard::class, Deck::class, CardReviewState::class], version = 3, exportSchema = true)
abstract class FlashcardDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao
    abstract fun deckDao(): DeckDao
    abstract fun cardReviewStateDao(): CardReviewStateDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `card_review_states` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `flashcard_id` INTEGER NOT NULL,
                        `review_mode` TEXT NOT NULL,
                        `srs_state` TEXT NOT NULL DEFAULT 'NEW',
                        `next_review_at` INTEGER NOT NULL DEFAULT 0,
                        `interval_millis` INTEGER NOT NULL DEFAULT 0,
                        `ease_factor` REAL NOT NULL DEFAULT 2.5,
                        `lapses` INTEGER NOT NULL DEFAULT 0,
                        `learning_step` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (`flashcard_id`) REFERENCES `flashcards`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_card_review_states_flashcard_id_review_mode` ON `card_review_states` (`flashcard_id`, `review_mode`)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_card_review_states_flashcard_id` ON `card_review_states` (`flashcard_id`)"
                )
            }
        }
    }
}
