package com.example.premierleagueapp.ui.start

import app.cash.turbine.test
import com.example.premierleagueapp.data.fake.FakeCompetitionRepository
import com.example.premierleagueapp.data.fake.FakeConfig
import com.example.premierleagueapp.data.fake.FakeMatchesRepository
import com.example.premierleagueapp.data.fake.FakeStandingsRepository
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
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

/**
 * Testy [StartViewModel] na prawdziwych fake'ach z wariantu `mock`
 * (kolejki 7 i 8 rozegrane, 9 zaplanowana; liga: kolejka 8 z 38, sezon 2026/27).
 * Każde repozytorium może dostać własny [FakeConfig], co pozwala sprawdzić częściowe błędy.
 * Opóźnienie odświeżania to 800 ms wirtualnego czasu.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fixedNow = Instant.parse("2026-10-05T10:00:00Z")
    private val warsaw = ZoneId.of("Europe/Warsaw")

    private fun config(
        startEmpty: Boolean = true,
        failRefresh: RefreshException.Reason? = null,
        now: Instant = fixedNow
    ) = FakeConfig(
        refreshDelay = 800.milliseconds,
        failRefresh = failRefresh,
        startEmpty = startEmpty,
        now = { now }
    )

    private fun viewModel(
        matchesConfig: FakeConfig = config(),
        standingsConfig: FakeConfig = matchesConfig,
        competitionConfig: FakeConfig = matchesConfig
    ) = StartViewModel(
        competitionRepository = FakeCompetitionRepository(competitionConfig),
        standingsRepository = FakeStandingsRepository(standingsConfig),
        matchesRepository = FakeMatchesRepository(matchesConfig),
        zone = warsaw
    )

    /** `uiState` startuje dopiero z subskrybentem (`WhileSubscribed`) – w teście trzyma go ten kolektor. */
    private fun TestScope.subscribe(viewModel: StartViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private fun StartViewModel.content() = uiState.value as StartUiState.Content

    @Test
    fun `empty start shows Loading then all sections`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        subscribe(viewModel)
        runCurrent()

        assertEquals(StartUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        val content = viewModel.content()
        assertEquals(8, content.currentMatchday)
        assertEquals(Season(2026, 2027), content.season)
        // Decyzja 20: najpóźniej rozegrane – WHU–SUN (4.10 17:30), potem mecze z 4.10 15:00 od największego id.
        assertEquals(listOf(810, 809, 808), content.recentResults.map { it.id })
        // Decyzja 21: najbliższe zaplanowane – trzy pierwsze mecze kolejki 9, jak na makiecie.
        assertEquals(listOf(901, 902, 903), content.upcoming.map { it.match.id })
        assertEquals(
            listOf(
                LocalDateTime.of(2026, 10, 17, 16, 0),
                LocalDateTime.of(2026, 10, 17, 18, 30),
                LocalDateTime.of(2026, 10, 18, 17, 30)
            ),
            content.upcoming.map { it.localKickoff }
        )
        assertEquals(listOf("ARS", "MCI", "LIV", "CHE", "AVL"), content.topStandings.map { it.team.tla })
        assertEquals(fixedNow, content.lastUpdated)
        assertFalse(content.isRefreshing)
    }

    @Test
    fun `all repositories refresh in parallel`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()
        val start = currentTime

        viewModel.onRefresh()
        runCurrent()
        assertTrue(viewModel.content().isRefreshing)

        advanceUntilIdle()

        // Trzy odświeżenia po 800 ms naraz, a nie jedno po drugim (2400 ms).
        assertEquals(800, currentTime - start)
        assertFalse(viewModel.content().isRefreshing)
    }

    @Test
    fun `standings failing on empty start shows matches and sends RefreshFailed`() =
        runTest(mainDispatcherRule.dispatcher) {
            val matchesConfig = config()
            val viewModel = viewModel(
                matchesConfig = matchesConfig,
                standingsConfig = config(failRefresh = RefreshException.Reason.NO_CONNECTION)
            )
            subscribe(viewModel)

            viewModel.events.test {
                advanceUntilIdle()

                assertEquals(
                    StartEvent.RefreshFailed(RefreshException.Reason.NO_CONNECTION),
                    awaitItem()
                )
                val content = viewModel.content()
                assertEquals(3, content.recentResults.size)
                assertEquals(3, content.upcoming.size)
                assertTrue(content.topStandings.isEmpty())
                assertEquals(fixedNow, content.lastUpdated)
            }
        }

    @Test
    fun `standings failing with data keeps Content and sends RefreshFailed`() =
        runTest(mainDispatcherRule.dispatcher) {
            val standingsConfig = config(startEmpty = false)
            val viewModel = viewModel(
                matchesConfig = config(startEmpty = false),
                standingsConfig = standingsConfig
            )
            subscribe(viewModel)
            advanceUntilIdle()

            viewModel.events.test {
                standingsConfig.failRefresh = RefreshException.Reason.UNKNOWN
                viewModel.onRefresh()
                advanceUntilIdle()

                assertEquals(StartEvent.RefreshFailed(RefreshException.Reason.UNKNOWN), awaitItem())
                val content = viewModel.content()
                assertFalse(content.isRefreshing)
                assertEquals(5, content.topStandings.size)
                assertEquals(3, content.recentResults.size)
            }
        }

    @Test
    fun `competition failure is ignored and matchday comes from matches`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = viewModel(
                matchesConfig = config(),
                competitionConfig = config(failRefresh = RefreshException.Reason.NO_CONNECTION)
            )
            subscribe(viewModel)

            viewModel.events.test {
                advanceUntilIdle()

                val content = viewModel.content()
                assertNull(content.season)
                // Decyzja 14: bez ligi bieżąca kolejka to pierwsza z meczem nierozegranym.
                assertEquals(9, content.currentMatchday)
                expectNoEvents()
            }
        }

    @Test
    fun `everything failing on empty start shows Error and retry recovers`() =
        runTest(mainDispatcherRule.dispatcher) {
            val config = config(failRefresh = RefreshException.Reason.RATE_LIMITED)
            val viewModel = viewModel(config)
            subscribe(viewModel)

            viewModel.events.test {
                advanceUntilIdle()
                assertEquals(
                    StartUiState.Error(RefreshException.Reason.RATE_LIMITED),
                    viewModel.uiState.value
                )
                expectNoEvents()
            }

            config.failRefresh = null
            viewModel.onRetry()
            runCurrent()
            assertEquals(StartUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()
            assertEquals(8, viewModel.content().currentMatchday)
        }

    @Test
    fun `with two failures the matches reason is reported`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(
            matchesConfig = config(failRefresh = RefreshException.Reason.NO_CONNECTION),
            standingsConfig = config(failRefresh = RefreshException.Reason.RATE_LIMITED)
        )
        subscribe(viewModel)
        advanceUntilIdle()

        assertEquals(StartUiState.Error(RefreshException.Reason.NO_CONNECTION), viewModel.uiState.value)
    }

    @Test
    fun `last updated is the older of matches and standings`() = runTest(mainDispatcherRule.dispatcher) {
        val hourAgo = fixedNow.minusSeconds(3_600)
        val viewModel = viewModel(
            matchesConfig = config(now = fixedNow),
            standingsConfig = config(now = hourAgo)
        )
        subscribe(viewModel)
        advanceUntilIdle()

        assertEquals(hourAgo, viewModel.content().lastUpdated)
    }

    @Test
    fun `refresh requested while refreshing is ignored`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(config(startEmpty = false))
        subscribe(viewModel)
        advanceUntilIdle()
        val start = currentTime

        viewModel.onRefresh()
        runCurrent()
        advanceTimeBy(400)
        viewModel.onRefresh()
        advanceUntilIdle()

        assertEquals(800, currentTime - start)
        assertFalse(viewModel.content().isRefreshing)
    }
}
