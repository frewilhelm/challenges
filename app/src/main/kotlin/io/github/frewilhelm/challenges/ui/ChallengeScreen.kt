package io.github.frewilhelm.challenges.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.isDone
import io.github.frewilhelm.challenges.core.isFinished
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import java.time.LocalDate

/** How many entries are shown at first */
private const val FEW = 5

/** What can be done on the screen of a challenge. */
class ChallengeActions(
    val back: () -> Unit,
    val edit: () -> Unit,
    /** Logs 1 for today */
    val logOne: () -> Unit,
    val addEntry: () -> Unit,
    val editEntry: (Entry) -> Unit,
    val setArchived: (Boolean) -> Unit,
    val delete: () -> Unit,
)

@Composable
fun ChallengeScreen(challenge: Challenge, today: LocalDate, padding: PaddingValues, actions: ChallengeActions) {
    val typography = MaterialTheme.typography
    var showAll by rememberSaveable(challenge.id) { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    val entries = remember(challenge.entries) {
        challenge.entries.sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.id })
    }
    BackHandler(onBack = actions.back)

    Column(Modifier.fillMaxSize().padding(padding)) {
        Header(R.drawable.ic_back, stringResource(R.string.back), actions.back, title = null) {
            IconButton(onClick = actions.edit) {
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_challenge))
            }
            MoreMenu(
                stringResource(if (challenge.archived) R.string.restore else R.string.archive) to
                    { actions.setArchived(!challenge.archived) },
                stringResource(R.string.delete) to { askDelete = true },
            )
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
            item {
                Text(
                    text = challenge.name,
                    style = typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                if (!challenge.isSingle) {
                    Spacer(Modifier.height(4.dp))
                    Count(challenge, numberStyle = typography.displayMedium)
                    Spacer(Modifier.height(11.dp))
                    Bar(challenge, today, background = MaterialTheme.colorScheme.surface)
                }
                StateLine(challenge, today, Modifier.padding(top = 7.dp)) {
                    rememberTexts().daysLeft(challenge, today)?.let { SmallText(it) }
                }
                Buttons(challenge, today, actions)
            }
            if (challenge.milestones.isNotEmpty()) {
                item { Heading(R.string.milestones) }
                itemsIndexed(challenge.milestones) { _, milestone ->
                    val texts = rememberTexts()
                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                    append("${texts.amount(milestone.target)} ${texts.unit(challenge.unit)}".trimEnd())
                                }
                                append(stringResource(R.string.milestone_by, texts.day(milestone.date, today)))
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        )
                        Text(texts.state(challenge, milestone, today))
                    }
                }
            }
            item { Heading(R.string.entries) }
            if (entries.isEmpty()) {
                item { SmallText(stringResource(R.string.entries_none)) }
            }
            val shown = if (showAll) entries else entries.take(FEW)
            itemsIndexed(shown, key = { _, entry -> entry.id }) { index, entry ->
                EntryRow(
                    challenge = challenge,
                    entry = entry,
                    today = today,
                    first = index == 0,
                    last = index == shown.lastIndex,
                    onClick = { actions.editEntry(entry) },
                )
            }
            if (shown.size < entries.size) {
                item {
                    TextButton(onClick = { showAll = true }) {
                        Text(stringResource(R.string.entries_all, entries.size))
                    }
                }
            }
        }
    }

    if (askDelete) {
        DeleteQuestion(challenge, onClose = { askDelete = false }, onDelete = actions.delete)
    }
}

/** What can be logged depends on the challenge. Nothing before its start. */
@Composable
private fun Buttons(challenge: Challenge, today: LocalDate, actions: ChallengeActions) {
    val started = today >= challenge.start
    val over = today > challenge.end
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 12.dp),
    ) {
        if (started && !(challenge.isSingle && challenge.isDone)) {
            val text = when {
                challenge.isSingle && over -> stringResource(R.string.mark_done_late)
                challenge.isSingle -> stringResource(R.string.mark_done_button)
                over -> stringResource(R.string.log_late)
                challenge.isMeasured ->
                    stringResource(R.string.log_unit, rememberTexts().unit(challenge.unit))
                else -> stringResource(R.string.log_one_button)
            }
            // After the end there is no "today" within the challenge, so the date is asked for
            val asks = over || (challenge.isMeasured && !challenge.isSingle)
            val onClick = if (asks) actions.addEntry else actions.logOne
            if (challenge.isDone) {
                FilledTonalButton(onClick = onClick) { Text(text) }
            } else {
                Button(onClick = onClick) { Text(text) }
            }
            if (!asks && !challenge.isSingle) {
                FilledTonalButton(onClick = actions.addEntry) { Text(stringResource(R.string.log_other)) }
            }
        }
        if (challenge.isFinished(today) && !challenge.archived) {
            FilledTonalButton(onClick = { actions.setArchived(true) }) { Text(stringResource(R.string.archive)) }
        }
        if (challenge.archived) {
            FilledTonalButton(onClick = { actions.setArchived(false) }) { Text(stringResource(R.string.restore)) }
        }
    }
}

@Composable
private fun Heading(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun EntryRow(
    challenge: Challenge,
    entry: Entry,
    today: LocalDate,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val texts = rememberTexts()
    val top = if (first) 20.dp else 6.dp
    val bottom = if (last) 20.dp else 6.dp
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp)
            .clip(shape)
            .clickable(onClickLabel = stringResource(R.string.edit_entry), onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(texts.shortDay(entry.date, today), fontWeight = FontWeight.Medium)
                if (entry.note.isNotEmpty()) SmallText(entry.note)
            }
            if (!challenge.isSingle) Text(stringResource(R.string.entry_amount, texts.amount(entry.amount)))
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DeleteQuestion(challenge: Challenge, onClose: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.delete_question)) },
        text = { Text(rememberTexts().deleteQuestion(challenge)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onClose()
                    onDelete()
                },
            ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}
