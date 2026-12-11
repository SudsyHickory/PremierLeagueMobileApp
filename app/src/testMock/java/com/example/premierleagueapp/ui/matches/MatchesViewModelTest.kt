package com.example.premierleagueapp.ui.matches

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.premierleagueapp.data.fake.FakeCompetitionRepository
import com.example.premierleagueapp.data.fake.FakeConfig
import com.example.premierleagueapp.data.fake.FakeMatchesRepository
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.testutil.MainDispatcherRule
import com.example.premierleagueapp.ui.components.Season
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

/**
 * Testy [MatchesViewModel] na prawdziwych fake'ach z wariantu `mock`
 * (kolejki 7 i 8 rozegrane, 9 zaplanowana; liga: kolejka 8 z 38).
 * Opóźnienie odświeżania to 800 ms wirtualnego czasu.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MatchesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fixedNow = Instant.parse("2026-10-05T10:00:00Z")
    private val warsaw = ZoneId.of("Europe/Warsaw")

    private fun config(
        startEmpty: Boolean = true,
        failRefresh: RefreshException.Reason? = null
    ) = FakeConfig(
        refreshDelay = 800.milliseconds,
        failRefresh = failRefresh,
        startEmpty = startEmpty,
        now = { fixedNow }
    )

    private fun viewModel(
        matchesConfig: FakeConfig = config(),
        competitionConfig: FakeConfig = matchesConfig,
        savedStateHandle: SavedStateHandle = SavedStateHandle()
    ) = MatchesViewModel(
        matchesRepository = FakeMatchesRepository(matchesConfig),
        competitionRepository = FakeCompetitionRepository(competitionConfig),
        zone = warsaw,
        savedStateHandle = savedStateHandle
    )

    /** `uiState` startuje dopiero z subskrybentem (`WhileSubscribed`) – w teście trzyma go ten kolektor. */
    private fun TestScope.subscribe(viewModel: MatchesViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private fun MatchesViewModel.content() = uiState.value as MatchesUiState.Content

    @Test
    fun `empty start shows Loading then the current matchday`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel()
            subscribe(viewModel)
            runCurrent()

            assertEquals(MatchesUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()

            val content = viewModel.content()
            assertEquals(8, content.matchday)
            assertEquals(38, content.totalMatchdays)
            assertEquals(
                listOf(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 4)),
                content.days.map { it.date }
            )
            assertEquals(listOf(6, 4), content.days.map { it.matches.size })
            assertTrue(content.days.flatMap { it.matches }.all { it.matchday == 8 })
            assertEquals(MatchdayStatus.FINISHED, content.status)
            assertEquals(Season(2026, 2027), content.season)
            assertEquals(fixedNow, content.lastUpdated)
            assertFalse(content.isRefreshing)
        }

    @Test
    fun `arrows switch matchdays`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()

        viewModel.onNextMatchday()
        runCurrent()

        val next = viewModel.content()
        assertEquals(9, next.matchday)
        assertEquals(MatchdayStatus.UPCOMING, next.status)
        assertEquals(
            listOf(LocalDate.of(2026, 10, 17), LocalDate.of(2026, 10, 18)),
            next.days.map { it.date }
        )

        viewModel.onPreviousMatchday()
        runCurrent()
        viewModel.onPreviousMatchday()
        runCurrent()

        assertEquals(7, viewModel.content().matchday)
        assertEquals(MatchdayStatus.FINISHED, viewModel.content().status)
    }

    @Test
    fun `arrows stop at the first and last matchday`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()

        repeat(10) {
            viewModel.onPreviousMatchday()
            runCurrent()
        }
        assertEquals(1, viewModel.content().matchday)
        assertFalse(viewModel.content().canGoPrevious)
        assertTrue(viewModel.content().canGoNext)

        repeat(40) {
            viewModel.onNextMatchday()
            runCurrent()
        }
        assertEquals(38, viewModel.content().matchday)
        assertTrue(viewModel.content().canGoPrevious)
        assertFalse(viewModel.content().canGoNext)
    }

    @Test
    fun `matchday without matches is Content with no days`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()

        viewModel.onNextMatchday()
        runCurrent()
        viewModel.onNextMatchday()
        runCurrent()

        val content = viewModel.content()
        assertEquals(10, content.matchday)
        assertTrue(content.days.isEmpty())
        assertNull(content.status)
        assertNull(content.firstDate)
    }

    @Test
    fun `without competition the matchday is derived from matches`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel(
                matchesConfig = config(),
                competitionConfig = config(failRefresh = RefreshException.Reason.NO_CONNECTION)
            )
            subscribe(viewModel)

            viewModel.events.test {
                advanceUntilIdle()

                val content = viewModel.content()
                assertEquals(9, content.matchday) // pierwsza kolejka z nierozegranymi meczami
                assertEquals(9, content.totalMatchdays) // najwyższa znana kolejka
                assertNull(content.season)
                expectNoEvents() // błąd ligi nie jest błędem ekranu
            }
        }

    @Test
    fun `failed refresh with data keeps Content and sends RefreshFailed`() =
        runTest(mainDispatcherRule.dispatcher) {
            val config = config(startEmpty = false)
            val viewModel = viewModel(config)
            subscribe(viewModel)
            advanceUntilIdle()

            viewModel.events.test {
                config.failRefresh = RefreshException.Reason.NO_CONNECTION
                viewModel.onRefresh()
                advanceUntilIdle()

                assertEquals(
                    MatchesEvent.RefreshFailed(RefreshException.Reason.NO_CONNECTION),
                    awaitItem()
                )
                val content = viewModel.content()
                assertFalse(content.isRefreshing)
                assertEquals(8, content.matchday)
                assertEquals(10, content.days.sumOf { it.matches.size })
            }
        }

    @Test
    fun `failed refresh without data shows Error and retry recovers`() =
        runTest(mainDispatcherRule.dispatcher) {
            val config = config(failRefresh = RefreshException.Reason.RATE_LIMITED)
            val viewModel = viewModel(config)
            subscribe(viewModel)

            viewModel.events.test {
                advanceUntilIdle()
                assertEquals(
                    MatchesUiState.Error(RefreshException.Reason.RATE_LIMITED),
                    viewModel.uiState.value
                )
                expectNoEvents()
            }

            config.failRefresh = null
            viewModel.onRetry()
            runCurrent()
            assertEquals(MatchesUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()
            assertEquals(8, viewModel.content().matchday)
        }

    @Test
    fun `selected matchday survives recreation`() = runTest(mainDispatcherRule.dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val first = viewModel(config(startEmpty = false), savedStateHandle = savedStateHandle)
        subscribe(first)
        advanceUntilIdle()
        first.onNextMatchday()
        runCurrent()

        val recreated = viewModel(config(startEmpty = false), savedStateHandle = savedStateHandle)
        subscribe(recreated)
        runCurrent()

        assertEquals(9, recreated.content().matchday)
    }

    @Test
    fun `refresh requested while refreshing is ignored`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()
        val start = currentTime

        viewModel.onRefresh()
        runCurrent()
        assertTrue(viewModel.content().isRefreshing)
        advanceTimeBy(400)
        viewModel.onRefresh()
        advanceUntilIdle()

        assertEquals(800, currentTime - start)
        assertFalse(viewModel.content().isRefreshing)
    }
}
