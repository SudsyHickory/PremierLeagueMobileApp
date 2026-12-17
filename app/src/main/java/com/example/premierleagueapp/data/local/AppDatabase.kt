package com.example.premierleagueapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Baza aplikacji (plik [NAME] w prywatnym katalogu). Wersja 1 zawiera wspomnienia z Dziennika
 * kibica; tabele cache ligowego dojdą w etapie 9 przez `@AutoMigration(from = 1, to = 2)`.
 *
 * Wspomnień nie wolno utracić, więc baza nie używa `fallbackToDestructiveMigration` – każda
 * zmiana schematu wymaga migracji. Schematy kolejnych wersji są w `app/schemas`.
 */
@Database(
    entities = [MemoryEntity::class, MemoryMediaEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun memoryDao(): MemoryDao

    companion object {
        const val NAME = "app.db"
    }
}
