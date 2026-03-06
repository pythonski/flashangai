package com.example.flashcards.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.flashcards.data.local.dao.DictionaryDao
import com.example.flashcards.data.local.entity.DictionaryEntry

@Database(entities = [DictionaryEntry::class], version = 1, exportSchema = false)
abstract class DictionaryDatabase : RoomDatabase() {
    abstract fun dictionaryDao(): DictionaryDao
}
