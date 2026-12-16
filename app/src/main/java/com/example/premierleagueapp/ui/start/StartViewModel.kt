package com.example.premierleagueapp.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.model.StandingRow
import com.example.premierleagueapp.domain.model.StandingType
import com.example.premierleagueapp.domain.repository.CompetitionRepository
import com.example.premierleagueapp.domain.repository.MatchesRepository
import com.example.premierleagueapp.domain.repository.StandingsRepository
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.components.toSeason
import com.example.premierleagueapp.ui.matches.currentMatchday
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class StartViewModel @Inject constructor(
    private val competitionRepository: CompetitionRepository,
    private val standingsRepository: StandingsRepository,
    private val matchesRepository: MatchesRepository,
    private val zone: ZoneId
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)

    private val emptyError = MutableStateFlow<RefreshException.Reason?>(null)

    private val eventChannel = Channel<StartEvent>(Channel.BUFFERED)
    val events: Flow<StartEvent> = eventChannel.receiveAsFlow()

    private val summary = combine(
        matchesRepository.observeMatches(),
        standingsRepository.observeStandings(StandingType.TOTAL),
        competitionRepository.observeCompetition(),
        matchesRepository.observeLastUpdated(),
        standingsRepository.observeLastUpdated()
    ) { matches, standings, competition, matchesUpdated, standingsUpdated ->
        if (matches.isEmpty() && standings.isEmpty()) {
            null
        } else {
            Summary(
                currentMatchday = currentMatchday(competition, matches),
                season = competition?.toSeason(),
                recentResults = recentResults(matches),
                upcoming = upcomingMatches(matches, zone),
                topStandings = standings.take(START_TOP_STANDINGS),
                lastUpdated = oldestUpdate(matchesUpdated, standingsUpdated)
            )
        }
    }

    val uiState: StateFlow<StartUiState> = combine(
        summary,
        isRefreshing,
        emptyError
    ) { data, refreshing, error ->
        when {
            data != null -> StartUiState.Content(
                currentMatchday = data.currentMatchday,
                season = data.season,
                recentResults = data.recentResults,
                upcoming = data.upcoming,
                topStandings = data.topStandings,
                isRefreshing = refreshing,
                lastUpdated = data.lastUpdated
            )
            error != null -> StartUiState.Error(error)
            else -> StartUiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StartUiState.Loading
    )

    init {
        refresh(force = false)
    }


    fun onRefresh() = refresh(force = true)


    fun onRetry() = refresh(force = true)


    private fun refresh(force: Boolean) {
        if (isRefreshing.value) return
        isRefreshing.value = true
        emptyError.value = null
        viewModelScope.launch {
            try {
                val competition = async { refreshCatching { competitionRepository.refresh(force) } }
                val matches = async { refreshCatching { matchesRepository.refresh(force) } }
                val standings = async { refreshCatching { standingsRepository.refresh(force) } }
                competition.await()
                val matchesFailure = matches.await()
                val standingsFailure = standings.await()
                (matchesFailure ?: standingsFailure)?.let { reportFailure(it) }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    private suspend fun refreshCatching(refresh: suspend () -> Unit): RefreshException.Reason? =
        try {
            refresh()
            null
        } catch (e: RefreshException) {
            e.reason
        }

    private suspend fun reportFailure(reason: RefreshException.Reason) {
        val hasData = matchesRepository.observeMatches().first().isNotEmpty() ||
            standingsRepository.observeStandings(StandingType.TOTAL).first().isNotEmpty()
        if (hasData) {
            eventChannel.send(StartEvent.RefreshFailed(reason))
        } else {
            emptyError.value = reason
        }
    }

    private data class Summary(
        val currentMatchday: Int?,
        val season: Season?,
        val recentResults: List<Match>,
        val upcoming: List<UpcomingMatch>,
        val topStandings: List<StandingRow>,
        val lastUpdated: Instant?
    )
}
