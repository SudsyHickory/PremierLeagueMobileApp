package com.example.premierleagueapp.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.premierleagueapp.R
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.domain.model.StandingRow
import com.example.premierleagueapp.domain.model.Team
import com.example.premierleagueapp.ui.components.FullScreenError
import com.example.premierleagueapp.ui.components.LastUpdatedChip
import com.example.premierleagueapp.ui.components.LeagueTopBar
import com.example.premierleagueapp.ui.components.MatchListCard
import com.example.premierleagueapp.ui.components.MatchListCardSkeleton
import com.example.premierleagueapp.ui.components.ObserveAsEvents
import com.example.premierleagueapp.ui.components.PreviewMatches
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.components.SectionHeader
import com.example.premierleagueapp.ui.components.SkeletonBlock
import com.example.premierleagueapp.ui.components.refreshFailedRes
import com.example.premierleagueapp.ui.standings.StandingRowItem
import com.example.premierleagueapp.ui.standings.StandingsHeaderRow
import com.example.premierleagueapp.ui.standings.StandingsTableSkeleton
import com.example.premierleagueapp.ui.theme.PremierLeagueAppTheme
import java.time.Instant
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit


@Composable
fun StartRoute(
    onSeeAllMatches: () -> Unit,
    onSeeFullTable: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is StartEvent.RefreshFailed -> {
                val result = snackbarHostState.showSnackbar(
                    message = resources.getString(event.reason.refreshFailedRes()),
                    actionLabel = resources.getString(R.string.action_retry_short),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.onRefresh()
            }
        }
    }

    StartScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onSeeAllMatches = onSeeAllMatches,
        onSeeFullTable = onSeeFullTable,
        modifier = modifier
    )
}

@Composable
fun StartScreen(
    uiState: StartUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSeeAllMatches: () -> Unit,
    onSeeFullTable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            LeagueTopBar(
                subtitle = subtitle(uiState),
                actions = {
                    IconButton(
                        onClick = if (uiState is StartUiState.Error) onRetry else onRefresh,
                        enabled = uiState !is StartUiState.Loading &&
                            !(uiState is StartUiState.Content && uiState.isRefreshing)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (uiState) {
            StartUiState.Loading -> StartLoading(contentModifier)
            is StartUiState.Error -> FullScreenError(
                reason = uiState.reason,
                onRetry = onRetry,
                modifier = contentModifier
            )
            is StartUiState.Content -> StartContent(
                content = uiState,
                onRefresh = onRefresh,
                onSeeAllMatches = onSeeAllMatches,
                onSeeFullTable = onSeeFullTable,
                modifier = contentModifier
            )
        }
    }
}


@Composable
private fun subtitle(uiState: StartUiState): String = when (uiState) {
    StartUiState.Loading -> stringResource(R.string.loading_data)
    is StartUiState.Error -> stringResource(R.string.start_subtitle_no_data)
    is StartUiState.Content -> {
        val matchday = uiState.currentMatchday
        val season = uiState.season
        when {
            matchday != null && season != null -> stringResource(
                R.string.start_subtitle_matchday_season,
                matchday,
                season.startYear,
                season.endYear % 100
            )
            matchday != null -> stringResource(R.string.start_subtitle_matchday, matchday)
            else -> stringResource(R.string.start_subtitle)
        }
    }
}


@Composable
private fun StartContent(
    content: StartUiState.Content,
    onRefresh: () -> Unit,
    onSeeAllMatches: () -> Unit,
    onSeeFullTable: () -> Unit,
    modifier: Modifier = Modifier
) {
    PullToRefreshBox(
        isRefreshing = content.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "updated") {
                LastUpdatedChip(
                    lastUpdated = content.lastUpdated,
                    isRefreshing = content.isRefreshing
                )
            }
            item(key = "recent") {
                MatchesSection(
                    title = stringResource(R.string.start_section_recent),
                    matches = content.recentResults,
                    emptyText = stringResource(R.string.start_no_results),
                    onSeeAll = onSeeAllMatches
                )
            }
            item(key = "upcoming") {
                val labels = content.upcoming.associate { it.match.id to formatKickoffLabel(it.localKickoff) }
                MatchesSection(
                    title = stringResource(R.string.start_section_upcoming),
                    matches = content.upcoming.map { it.match },
                    emptyText = stringResource(R.string.start_no_upcoming),
                    onSeeAll = onSeeAllMatches,
                    kickoffLabel = { match -> labels.getValue(match.id) }
                )
            }
            item(key = "top5") {
                TopStandingsSection(
                    rows = content.topStandings,
                    onSeeFullTable = onSeeFullTable
                )
            }
        }
    }
}

@Composable
private fun MatchesSection(
    title: String,
    matches: List<Match>,
    emptyText: String,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    kickoffLabel: ((Match) -> String)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        SectionHeader(title)
        val footer = @Composable {
            CardLink(text = stringResource(R.string.start_see_all), onClick = onSeeAll)
        }
        if (matches.isEmpty()) {
            EmptySectionCard(text = emptyText, footer = footer)
        } else {
            MatchListCard(matches = matches, kickoffLabel = kickoffLabel, footer = footer)
        }
    }
}


@Composable
private fun TopStandingsSection(
    rows: List<StandingRow>,
    onSeeFullTable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        SectionHeader(stringResource(R.string.start_section_top5))
        val footer = @Composable {
            CardLink(text = stringResource(R.string.start_full_table), onClick = onSeeFullTable)
        }
        if (rows.isEmpty()) {
            EmptySectionCard(text = stringResource(R.string.start_no_standings), footer = footer)
        } else {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                StandingsHeaderRow()
                rows.forEach { row ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StandingRowItem(row = row, zone = null)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                footer()
            }
        }
    }
}

@Composable
private fun EmptySectionCard(
    text: String,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        footer()
    }
}


@Composable
private fun CardLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        TextButton(onClick = onClick) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}


@Composable
private fun StartLoading(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.padding(16.dp)
    ) {
        SkeletonBlock(
            modifier = Modifier.size(width = 180.dp, height = 28.dp),
            shape = RoundedCornerShape(8.dp)
        )
        repeat(2) {
            SkeletonBlock(Modifier.size(width = 120.dp, height = 12.dp))
            MatchListCardSkeleton(rowCount = START_MATCHES_LIMIT)
            Spacer(Modifier.height(4.dp))
        }
        SkeletonBlock(Modifier.size(width = 120.dp, height = 12.dp))
        StandingsTableSkeleton(rowCount = START_TOP_STANDINGS)
    }
}


private val previewTeams = listOf(
    Team(57, "Arsenal", "Arsenal", "ARS"),
    Team(65, "Manchester City", "Man City", "MCI"),
    Team(64, "Liverpool", "Liverpool", "LIV"),
    Team(61, "Chelsea", "Chelsea", "CHE"),
    Team(58, "Aston Villa", "Aston Villa", "AVL")
)

private val PreviewContent = StartUiState.Content(
    currentMatchday = 8,
    season = Season(2026, 2027),
    recentResults = listOf(PreviewMatches.finished, PreviewMatches.draw),
    upcoming = listOf(UpcomingMatch(PreviewMatches.scheduled, LocalDateTime.of(2026, 10, 17, 16, 0))),
    topStandings = previewTeams.mapIndexed { index, team ->
        StandingRow(position = index + 1, team = team, played = 8, goalDifference = 12 - 2 * index, points = 20 - index)
    },
    isRefreshing = false,
    lastUpdated = Instant.now().minus(4, ChronoUnit.MINUTES)
)

@Composable
private fun PreviewScreen(uiState: StartUiState) {
    PremierLeagueAppTheme {
        StartScreen(
            uiState = uiState,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onSeeAllMatches = {},
            onSeeFullTable = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun StartContentPreview() = PreviewScreen(PreviewContent)

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun StartRefreshingPreview() = PreviewScreen(PreviewContent.copy(isRefreshing = true))

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun StartEmptySectionsPreview() = PreviewScreen(
    PreviewContent.copy(upcoming = emptyList(), topStandings = emptyList())
)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun StartLoadingPreview() = PreviewScreen(StartUiState.Loading)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun StartErrorPreview() = PreviewScreen(StartUiState.Error(RefreshException.Reason.NO_CONNECTION))
