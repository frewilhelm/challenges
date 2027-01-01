package io.github.frewilhelm.challenges.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.ChallengeInput
import io.github.frewilhelm.challenges.core.Field
import io.github.frewilhelm.challenges.core.MEASURED_UNITS
import io.github.frewilhelm.challenges.core.MilestoneInput
import io.github.frewilhelm.challenges.core.parseAmount
import io.github.frewilhelm.challenges.core.problems
import java.io.Serializable
import java.time.LocalDate
import kotlinx.coroutines.launch

/** What is typed in the form. Serializable, so that Android can keep it when the phone is turned. */
private data class Draft(
    val name: String,
    val target: String,
    /** One of [MEASURED_UNITS], or null for an own word */
    val measured: String?,
    val ownUnit: String,
    val start: LocalDate,
    val end: LocalDate,
    val milestones: List<MilestoneDraft>,
) : Serializable {
    fun toInput() = ChallengeInput(
        name = name,
        target = parseAmount(target),
        unit = measured ?: ownUnit,
        start = start,
        end = end,
        milestones = milestones.map { MilestoneInput(parseAmount(it.target), it.date) },
    )
}

private data class MilestoneDraft(val target: String, val date: LocalDate?) : Serializable

private fun draftOf(challenge: Challenge?, today: LocalDate, texts: Texts) = Draft(
    name = challenge?.name ?: "",
    target = challenge?.let { texts.amountToEdit(it.target) } ?: "",
    measured = challenge?.unit?.takeIf { it in MEASURED_UNITS },
    ownUnit = challenge?.unit?.takeIf { it !in MEASURED_UNITS } ?: "",
    start = challenge?.start ?: today,
    end = challenge?.end ?: today.withMonth(12).withDayOfMonth(31),
    milestones = challenge?.milestones.orEmpty().map { MilestoneDraft(texts.amountToEdit(it.target), it.date) },
)

/** Creates a challenge, or changes [challenge]. */
@Composable
fun ChallengeForm(
    challenge: Challenge?,
    today: LocalDate,
    padding: PaddingValues,
    onClose: () -> Unit,
    onSave: (ChallengeInput) -> Unit,
) {
    val texts = rememberTexts()
    val original = rememberSaveable { draftOf(challenge, today, texts) }
    var draft by rememberSaveable { mutableStateOf(original) }
    var saveTried by rememberSaveable { mutableStateOf(false) }
    var askDiscard by rememberSaveable { mutableStateOf(false) }

    val problems = if (saveTried) draft.toInput().problems() else emptyMap()
    fun problem(field: Field) = problems[field]?.let { texts.problem(field, it) }

    val scope = rememberCoroutineScope()
    val places = remember { mutableMapOf<Field, BringIntoViewRequester>() }
    fun Modifier.place(field: Field) = bringIntoViewRequester(places.getOrPut(field) { BringIntoViewRequester() })

    val close: () -> Unit = { if (draft == original) onClose() else askDiscard = true }
    val save: () -> Unit = {
        val input = draft.toInput()
        val first = input.problems().keys.firstOrNull()
        if (first == null) {
            onSave(input)
        } else {
            saveTried = true
            scope.launch { places[first]?.bringIntoView() }
        }
    }
    BackHandler(onBack = close)

    Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.heightIn(min = 64.dp).padding(start = 4.dp, end = 16.dp),
        ) {
            IconButton(onClick = close) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close))
            }
            Text(
                text = stringResource(if (challenge == null) R.string.new_challenge else R.string.edit_challenge),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Button(onClick = save) { Text(stringResource(R.string.save)) }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
        ) {
            FormField(
                label = stringResource(R.string.name),
                value = draft.name,
                onChange = { draft = draft.copy(name = it) },
                problem = problem(Field.Name),
                modifier = Modifier.place(Field.Name),
            )
            FormField(
                label = stringResource(R.string.target),
                value = draft.target,
                onChange = { draft = draft.copy(target = it) },
                problem = problem(Field.Target),
                number = true,
                modifier = Modifier.place(Field.Target),
            )
            UnitFields(
                draft = draft,
                onChange = { draft = it },
                problem = problem(Field.Unit),
                modifier = Modifier.place(Field.Unit),
            )
            val anyDate = today.minusYears(10)..today.plusYears(50)
            SideBySide(
                first = { modifier ->
                    DateField(
                        label = stringResource(R.string.start),
                        date = draft.start,
                        allowed = anyDate,
                        onPick = { draft = draft.copy(start = it) },
                        problem = problem(Field.Start),
                        modifier = modifier.place(Field.Start),
                    )
                },
                second = { modifier ->
                    DateField(
                        label = stringResource(R.string.end),
                        date = draft.end,
                        allowed = anyDate,
                        onPick = { draft = draft.copy(end = it) },
                        problem = problem(Field.End),
                        modifier = modifier.place(Field.End),
                    )
                },
            )
            Text(
                text = stringResource(R.string.milestones),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() },
            )
            draft.milestones.forEachIndexed { index, milestone ->
                fun change(new: MilestoneDraft) {
                    draft = draft.copy(milestones = draft.milestones.toMutableList().also { it[index] = new })
                }
                Row(verticalAlignment = Alignment.Top) {
                    SideBySide(
                        modifier = Modifier.weight(1f),
                        first = { modifier ->
                            FormField(
                                label = stringResource(R.string.target),
                                value = milestone.target,
                                onChange = { change(milestone.copy(target = it)) },
                                problem = problem(Field.MilestoneTarget(index)),
                                number = true,
                                modifier = modifier.place(Field.MilestoneTarget(index)),
                            )
                        },
                        second = { modifier ->
                            DateField(
                                label = stringResource(R.string.milestone_date),
                                date = milestone.date,
                                allowed = draft.start..maxOf(draft.start, draft.end),
                                onPick = { change(milestone.copy(date = it)) },
                                problem = problem(Field.MilestoneDate(index)),
                                modifier = modifier.place(Field.MilestoneDate(index)),
                            )
                        },
                    )
                    IconButton(
                        onClick = { draft = draft.copy(milestones = draft.milestones.filterIndexed { i, _ -> i != index }) },
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            stringResource(R.string.remove_milestone, index + 1),
                        )
                    }
                }
            }
            FilledTonalButton(
                onClick = { draft = draft.copy(milestones = draft.milestones + MilestoneDraft("", null)) },
            ) {
                Text(stringResource(R.string.add_milestone))
            }
        }
    }

    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(stringResource(R.string.discard_question)) },
            text = { Text(stringResource(R.string.discard_text)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.discard)) } },
            dismissButton = {
                TextButton(onClick = { askDiscard = false }) { Text(stringResource(R.string.keep_editing)) }
            },
        )
    }
}

@Composable
private fun UnitFields(draft: Draft, onChange: (Draft) -> Unit, problem: String?, modifier: Modifier) {
    val texts = rememberTexts()
    Column(modifier) {
        Text(stringResource(R.string.unit), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (unit in listOf(null) + MEASURED_UNITS) {
                FilterChip(
                    selected = draft.measured == unit,
                    onClick = { onChange(draft.copy(measured = unit)) },
                    label = { Text(unit?.let(texts::unit) ?: stringResource(R.string.unit_own)) },
                )
            }
        }
        if (draft.measured == null) {
            FormField(
                label = stringResource(R.string.unit_own_label),
                value = draft.ownUnit,
                onChange = { onChange(draft.copy(ownUnit = it)) },
                problem = problem,
                hint = stringResource(R.string.unit_own_hint),
                capitalize = false,
            )
        }
    }
}

@Composable
fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    problem: String? = null,
    hint: String? = null,
    number: Boolean = false,
    capitalize: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = problem != null,
        supportingText = (problem ?: hint)?.let { { Text(it) } },
        keyboardOptions = keyboard(number, capitalize),
        modifier = modifier.fillMaxWidth(),
    )
}

fun keyboard(number: Boolean, capitalize: Boolean = true) = KeyboardOptions(
    capitalization = if (number || !capitalize) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
    keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text,
)

/** Two fields next to each other, or below each other if the text is large. */
@Composable
fun SideBySide(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            first(Modifier)
            second(Modifier)
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}
