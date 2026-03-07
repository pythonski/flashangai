package com.example.flashcards.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "traditional") val traditional: String,
    @ColumnInfo(name = "simplified") val simplified: String,
    @ColumnInfo(name = "pinyin") val pinyin: String,
    @ColumnInfo(name = "english") val english: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "deck_id") val deckId: Long = 1,
    // SRS fields — included now to avoid future migration, unused for now
    @ColumnInfo(name = "next_review_at") val nextReviewAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "interval_days") val intervalDays: Int = 0,
    @ColumnInfo(name = "ease_factor") val easeFactor: Float = 2.5f,
    @ColumnInfo(name = "repetitions") val repetitions: Int = 0
)
