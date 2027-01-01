package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.Field
import io.github.frewilhelm.challenges.core.ONE
import io.github.frewilhelm.challenges.core.entryDates
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.core.parseAmount
import io.github.frewilhelm.challenges.core.problems
import java.time.LocalDate

/** Asks for the amount, date and note of a new entry, or changes [entry]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrySheet(
    challenge: Challenge,
    entry: Entry?,
    today: LocalDate,
    onClose: () -> Unit,
    onSave: (EntryInput) -> Unit,
    onDelete: () -> Unit,
) {
    val texts = rememberTexts()
    val allowed = challenge.entryDates(today)
    var amount by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val text = when {
            entry != null -> texts.amountToEdit(entry.amount)
            challenge.isMeasured && !challenge.isSingle -> ""
            else -> texts.amountToEdit(ONE)
        }
        // All of it is selected, so that typing replaces it
        mutableStateOf(TextFieldValue(text, TextRange(0, text.length)))
    }
    var date by rememberSaveable { mutableStateOf(entry?.date ?: allowed.endInclusive) }
    var note by rememberSaveable { mutableStateOf(entry?.note ?: "") }
    var saveTried by rememberSaveable { mutableStateOf(false) }

    val input = EntryInput(parseAmount(amount.text), date, note)
    val problems = input.problems(allowed, oldDate = entry?.date)
    fun problem(field: Field) = problems[field]?.takeIf { saveTried }?.let { texts.problem(field, it) }

    @Composable
    fun Amount(modifier: Modifier) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = {
                Text(
                    if (challenge.unit.isEmpty()) {
                        stringResource(R.string.amount)
                    } else {
                        stringResource(R.string.amount_in, texts.unit(challenge.unit))
                    },
                )
            },
            singleLine = true,
            isError = problem(Field.Amount) != null,
            supportingText = problem(Field.Amount)?.let { { Text(it) } },
            keyboardOptions = keyboard(number = true),
            modifier = modifier.fillMaxWidth().focusRequester(focus),
        )
    }

    @Composable
    fun Date(modifier: Modifier) = DateField(
        label = stringResource(R.string.date),
        date = date,
        allowed = allowed,
        onPick = { date = it },
        problem = problem(Field.Date),
        modifier = modifier,
    )

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (entry == null) R.string.new_entry else R.string.edit_entry),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (entry != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (challenge.isSingle) {
                Date(Modifier)
            } else {
                SideBySide(first = { Amount(it) }, second = { Date(it) })
            }
            FormField(
                label = stringResource(R.string.note),
                value = note,
                onChange = { note = it },
                problem = problem(Field.Note),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
                Button(onClick = { if (problems.isEmpty()) onSave(input) else saveTried = true }) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
