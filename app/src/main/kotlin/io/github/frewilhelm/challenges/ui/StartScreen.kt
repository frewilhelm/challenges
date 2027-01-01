package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.entryDates
import io.github.frewilhelm.challenges.core.isDone
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.core.progress
import io.github.frewilhelm.challenges.storage.ReadResult
import java.time.LocalDate

@Composable
fun StartScreen(
    challenges: List<Challenge>,
    problem: ReadResult?,
    today: LocalDate,
    padding: PaddingValues,
    onNew: () -> Unit,
    onOpen: (Challenge) -> Unit,
    onLog: (Challenge) -> Unit,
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
            }
        }
        when {
            problem != null -> Text(
                text = stringResource(
                    if (problem == ReadResult.TooNew) R.string.data_too_new else R.string.data_broken,
                ),
                modifier = Modifier.padding(16.dp),
            )
            challenges.isEmpty() -> Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.no_challenges), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onNew, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(stringResource(R.string.new_challenge))
                }
            }
            else -> LazyColumn(
                // The space at the bottom keeps the last card clear of the "Undo" message
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(challenges, key = { it.id }) { challenge ->
                    ChallengeCard(challenge, today, onOpen = { onOpen(challenge) }, onLog = { onLog(challenge) })
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(challenge: Challenge, today: LocalDate, onOpen: () -> Unit, onLog: () -> Unit) {
    val texts = rememberTexts()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.heightIn(min = 60.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(challenge.name, style = typography.titleMedium.copy(fontSize = 18.sp))
                    if (!challenge.isSingle) {
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontSize = typography.headlineSmall.fontSize, fontWeight = FontWeight.Bold)) {
                                    append(texts.amount(challenge.progress))
                                }
                                append(texts.ofTarget(challenge))
                            },
                            style = typography.bodyLarge.copy(lineHeight = typography.headlineSmall.lineHeight),
                        )
                    }
                }
                LogButton(challenge, today, onLog)
            }
            if (!challenge.isSingle) {
                Spacer(Modifier.height(11.dp))
                Bar(challenge, today, background = colors.surfaceContainer)
            }
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            ) {
                Text(
                    text = texts.state(challenge, today, colors),
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp),
                )
                texts.lastEntry(challenge, today)?.let {
                    Text(it, style = typography.bodyMedium, color = colors.onSurfaceVariant)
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
