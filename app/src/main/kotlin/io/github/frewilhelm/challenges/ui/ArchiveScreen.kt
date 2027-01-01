package io.github.frewilhelm.challenges.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.isSingle
import java.time.LocalDate

@Composable
fun ArchiveScreen(
    challenges: List<Challenge>,
    today: LocalDate,
    padding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (Challenge) -> Unit,
    onRestore: (Challenge) -> Unit,
) {
    val texts = rememberTexts()
    val colors = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().padding(padding)) {
        Header(R.drawable.ic_back, stringResource(R.string.back), onBack, stringResource(R.string.archived)) {}
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (challenges.isEmpty()) {
                item { SmallText(stringResource(R.string.archived_none)) }
            }
            items(challenges, key = { it.id }) { challenge ->
                Card(
                    onClick = { onOpen(challenge) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(challenge.name, fontWeight = FontWeight.Medium)
                            SmallText(
                                if (challenge.isSingle) {
                                    texts.state(challenge, today, colors).text
                                } else {
                                    texts.progress(challenge)
                                },
                            )
                        }
                        val label = stringResource(R.string.restore_challenge, challenge.name)
                        TextButton(
                            onClick = { onRestore(challenge) },
                            modifier = Modifier.semantics { contentDescription = label },
                        ) { Text(stringResource(R.string.restore)) }
                    }
                }
            }
        }
    }
}
