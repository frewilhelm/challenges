package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.frewilhelm.challenges.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Looks like a text field, but opens a calendar. Only dates in [allowed] can be picked. */
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    allowed: ClosedRange<LocalDate>,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    problem: String? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val text = date?.let { rememberTexts().fullDate(it) } ?: ""
    Box(modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(painterResource(R.drawable.ic_calendar), null) },
            isError = problem != null,
            supportingText = problem?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth().focusProperties { canFocus = false }.clearAndSetSemantics { },
        )
        // A text field does not react to taps like a button, so one lies on top of it
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = listOfNotNull(label, text, problem).joinToString() },
        )
    }
    if (open) {
        Calendar(date, allowed, onClose = { open = false }, onPick = onPick)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(
    date: LocalDate?,
    allowed: ClosedRange<LocalDate>,
    onClose: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    val first = minOf(allowed.start, date ?: allowed.start)
    val last = maxOf(allowed.endInclusive, date ?: allowed.endInclusive)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date?.toMillis(),
        initialDisplayedMonthMillis = (date ?: LocalDate.now().coerceIn(first, last)).toMillis(),
        yearRange = first.year..last.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.toDate() in allowed
        },
    )
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            val picked = state.selectedDateMillis?.toDate()
            TextButton(
                enabled = picked != null,
                onClick = {
                    picked?.let(onPick)
                    onClose()
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(state)
    }
}

// The calendar of Material 3 counts in milliseconds since 1970, in UTC.

private fun LocalDate.toMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
