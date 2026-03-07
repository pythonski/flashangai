package com.example.flashcards.di

import android.content.Context
import androidx.room.Room
import com.example.flashcards.data.local.DictionaryDatabase
import com.example.flashcards.data.local.FlashcardDatabase
import com.example.flashcards.data.local.dao.CardReviewStateDao
import com.example.flashcards.data.local.dao.DeckDao
import com.example.flashcards.data.local.dao.DictionaryDao
import com.example.flashcards.data.local.dao.FlashcardDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDictionaryDatabase(@ApplicationContext context: Context): DictionaryDatabase {
        return Room.databaseBuilder(
            context,
            DictionaryDatabase::class.java,
            "dictionary.db"
        )
            .createFromAsset("dictionary.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideFlashcardDatabase(@ApplicationContext context: Context): FlashcardDatabase {
        return Room.databaseBuilder(
            context,
            FlashcardDatabase::class.java,
            "flashcards.db"
        )
            .addMigrations(FlashcardDatabase.MIGRATION_1_2, FlashcardDatabase.MIGRATION_2_3)
            .build()
    }

    @Provides
    fun provideDictionaryDao(db: DictionaryDatabase): DictionaryDao = db.dictionaryDao()

    @Provides
    fun provideFlashcardDao(db: FlashcardDatabase): FlashcardDao = db.flashcardDao()

    @Provides
    fun provideDeckDao(db: FlashcardDatabase): DeckDao = db.deckDao()

    @Provides
    fun provideCardReviewStateDao(db: FlashcardDatabase): CardReviewStateDao = db.cardReviewStateDao()
}
