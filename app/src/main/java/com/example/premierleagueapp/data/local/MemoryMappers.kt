package com.example.premierleagueapp.data.local

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.Memory
import com.example.premierleagueapp.domain.model.MemoryMedia
import com.example.premierleagueapp.domain.model.Team

// Mapowanie encji Room ↔ model domenowy wspomnienia.

fun MemoryWithMedia.toDomain(): Memory = Memory(
    id = memory.id,
    match = memory.match.toDomain(),
    createdAt = memory.createdAt,
    media = media.sortedBy { it.position }.map { it.toDomain() },
    voiceNotePath = memory.voiceNotePath,
    voiceNoteDurationMs = memory.voiceNoteDurationMs,
    address = memory.address,
    latitude = memory.latitude,
    longitude = memory.longitude
)

fun Memory.toEntity(): MemoryEntity = MemoryEntity(
    id = id,
    match = match.toSnapshot(),
    createdAt = createdAt,
    voiceNotePath = voiceNotePath,
    voiceNoteDurationMs = voiceNoteDurationMs,
    address = address,
    latitude = latitude,
    longitude = longitude
)

fun Memory.toMediaEntities(): List<MemoryMediaEntity> = media.mapIndexed { index, item ->
    MemoryMediaEntity(
        id = item.id,
        memoryId = id,
        position = index,
        type = item.type,
        path = item.path,
        durationMs = item.durationMs
    )
}

private fun MemoryMediaEntity.toDomain() = MemoryMedia(
    id = id,
    type = type,
    path = path,
    durationMs = durationMs
)

private fun MatchSnapshot.toDomain() = Match(
    id = id,
    matchday = matchday,
    kickoff = kickoff,
    status = status,
    homeTeam = homeTeam.toDomain(),
    awayTeam = awayTeam.toDomain(),
    homeScore = homeScore,
    awayScore = awayScore
)

private fun Match.toSnapshot() = MatchSnapshot(
    id = id,
    matchday = matchday,
    kickoff = kickoff,
    status = status,
    homeTeam = homeTeam.toSnapshot(),
    awayTeam = awayTeam.toSnapshot(),
    homeScore = homeScore,
    awayScore = awayScore
)

private fun TeamSnapshot.toDomain() = Team(
    id = id,
    name = name,
    shortName = shortName,
    tla = tla,
    crestUrl = crestUrl
)

private fun Team.toSnapshot() = TeamSnapshot(
    id = id,
    name = name,
    shortName = shortName,
    tla = tla,
    crestUrl = crestUrl
)
