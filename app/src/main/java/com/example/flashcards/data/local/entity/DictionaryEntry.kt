package com.example.flashcards.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dictionary",
    indices = [
        Index(value = ["traditional"]),
        Index(value = ["simplified"])
    ]
)
data class DictionaryEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "traditional") val traditional: String,
    @ColumnInfo(name = "simplified") val simplified: String,
    @ColumnInfo(name = "pinyin") val pinyin: String,
    @ColumnInfo(name = "english") val english: String
)
