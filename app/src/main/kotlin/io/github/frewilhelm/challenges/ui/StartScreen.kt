package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.entryDates
import io.github.frewilhelm.challenges.core.isDone
import io.github.frewilhelm.challenges.core.isFinished
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.storage.ReadResult
import java.time.LocalDate

@Composable
fun StartScreen(
    challenges: List<Challenge>,
    problem: ReadResult?,
    archivedCount: Int,
    today: LocalDate,
    padding: PaddingValues,
    listState: LazyListState,
    onNew: () -> Unit,
    onOpenArchive: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpen: (Challenge) -> Unit,
    onLog: (Challenge) -> Unit,
    onArchive: (Challenge) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(padding)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = rememberTexts().dayAndWeekday(today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (problem == null) {
                IconButton(onClick = onNew) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_challenge))
                }
                MoreMenu(
                    stringResource(R.string.archived_count, archivedCount) to onOpenArchive,
                    stringResource(R.string.export) to onExport,
                    stringResource(R.string.import_) to onImport,
                )
            }
        }
        when {
            // No import here, because it would replace data that is fine
            problem == ReadResult.TooNew -> Text(stringResource(R.string.data_too_new), Modifier.padding(16.dp))
            problem != null -> Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.data_broken))
                Button(onClick = onImport, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(stringResource(R.string.import_))
                }
            }
            challenges.isEmpty() -> Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.no_challenges), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onNew, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(stringResource(R.string.new_challenge))
                }
            }
            else -> LazyColumn(
                state = listState,
                // The space at the bottom keeps the last card clear of the "Undo" message
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(challenges, key = { it.id }) { challenge ->
                    ChallengeCard(
                        challenge = challenge,
                        today = today,
                        onOpen = { onOpen(challenge) },
                        onLog = { onLog(challenge) },
                        onArchive = { onArchive(challenge) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: Challenge,
    today: LocalDate,
    onOpen: () -> Unit,
    onLog: () -> Unit,
    onArchive: () -> Unit,
) {
    val finished = challenge.isFinished(today)
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        // "Archive" brings its own space below it
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (finished) 0.dp else 16.dp)) {
            Row(Modifier.heightIn(min = 60.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(challenge.name, style = typography.titleMedium.copy(fontSize = 18.sp))
                    if (!challenge.isSingle) {
                        Count(challenge, numberStyle = typography.headlineSmall)
                    }
                }
                LogButton(challenge, today, onLog)
            }
            if (!challenge.isSingle) {
                Spacer(Modifier.height(11.dp))
                Bar(challenge, today, background = colors.surfaceContainer)
            }
            StateLine(challenge, today, Modifier.padding(top = if (finished) 0.dp else 7.dp)) {
                if (finished) {
                    val label = stringResource(R.string.archive_challenge, challenge.name)
                    TextButton(
                        onClick = onArchive,
                        contentPadding = PaddingValues(start = 12.dp),
                        modifier = Modifier.semantics { contentDescription = label },
                    ) {
                        Text(stringResource(R.string.archive))
                    }
                } else {
                    rememberTexts().lastEntry(challenge, today)?.let { SmallText(it) }
                }
            }
        }
    }
}

/** Logs 1 or asks for the amount, or shows that a target of 1 is done. */
@Composable
private fun LogButton(challenge: Challenge, today: LocalDate, onLog: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val done = challenge.isDone

    if (challenge.isSingle && done) {
        Surface(shape = shape, color = colors.primary, modifier = Modifier.size(60.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_check), null) }
        }
        return
    }
    if (today !in challenge.entryDates(today)) return

    val label = stringResource(
        when {
            challenge.isSingle -> R.string.mark_done
            challenge.isMeasured -> R.string.log_amount
            else -> R.string.log_one
        },
        challenge.name,
    )
    Surface(
        onClick = onLog,
        shape = shape,
        color = when {
            challenge.isSingle -> Color.Transparent
            done -> colors.secondaryContainer
            else -> colors.primary
        },
        contentColor = if (done) colors.onSecondaryContainer else colors.onPrimary,
        border = if (challenge.isSingle) BorderStroke(2.5.dp, colors.outline) else null,
        modifier = Modifier.size(60.dp).semantics { contentDescription = label },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.clearAndSetSemantics { }) {
            when {
                challenge.isSingle -> Unit
                challenge.isMeasured -> Icon(painterResource(R.drawable.ic_add), null)
                else -> Text(
                    text = stringResource(R.string.plus_one),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
