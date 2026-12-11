package com.example.premierleagueapp.ui.matches

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.model.Team
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.theme.PremierLeagueAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** Testy bezstanowego [MatchesScreen] – bez ViewModelu i bez Hilt. */
class MatchesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val arsenal = Team(57, "Arsenal", "Arsenal", "ARS")
    private val chelsea = Team(61, "Chelsea", "Chelsea", "CHE")

    private val content = MatchesUiState.Content(
        matchday = 8,
        totalMatchdays = 38,
        days = listOf(
            MatchDay(
                LocalDate.of(2026, 10, 3),
                listOf(
                    Match(
                        801, 8, Instant.parse("2026-10-03T11:30:00Z"), MatchStatus.FINISHED,
                        arsenal, chelsea, 2, 1
                    )
                )
            )
        ),
        status = MatchdayStatus.FINISHED,
        isRefreshing = false,
        lastUpdated = null,
        season = Season(2026, 2027)
    )

    private fun setScreen(
        uiState: MatchesUiState,
        onRetry: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {}
    ) {
        composeRule.setContent {
            PremierLeagueAppTheme {
                MatchesScreen(
                    uiState = uiState,
                    snackbarHostState = SnackbarHostState(),
                    onRefresh = {},
                    onRetry = onRetry,
                    onPreviousMatchday = onPrevious,
                    onNextMatchday = onNext
                )
            }
        }
    }

    @Test
    fun errorStateShowsRetryThatCallsOnRetry() {
        var retries = 0
        setScreen(MatchesUiState.Error(RefreshException.Reason.NO_CONNECTION), onRetry = { retries++ })

        composeRule.onNodeWithText("Brak połączenia").assertIsDisplayed()
        composeRule.onNodeWithText("Spróbuj ponownie").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun contentShowsMatchdayDaysAndScores() {
        setScreen(content)

        composeRule.onNodeWithText("Mecze • sezon 2026/27").assertIsDisplayed()
        composeRule.onNodeWithText("Kolejka 8").assertIsDisplayed()
        composeRule.onNodeWithText("3 października • zakończona").assertIsDisplayed()
        composeRule.onNodeWithText("SOBOTA, 3 PAŹDZIERNIKA").assertIsDisplayed()
        composeRule.onNodeWithText("Arsenal").assertIsDisplayed()
        composeRule.onNodeWithText("2 : 1").assertIsDisplayed()
    }

    @Test
    fun arrowsCallActions() {
        var previous = 0
        var next = 0
        setScreen(content, onPrevious = { previous++ }, onNext = { next++ })

        composeRule.onNodeWithContentDescription("Poprzednia kolejka").performClick()
        composeRule.onNodeWithContentDescription("Następna kolejka").performClick()

        assertEquals(1, previous)
        assertEquals(1, next)
    }

    @Test
    fun arrowsAreDisabledAtTheEdges() {
        setScreen(content.copy(matchday = 1, totalMatchdays = 1))

        composeRule.onNodeWithContentDescription("Poprzednia kolejka").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Następna kolejka").assertIsNotEnabled()
    }

    @Test
    fun emptyMatchdayShowsMessage() {
        setScreen(content.copy(matchday = 20, days = emptyList(), status = null))

        composeRule.onNodeWithText("Kolejka 20").assertIsDisplayed()
        composeRule.onNodeWithText("Brak meczów w tej kolejce").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Poprzednia kolejka").assertIsEnabled()
    }
}
