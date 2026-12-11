package com.example.premierleagueapp.domain.repository

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.RefreshException
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface MatchesRepository {

    fun observeMatches(): Flow<List<Match>>

    fun observeMatchday(matchday: Int): Flow<List<Match>>

    fun observeLastUpdated(): Flow<Instant?>


    suspend fun refresh(force: Boolean = false)
}
