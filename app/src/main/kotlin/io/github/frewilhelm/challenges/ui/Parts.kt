package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.progress
import java.time.LocalDate

// Parts that several screens use

/** The row at the top of every screen but the start screen. */
@Composable
fun Header(icon: Int, iconLabel: String, onIcon: () -> Unit, title: String?, buttons: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 8.dp),
    ) {
        IconButton(onClick = onIcon) { Icon(painterResource(icon), iconLabel) }
        Text(
            text = title ?: "",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).then(if (title != null) Modifier.semantics { heading() } else Modifier),
        )
        buttons()
    }
}

/** The three dots with a menu. Each item has a text and what it does. */
@Composable
fun MoreMenu(vararg items: Pair<String, () -> Unit>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((text, action) in items) {
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

/** "21 of 52 workouts", with the first number in [numberStyle] */
@Composable
fun Count(challenge: Challenge, numberStyle: TextStyle) {
    val texts = rememberTexts()
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontSize = numberStyle.fontSize, fontWeight = FontWeight.Bold)) {
                append(texts.amount(challenge.progress))
            }
            append(texts.ofTarget(challenge))
        },
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = numberStyle.lineHeight),
    )
}

/** How the challenge is going, with [right] on the other side or in a second line. */
@Composable
fun StateLine(challenge: Challenge, today: LocalDate, modifier: Modifier = Modifier, right: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = rememberTexts().state(challenge, today, MaterialTheme.colorScheme),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        right()
    }
}

@Composable
fun SmallText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
