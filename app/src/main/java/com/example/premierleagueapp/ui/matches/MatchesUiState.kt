package com.example.premierleagueapp.ui.matches

import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.ui.components.Season
import java.time.Instant
import java.time.LocalDate

/**
 * Stan ekranu Mecze – według wzorca Tabeli:
 * - [Loading] – brak danych, trwa pierwsze pobieranie (szkielety),
 * - [Content] – wybrana kolejka, także w trakcie odświeżania,
 * - [Error] – odświeżenie się nie udało, a danych nie ma (pełny ekran błędu).
 *
 * Nieudane odświeżenie przy istniejących danych nie zmienia stanu – ViewModel wysyła wtedy
 * [MatchesEvent.RefreshFailed], które ekran pokazuje jako snackbar.
 */
sealed interface MatchesUiState {

    data object Loading : MatchesUiState

    data class Content(
        val matchday: Int,
        val totalMatchdays: Int,
        val days: List<MatchDay>,
        val status: MatchdayStatus?,
        val isRefreshing: Boolean,
        val lastUpdated: Instant?,
        val season: Season?
    ) : MatchesUiState {
        val canGoPrevious: Boolean get() = matchday > 1
        val canGoNext: Boolean get() = matchday < totalMatchdays
        val firstDate: LocalDate? get() = days.firstOrNull()?.date
        val lastDate: LocalDate? get() = days.lastOrNull()?.date
    }

    data class Error(val reason: RefreshException.Reason) : MatchesUiState
}


sealed interface MatchesEvent {
    data class RefreshFailed(val reason: RefreshException.Reason) : MatchesEvent
}
