package io.github.frewilhelm.challenges.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.Field
import io.github.frewilhelm.challenges.core.Milestone
import io.github.frewilhelm.challenges.core.MilestoneState
import io.github.frewilhelm.challenges.core.Problem
import io.github.frewilhelm.challenges.core.State
import io.github.frewilhelm.challenges.core.daysLeft
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.core.progress
import io.github.frewilhelm.challenges.core.state
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Puts numbers, dates and states into words, in the language of the phone. */
class Texts(private val resources: Resources) {
    private val locale = resources.configuration.locales[0]

    fun get(@StringRes id: Int, vararg values: Any): String = resources.getString(id, *values)

    fun amount(amount: Long): String = number(amount, grouping = true)

    /** Without separators such as in "1.000", which the app does not accept when typed. */
    fun amountToEdit(amount: Long): String = number(amount, grouping = false)

    private fun number(amount: Long, grouping: Boolean): String = NumberFormat.getNumberInstance(locale).run {
        maximumFractionDigits = 2
        isGroupingUsed = grouping
        format(BigDecimal.valueOf(amount, 2))
    }

    fun unit(unit: String): String = when (unit) {
        "km" -> get(R.string.unit_km)
        "hours" -> get(R.string.unit_hours)
        "pages" -> get(R.string.unit_pages)
        else -> unit
    }

    /** "Monday 14 June" */
    fun dayAndWeekday(date: LocalDate): String = date.format("EEEEdMMMM")

    /** "31 December", with the year if it is not the current one */
    fun day(date: LocalDate, today: LocalDate): String =
        date.format(if (date.year == today.year) "dMMMM" else "dMMMMyyyy")

    /** "Mon 7 Jun", with the year if it is not the current one */
    fun shortDay(date: LocalDate, today: LocalDate): String =
        date.format(if (date.year == today.year) "EEEdMMM" else "EEEdMMMyyyy")

    /** For fields */
    fun fullDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

    private fun LocalDate.format(parts: String): String =
        format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale))

    /** " of 52 workouts" */
    fun ofTarget(challenge: Challenge): String =
        get(R.string.of_target, amount(challenge.target), unit(challenge.unit)).trimEnd()

    fun progress(challenge: Challenge): String = amount(challenge.progress) + ofTarget(challenge)

    fun state(challenge: Challenge, today: LocalDate, colors: ColorScheme): AnnotatedString = buildAnnotatedString {
        when (val state = challenge.state(today)) {
            is State.Behind -> {
                withStyle(SpanStyle(color = colors.behind, fontWeight = FontWeight.Bold)) {
                    append(get(R.string.behind, amount(state.by)))
                }
                append(get(R.string.behind_pace, amount(state.pace)))
            }
            is State.Ahead -> append(get(R.string.ahead, amount(state.by)))
            State.OnTrack -> append(get(R.string.on_track))
            State.NotStarted -> append(get(R.string.starts, day(challenge.start, today)))
            State.Open -> append(get(R.string.open_until, day(challenge.end, today)))
            State.NotReached -> append(get(R.string.not_reached, day(challenge.end, today)))
            State.Done -> append(
                if (challenge.isSingle) {
                    get(R.string.done_on, shortDay(challenge.entries.maxOf { it.date }, today))
                } else {
                    get(R.string.done)
                },
            )
        }
    }

    /** "last: Mon 7 Jun", only while the challenge is running */
    fun lastEntry(challenge: Challenge, today: LocalDate): String? = when (challenge.state(today)) {
        State.OnTrack, is State.Ahead, is State.Behind ->
            when (val last = challenge.entries.maxOfOrNull { it.date }) {
                null -> get(R.string.no_entry)
                today -> get(R.string.last_entry_today)
                else -> get(R.string.last_entry, shortDay(last, today))
            }
        else -> null
    }

    fun daysLeft(challenge: Challenge, today: LocalDate): String? = challenge.daysLeft(today)?.let {
        if (it == 0L) get(R.string.ends_today) else resources.getQuantityString(R.plurals.days_left, it.toInt(), it.toInt())
    }

    fun state(challenge: Challenge, milestone: Milestone, today: LocalDate): String =
        when (challenge.state(milestone, today)) {
            MilestoneState.REACHED -> get(R.string.milestone_reached)
            MilestoneState.OVERDUE -> get(R.string.milestone_overdue)
            MilestoneState.OPEN -> get(R.string.milestone_to_go, amount(milestone.target - challenge.progress))
        }

    fun deleteQuestion(challenge: Challenge): String = when (val count = challenge.entries.size) {
        0 -> get(R.string.delete_text, challenge.name)
        else -> resources.getQuantityString(R.plurals.delete_text_entries, count, challenge.name, count)
    }

    fun problem(field: Field, problem: Problem): String = get(
        when (problem) {
            Problem.MISSING -> when (field) {
                Field.Name -> R.string.problem_name
                Field.Start, Field.End, Field.Date, is Field.MilestoneDate -> R.string.problem_no_date
                else -> R.string.problem_number
            }
            Problem.TOO_LONG -> R.string.problem_too_long
            Problem.NOT_ABOVE_ZERO -> R.string.problem_number
            Problem.TOO_HIGH -> R.string.problem_too_high
            Problem.DATE_NOT_ALLOWED ->
                if (field is Field.MilestoneDate) R.string.problem_milestone_date else R.string.problem_date
            Problem.DATE_TAKEN -> R.string.problem_milestone_taken
            Problem.BEFORE_START -> R.string.problem_before_start
            Problem.NOT_BELOW_TARGET -> R.string.problem_milestone_target
            Problem.NOT_ABOVE_PREVIOUS -> R.string.problem_milestone_order
        },
    )
}

@Composable
fun rememberTexts(): Texts {
    val resources = LocalResources.current
    return remember(resources, LocalConfiguration.current) { Texts(resources) }
}
