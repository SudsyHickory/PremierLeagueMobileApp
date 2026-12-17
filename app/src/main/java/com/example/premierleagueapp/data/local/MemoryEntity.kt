package com.example.premierleagueapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.premierleagueapp.domain.model.MatchStatus
import java.time.Instant

/**
 * Wiersz tabeli `memories` – jedno wspomnienie z Dziennika kibica.
 *
 * Wspomnienie nie ma klucza obcego do danych ligowych: [match] to niezmienna kopia meczu
 * z chwili utworzenia wpisu, więc wpis jest czytelny także przy pustym cache (decyzje 5 i 9).
 * Do jednego meczu można dodać kilka wspomnień – indeks na `match_id` nie jest unikalny.
 */
@Entity(
    tableName = "memories",
    indices = [Index("match_id")]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @Embedded(prefix = "match_")
    val match: MatchSnapshot,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "voice_note_path")
    val voiceNotePath: String?,
    @ColumnInfo(name = "voice_note_duration_ms")
    val voiceNoteDurationMs: Long?,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?
)


data class MatchSnapshot(
    val id: Int,
    val matchday: Int,
    val kickoff: Instant,
    val status: MatchStatus,
    @Embedded(prefix = "home_")
    val homeTeam: TeamSnapshot,
    @Embedded(prefix = "away_")
    val awayTeam: TeamSnapshot,
    @ColumnInfo(name = "home_score")
    val homeScore: Int?,
    @ColumnInfo(name = "away_score")
    val awayScore: Int?
)


data class TeamSnapshot(
    val id: Int,
    val name: String,
    @ColumnInfo(name = "short_name")
    val shortName: String,
    val tla: String,
    @ColumnInfo(name = "crest_url")
    val crestUrl: String?
)
