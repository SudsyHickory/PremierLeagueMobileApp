package com.example.premierleagueapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.premierleagueapp.domain.model.MediaType

/**
 * Wiersz tabeli `memory_media` – zdjęcie lub film należący do wspomnienia.
 *
 * Usunięcie wspomnienia usuwa jego multimedia (`CASCADE`). [position] trzyma kolejność
 * w galerii, bo `@Relation` jej nie gwarantuje; pierwszy element to miniatura na liście.
 * [type] jest zapisywany po nazwie stałej enuma.
 */
@Entity(
    tableName = "memory_media",
    foreignKeys = [
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memory_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memory_id")]
)
data class MemoryMediaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "memory_id")
    val memoryId: Long,
    val position: Int,
    val type: MediaType,
    val path: String,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long?
)

/** Wspomnienie razem z multimediami – wynik zapytań [MemoryDao]. */
data class MemoryWithMedia(
    @Embedded
    val memory: MemoryEntity,
    @Relation(parentColumn = "id", entityColumn = "memory_id")
    val media: List<MemoryMediaEntity>
)
