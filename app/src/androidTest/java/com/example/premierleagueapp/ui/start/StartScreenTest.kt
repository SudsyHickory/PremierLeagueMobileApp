package com.example.premierleagueapp.ui.start

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.model.StandingRow
import com.example.premierleagueapp.domain.model.Team
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.theme.PremierLeagueAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime

/** Testy bezstanowego [StartScreen] – bez ViewModelu i bez Hilt. */
class StartScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arsenal = Team(57, "Arsenal", "Arsenal", "ARS")
    private val chelsea = Team(61, "Chelsea", "Chelsea", "CHE")
    private val newcastle = Team(67, "Newcastle United", "Newcastle", "NEW")
    private val manUnited = Team(66, "Manchester United", "Man United", "MUN")

    private val content = StartUiState.Content(
        currentMatchday = 8,
        season = Season(2026, 2027),
        recentResults = listOf(
            Match(801, 8, Instant.parse("2026-10-03T11:30:00Z"), MatchStatus.FINISHED, arsenal, chelsea, 2, 1)
        ),
        upcoming = listOf(
            UpcomingMatch(
                Match(901, 9, Instant.parse("2026-10-17T14:00:00Z"), MatchStatus.SCHEDULED, newcastle, manUnited),
                LocalDateTime.of(2026, 10, 17, 16, 0)
            )
        ),
        topStandings = listOf(StandingRow(1, arsenal, 8, 12, 20)),
        isRefreshing = false,
        lastUpdated = null
    )

    private fun setScreen(
        uiState: StartUiState,
        onRetry: () -> Unit = {},
        onSeeAllMatches: () -> Unit = {},
        onSeeFullTable: () -> Unit = {}
    ) {
        composeRule.setContent {
            PremierLeagueAppTheme {
                StartScreen(
                    uiState = uiState,
                    snackbarHostState = SnackbarHostState(),
                    onRefresh = {},
                    onRetry = onRetry,
                    onSeeAllMatches = onSeeAllMatches,
                    onSeeFullTable = onSeeFullTable
                )
            }
        }
    }

    /** Karta top 5 bywa poniżej ekranu – `LazyColumn` tworzy ją dopiero po przewinięciu. */
    private fun scrollTo(text: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    @Test
    fun contentShowsSubtitleAndAllSections() {
        setScreen(content)

        composeRule.onNodeWithText("Kolejka 8 • sezon 2026/27").assertIsDisplayed()
        composeRule.onNodeWithText("OSTATNIE WYNIKI").assertIsDisplayed()
        composeRule.onNodeWithText("2 : 1").assertIsDisplayed()
        composeRule.onNodeWithText("NAJBLIŻSZE MECZE").assertIsDisplayed()
        composeRule.onNodeWithText("Newcastle").assertIsDisplayed()

        scrollTo("TABELA – TOP 5")
        composeRule.onNodeWithText("TABELA – TOP 5").assertIsDisplayed()
        scrollTo("Pełna tabela")
        composeRule.onNodeWithText("Pkt").assertIsDisplayed()
    }

    @Test
    fun upcomingMatchShowsKickoffLabelAndVersus() {
        setScreen(content)

        composeRule.onNodeWithText("sob 17.10 • 16:00").assertIsDisplayed()
        composeRule.onNodeWithText("vs").assertIsDisplayed()
    }

    @Test
    fun linksCallNavigationCallbacks() {
        var seeAll = 0
        var fullTable = 0
        setScreen(content, onSeeAllMatches = { seeAll++ }, onSeeFullTable = { fullTable++ })

        composeRule.onAllNodesWithText("Zobacz wszystkie").onFirst().performClick()
        scrollTo("Pełna tabela")
        composeRule.onNodeWithText("Pełna tabela").performClick()

        assertEquals(1, seeAll)
        assertEquals(1, fullTable)
    }

    @Test
    fun emptySectionsShowMessages() {
        setScreen(content.copy(upcoming = emptyList(), topStandings = emptyList()))

        composeRule.onNodeWithText("Brak zaplanowanych meczów").assertIsDisplayed()
        scrollTo("Brak danych tabeli")
        composeRule.onNodeWithText("Brak danych tabeli").assertIsDisplayed()
    }

    @Test
    fun subtitleWithoutSeasonShowsOnlyMatchday() {
        setScreen(content.copy(season = null))

        composeRule.onNodeWithText("Kolejka 8").assertIsDisplayed()
    }

    @Test
    fun loadingStateShowsLoadingSubtitle() {
        setScreen(StartUiState.Loading)

        composeRule.onNodeWithText("Ładowanie danych…").assertIsDisplayed()
    }

    @Test
    fun errorStateShowsRetryThatCallsOnRetry() {
        var retries = 0
        setScreen(StartUiState.Error(RefreshException.Reason.NO_CONNECTION), onRetry = { retries++ })

        composeRule.onNodeWithText("Brak danych").assertIsDisplayed()
        composeRule.onNodeWithText("Brak połączenia").assertIsDisplayed()
        composeRule.onNodeWithText("Spróbuj ponownie").performClick()

        assertEquals(1, retries)
    }
}
