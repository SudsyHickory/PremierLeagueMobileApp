package com.example.premierleagueapp.ui.matches

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.repository.CompetitionRepository
import com.example.premierleagueapp.domain.repository.MatchesRepository
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.components.toSeason
import dagger.hilt.android.lifecycle.HiltViewModel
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
class MatchesViewModel @Inject constructor(
    private val matchesRepository: MatchesRepository,
    private val competitionRepository: CompetitionRepository,
    private val zone: ZoneId,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val selectedMatchday = savedStateHandle.getStateFlow<Int?>(KEY_MATCHDAY, null)
    private val isRefreshing = MutableStateFlow(false)

    private val emptyError = MutableStateFlow<RefreshException.Reason?>(null)

    private val eventChannel = Channel<MatchesEvent>(Channel.BUFFERED)
    val events: Flow<MatchesEvent> = eventChannel.receiveAsFlow()

    private val matchdayData = combine(
        matchesRepository.observeMatches(),
        competitionRepository.observeCompetition(),
        matchesRepository.observeLastUpdated(),
        selectedMatchday
    ) { matches, competition, lastUpdated, selected ->
        val current = currentMatchday(competition, matches)
        val total = totalMatchdays(competition, matches)
        if (matches.isEmpty() || current == null || total == null) {
            null
        } else {
            val matchday = (selected ?: current).coerceIn(1, total)
            val matchdayMatches = matches.filter { it.matchday == matchday }
            MatchdayData(
                matchday = matchday,
                totalMatchdays = total,
                days = groupByDay(matchdayMatches, zone),
                status = matchdayStatus(matchdayMatches),
                lastUpdated = lastUpdated,
                season = competition?.toSeason()
            )
        }
    }

    val uiState: StateFlow<MatchesUiState> = combine(
        matchdayData,
        isRefreshing,
        emptyError
    ) { data, refreshing, error ->
        when {
            data != null -> MatchesUiState.Content(
                matchday = data.matchday,
                totalMatchdays = data.totalMatchdays,
                days = data.days,
                status = data.status,
                isRefreshing = refreshing,
                lastUpdated = data.lastUpdated,
                season = data.season
            )
            error != null -> MatchesUiState.Error(error)
            else -> MatchesUiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatchesUiState.Loading
    )

    init {
        refresh(force = false)
    }

    fun onRefresh() = refresh(force = true)

    fun onRetry() = refresh(force = true)

    fun onPreviousMatchday() {
        val content = uiState.value as? MatchesUiState.Content ?: return
        if (content.canGoPrevious) savedStateHandle[KEY_MATCHDAY] = content.matchday - 1
    }

    fun onNextMatchday() {
        val content = uiState.value as? MatchesUiState.Content ?: return
        if (content.canGoNext) savedStateHandle[KEY_MATCHDAY] = content.matchday + 1
    }

    private fun refresh(force: Boolean) {
        if (isRefreshing.value) return
        isRefreshing.value = true
        emptyError.value = null
        viewModelScope.launch {
            try {
                competitionRepository.refresh(force)
            } catch (_: RefreshException) {
            }
        }
        viewModelScope.launch {
            try {
                matchesRepository.refresh(force)
            } catch (e: RefreshException) {
                val hasData = matchesRepository.observeMatches().first().isNotEmpty()
                if (hasData) {
                    eventChannel.send(MatchesEvent.RefreshFailed(e.reason))
                } else {
                    emptyError.value = e.reason
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }


    private data class MatchdayData(
        val matchday: Int,
        val totalMatchdays: Int,
        val days: List<MatchDay>,
        val status: MatchdayStatus?,
        val lastUpdated: Instant?,
        val season: Season?
    )

    private companion object {
        const val KEY_MATCHDAY = "matches_matchday"
    }
}
