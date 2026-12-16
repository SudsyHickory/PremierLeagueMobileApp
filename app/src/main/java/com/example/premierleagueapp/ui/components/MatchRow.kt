package com.example.premierleagueapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.premierleagueapp.R
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.Team
import com.example.premierleagueapp.ui.theme.PremierLeagueAppTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val RowHeight = 48.dp
private val CenterWidth = 56.dp
private val kickoffTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")


/**
 * Wiersz meczu: herby, nazwy drużyn i środek z wynikiem, godziną albo „przeł.”.
 * Z [kickoffLabel] (data i godzina nad wierszem, np. na ekranie Start) środek meczu bez wyniku
 * pokazuje „vs”, bo godzina jest już w etykiecie (decyzja 26).
 */
@Composable
fun MatchRow(
    match: Match,
    modifier: Modifier = Modifier,
    kickoffLabel: String? = null,
    zone: ZoneId = ZoneId.systemDefault()
) {
    Column(modifier.padding(horizontal = 16.dp)) {
        if (kickoffLabel != null) {
            Text(
                text = kickoffLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(RowHeight)
        ) {
            TeamBadge(team = match.homeTeam)
            Spacer(Modifier.width(8.dp))
            TeamName(match.homeTeam, TextAlign.Start, Modifier.weight(1f))
            MatchCenter(
                match = match,
                zone = zone,
                showVersus = kickoffLabel != null,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            TeamName(match.awayTeam, TextAlign.End, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            TeamBadge(team = match.awayTeam)
        }
    }
}

@Composable
private fun TeamName(team: Team, textAlign: TextAlign, modifier: Modifier = Modifier) {
    Text(
        text = team.shortName,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun MatchCenter(
    match: Match,
    zone: ZoneId,
    showVersus: Boolean,
    modifier: Modifier = Modifier
) {
    val homeScore = match.homeScore
    val awayScore = match.awayScore
    val hasScore = homeScore != null && awayScore != null
    val text = when {
        homeScore != null && awayScore != null -> stringResource(R.string.match_score, homeScore, awayScore)
        match.status == MatchStatus.POSTPONED -> stringResource(R.string.match_postponed)
        showVersus -> stringResource(R.string.match_versus)
        else -> kickoffTimeFormatter.format(match.kickoff.atZone(zone))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .widthIn(min = CenterWidth)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = if (hasScore) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (hasScore) FontWeight.Bold else FontWeight.Medium,
            color = if (hasScore) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Karta z listą meczów oddzielonych liniami.
 *
 * @param kickoffLabel etykieta nad wierszem danego meczu (np. „sob 17.10 • 16:00”); `null` – bez etykiet
 * @param footer treść pod ostatnim wierszem, oddzielona linią (np. link „Zobacz wszystkie”)
 */
@Composable
fun MatchListCard(
    matches: List<Match>,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
    kickoffLabel: ((Match) -> String)? = null,
    footer: (@Composable () -> Unit)? = null
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        matches.forEachIndexed { index, match ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MatchRow(match = match, zone = zone, kickoffLabel = kickoffLabel?.invoke(match))
        }
        if (footer != null) {
            if (matches.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            footer()
        }
    }
}

@Composable
fun MatchListCardSkeleton(
    modifier: Modifier = Modifier,
    rowCount: Int = 3
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        repeat(rowCount) { index ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MatchRowSkeleton()
        }
    }
}

@Composable
fun MatchRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .height(RowHeight)
            .padding(horizontal = 16.dp)
    ) {
        SkeletonBlock(Modifier.size(28.dp), shape = CircleShape)
        Spacer(Modifier.width(8.dp))
        SkeletonBlock(Modifier.size(width = 72.dp, height = 12.dp))
        Spacer(Modifier.weight(1f))
        SkeletonBlock(Modifier.size(width = CenterWidth, height = 24.dp), shape = RoundedCornerShape(6.dp))
        Spacer(Modifier.weight(1f))
        SkeletonBlock(Modifier.size(width = 72.dp, height = 12.dp))
        Spacer(Modifier.width(8.dp))
        SkeletonBlock(Modifier.size(28.dp), shape = CircleShape)
    }
}

internal object PreviewMatches {
    private val ars = Team(57, "Arsenal", "Arsenal", "ARS")
    private val che = Team(61, "Chelsea", "Chelsea", "CHE")
    private val liv = Team(64, "Liverpool", "Liverpool", "LIV")
    private val tot = Team(73, "Tottenham Hotspur", "Tottenham", "TOT")
    private val new = Team(67, "Newcastle United", "Newcastle", "NEW")
    private val mun = Team(66, "Manchester United", "Man United", "MUN")

    val finished = Match(801, 8, Instant.parse("2026-10-03T11:30:00Z"), MatchStatus.FINISHED, ars, che, 2, 1)
    val draw = Match(802, 8, Instant.parse("2026-10-03T14:00:00Z"), MatchStatus.FINISHED, liv, tot, 0, 0)
    val scheduled = Match(901, 9, Instant.parse("2026-10-17T14:00:00Z"), MatchStatus.SCHEDULED, new, mun)
    val postponed = Match(902, 9, Instant.parse("2026-10-17T16:30:00Z"), MatchStatus.POSTPONED, ars, liv)
}

@Preview(showBackground = true)
@Composable
private fun MatchListCardPreview() {
    PremierLeagueAppTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MatchListCard(
                matches = listOf(
                    PreviewMatches.finished,
                    PreviewMatches.draw,
                    PreviewMatches.scheduled,
                    PreviewMatches.postponed
                )
            )
            OutlinedCard {
                MatchRow(match = PreviewMatches.scheduled, kickoffLabel = "sob 17.10 • 16:00")
            }
            MatchListCardSkeleton(rowCount = 2)
        }
    }
}
