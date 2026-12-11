package com.example.premierleagueapp.ui.matches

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.premierleagueapp.R
import com.example.premierleagueapp.domain.model.RefreshException
import com.example.premierleagueapp.ui.components.FullScreenError
import com.example.premierleagueapp.ui.components.LastUpdatedChip
import com.example.premierleagueapp.ui.components.LeagueTopBar
import com.example.premierleagueapp.ui.components.MatchListCard
import com.example.premierleagueapp.ui.components.MatchListCardSkeleton
import com.example.premierleagueapp.ui.components.ObserveAsEvents
import com.example.premierleagueapp.ui.components.PreviewMatches
import com.example.premierleagueapp.ui.components.Season
import com.example.premierleagueapp.ui.components.SkeletonBlock
import com.example.premierleagueapp.ui.components.refreshFailedRes
import com.example.premierleagueapp.ui.theme.PremierLeagueAppTheme
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit


@Composable
fun MatchesRoute(
    modifier: Modifier = Modifier,
    viewModel: MatchesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is MatchesEvent.RefreshFailed -> {
                val result = snackbarHostState.showSnackbar(
                    message = resources.getString(event.reason.refreshFailedRes()),
                    actionLabel = resources.getString(R.string.action_retry_short),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.onRefresh()
            }
        }
    }

    MatchesScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onPreviousMatchday = viewModel::onPreviousMatchday,
        onNextMatchday = viewModel::onNextMatchday,
        modifier = modifier
    )
}


@Composable
fun MatchesScreen(
    uiState: MatchesUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPreviousMatchday: () -> Unit,
    onNextMatchday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            LeagueTopBar(
                subtitle = subtitle(uiState),
                actions = {
                    IconButton(
                        onClick = if (uiState is MatchesUiState.Error) onRetry else onRefresh,
                        enabled = uiState !is MatchesUiState.Loading &&
                            !(uiState is MatchesUiState.Content && uiState.isRefreshing)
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
            MatchesUiState.Loading -> MatchesLoading(contentModifier)
            is MatchesUiState.Error -> FullScreenError(
                reason = uiState.reason,
                onRetry = onRetry,
                modifier = contentModifier
            )
            is MatchesUiState.Content -> MatchesContent(
                content = uiState,
                onRefresh = onRefresh,
                onPreviousMatchday = onPreviousMatchday,
                onNextMatchday = onNextMatchday,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun subtitle(uiState: MatchesUiState): String {
    val season = (uiState as? MatchesUiState.Content)?.season
    return if (season != null) {
        stringResource(R.string.matches_subtitle_season, season.startYear, season.endYear % 100)
    } else {
        stringResource(R.string.matches_subtitle)
    }
}

@Composable
private fun MatchesContent(
    content: MatchesUiState.Content,
    onRefresh: () -> Unit,
    onPreviousMatchday: () -> Unit,
    onNextMatchday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        MatchdayHeader(
            content = content,
            onPreviousMatchday = onPreviousMatchday,
            onNextMatchday = onNextMatchday,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        PullToRefreshBox(
            isRefreshing = content.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "updated") {
                    LastUpdatedChip(
                        lastUpdated = content.lastUpdated,
                        isRefreshing = content.isRefreshing
                    )
                }
                if (content.days.isEmpty()) {
                    item(key = "empty") { EmptyMatchday() }
                }
                content.days.forEach { day ->
                    item(key = "day-${day.date}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayHeader(day.date)
                            MatchListCard(matches = day.matches)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun MatchdayHeader(
    content: MatchesUiState.Content,
    onPreviousMatchday: () -> Unit,
    onNextMatchday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onPreviousMatchday, enabled = content.canGoPrevious) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.matchday_previous)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.matchday_title, content.matchday),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                matchdayDescription(content)?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            IconButton(onClick = onNextMatchday, enabled = content.canGoNext) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.matchday_next)
                )
            }
        }
    }
}


@Composable
private fun matchdayDescription(content: MatchesUiState.Content): String? {
    val first = content.firstDate ?: return null
    val last = content.lastDate ?: return null
    val status = content.status ?: return null
    return stringResource(
        R.string.matchday_dates_status,
        formatDateRange(first, last),
        stringResource(status.labelRes())
    )
}

@Composable
private fun DayHeader(date: LocalDate, modifier: Modifier = Modifier) {
    Text(
        text = formatDayHeader(date),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun EmptyMatchday(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.matchday_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp)
    )
}

@Composable
private fun MatchesLoading(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.padding(16.dp)
    ) {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(16.dp)
        )
        Text(
            text = stringResource(R.string.loading_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SkeletonBlock(Modifier.size(width = 160.dp, height = 12.dp))
        MatchListCardSkeleton(rowCount = 4)
        Spacer(Modifier.height(4.dp))
        SkeletonBlock(Modifier.size(width = 160.dp, height = 12.dp))
        MatchListCardSkeleton(rowCount = 3)
    }
}

private fun MatchdayStatus.labelRes(): Int = when (this) {
    MatchdayStatus.UPCOMING -> R.string.matchday_status_upcoming
    MatchdayStatus.IN_PROGRESS -> R.string.matchday_status_in_progress
    MatchdayStatus.FINISHED -> R.string.matchday_status_finished
}

private val PreviewContent = MatchesUiState.Content(
    matchday = 8,
    totalMatchdays = 38,
    days = listOf(
        MatchDay(LocalDate.of(2026, 10, 3), listOf(PreviewMatches.finished, PreviewMatches.draw)),
        MatchDay(LocalDate.of(2026, 10, 4), listOf(PreviewMatches.finished))
    ),
    status = MatchdayStatus.FINISHED,
    isRefreshing = false,
    lastUpdated = Instant.now().minus(4, ChronoUnit.MINUTES),
    season = Season(2026, 2027)
)

@Composable
private fun PreviewScreen(uiState: MatchesUiState) {
    PremierLeagueAppTheme {
        MatchesScreen(
            uiState = uiState,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onPreviousMatchday = {},
            onNextMatchday = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesContentPreview() = PreviewScreen(PreviewContent)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesUpcomingPreview() = PreviewScreen(
    PreviewContent.copy(
        matchday = 9,
        days = listOf(
            MatchDay(
                LocalDate.of(2026, 10, 17),
                listOf(PreviewMatches.scheduled, PreviewMatches.postponed)
            )
        ),
        status = MatchdayStatus.UPCOMING
    )
)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesEmptyMatchdayPreview() = PreviewScreen(
    PreviewContent.copy(matchday = 1, days = emptyList(), status = null)
)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesRefreshingPreview() = PreviewScreen(PreviewContent.copy(isRefreshing = true))

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesLoadingPreview() = PreviewScreen(MatchesUiState.Loading)

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MatchesErrorPreview() = PreviewScreen(
    MatchesUiState.Error(RefreshException.Reason.NO_CONNECTION)
)
