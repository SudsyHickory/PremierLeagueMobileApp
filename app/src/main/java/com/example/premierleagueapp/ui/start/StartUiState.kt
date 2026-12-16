package com.example.premierleagueapp.ui.start

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.model.StandingRow
import com.example.premierleagueapp.ui.components.Season
import java.time.Instant
import java.time.LocalDateTime

/**
 * Stan ekranu Start – według wzorca Tabeli i Meczów:
 * - [Loading] – brak meczów i tabeli, trwa pierwsze pobieranie (szkielety),
 * - [Content] – są mecze lub tabela (decyzja 22); sekcja bez danych pokazuje komunikat,
 * - [Error] – odświeżenie się nie udało, a danych nie ma (pełny ekran błędu).
 *
 * Nieudane odświeżenie przy istniejących danych nie zmienia stanu – ViewModel wysyła wtedy
 * [StartEvent.RefreshFailed], które ekran pokazuje jako snackbar.
 */
sealed interface StartUiState {

    data object Loading : StartUiState

    /**
     * @property currentMatchday bieżąca kolejka do podtytułu; `null`, gdy nie da się jej ustalić
     * @property recentResults do trzech meczów zakończonych, od najpóźniej rozegranego
     * @property upcoming do trzech meczów zaplanowanych, od najbliższego
     * @property topStandings pierwsze pięć drużyn tabeli ogólnej
     * @property lastUpdated najstarszy z czasów aktualizacji meczów i tabeli (decyzja 24)
     */
    data class Content(
        val currentMatchday: Int?,
        val season: Season?,
        val recentResults: List<Match>,
        val upcoming: List<UpcomingMatch>,
        val topStandings: List<StandingRow>,
        val isRefreshing: Boolean,
        val lastUpdated: Instant?
    ) : StartUiState

    data class Error(val reason: RefreshException.Reason) : StartUiState
}

data class UpcomingMatch(val match: Match, val localKickoff: LocalDateTime)

sealed interface StartEvent {
    data class RefreshFailed(val reason: RefreshException.Reason) : StartEvent
}
