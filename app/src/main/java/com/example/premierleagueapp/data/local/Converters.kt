package com.example.premierleagueapp.data.local

import androidx.room.TypeConverter
import java.time.Instant

/**
 * Konwersje typów, których SQLite nie zna. [Instant] jest zapisywany jako liczba milisekund
 * od epoki – precyzja poniżej milisekundy jest tracona. Enumy Room zapisuje sam, po nazwie.
 */
class Converters {

    @TypeConverter
    fun instantToEpochMillis(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun epochMillisToInstant(epochMillis: Long?): Instant? = epochMillis?.let(Instant::ofEpochMilli)
}
