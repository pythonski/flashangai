package com.example.flashcards.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "card_review_states",
    foreignKeys = [ForeignKey(
        entity = Flashcard::class,
        parentColumns = ["id"],
        childColumns = ["flashcard_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["flashcard_id", "review_mode"], unique = true),
        Index(value = ["flashcard_id"])
    ]
)
data class CardReviewState(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "flashcard_id") val flashcardId: Long,
    @ColumnInfo(name = "review_mode") val reviewMode: String,
    @ColumnInfo(name = "srs_state") val srsState: String = "NEW",
    @ColumnInfo(name = "next_review_at") val nextReviewAt: Long = 0,
    @ColumnInfo(name = "interval_millis") val intervalMillis: Long = 0,
    @ColumnInfo(name = "ease_factor") val easeFactor: Float = 2.5f,
    @ColumnInfo(name = "lapses") val lapses: Int = 0,
    @ColumnInfo(name = "learning_step") val learningStep: Int = 0
)
