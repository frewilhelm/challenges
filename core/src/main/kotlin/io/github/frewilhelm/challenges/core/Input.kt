package io.github.frewilhelm.challenges.core

import java.time.LocalDate

// Typed input and imported files go through the same checks. The limits are far
// above normal use and keep the calculations from overflowing.

const val MAX_NAME_LENGTH = 100
const val MAX_UNIT_LENGTH = 30
const val MAX_NOTE_LENGTH = 200
const val MAX_AMOUNT = 1_000_000_000 * ONE
val POSSIBLE_DATES: ClosedRange<LocalDate> = LocalDate.of(1900, 1, 1)..LocalDate.of(2999, 12, 31)

/** The content of a form. Null stands for something missing or not readable. */
data class ChallengeInput(
    val name: String,
    val target: Long?,
    val unit: String,
    val start: LocalDate?,
    val end: LocalDate?,
    val milestones: List<MilestoneInput> = emptyList(),
)

data class MilestoneInput(val target: Long?, val date: LocalDate?)

data class EntryInput(val amount: Long?, val date: LocalDate?, val note: String = "")

/** Where a problem is, so that the form can show it there. */
sealed interface Field {
    data object Name : Field
    data object Target : Field
    data object Unit : Field
    data object Start : Field
    data object End : Field

    /** [index] is the position in the form, not the order by date. */
    data class MilestoneTarget(val index: Int) : Field
    data class MilestoneDate(val index: Int) : Field
    data object Amount : Field
    data object Date : Field
    data object Note : Field
}

enum class Problem {
    MISSING,
    TOO_LONG,
    NOT_ABOVE_ZERO,
    TOO_HIGH,
    DATE_NOT_ALLOWED,
    DATE_TAKEN,
    BEFORE_START,
    NOT_BELOW_TARGET,
    NOT_ABOVE_PREVIOUS,
}

/**
 * Reads a typed number with up to two decimals, as hundredths. Comma and point
 * both work. Returns null if it is not a number. "1.000" is not accepted, because
 * it is one thousand in German and one in English.
 */
fun parseAmount(text: String): Long? {
    val match = Regex("""(\d{1,15})(?:[.,](\d{1,2}))?""").matchEntire(text.trim()) ?: return null
    val (whole, decimals) = match.destructured
    return whole.toLong() * ONE + decimals.padEnd(2, '0').toLong()
}

/**
 * Everything that is wrong, at most one problem per field and in the order of the
 * form. Empty if it can be saved.
 */
fun ChallengeInput.problems(): Map<Field, Problem> = buildMap {
    val add = { field: Field, problem: Problem? -> if (problem != null) putIfAbsent(field, problem) }

    add(Field.Name, if (name.isBlank()) Problem.MISSING else lengthProblem(name, MAX_NAME_LENGTH))
    add(Field.Target, amountProblem(target))
    add(Field.Unit, lengthProblem(unit, MAX_UNIT_LENGTH))
    add(Field.Start, dateProblem(start, POSSIBLE_DATES))
    add(Field.End, dateProblem(end, POSSIBLE_DATES))
    if (start != null && end != null && end < start) add(Field.End, Problem.BEFORE_START)

    milestones.forEachIndexed { index, milestone ->
        add(Field.MilestoneTarget(index), amountProblem(milestone.target))
        add(Field.MilestoneDate(index), dateProblem(milestone.date, POSSIBLE_DATES))
        if (milestone.target != null && target != null && milestone.target >= target) {
            add(Field.MilestoneTarget(index), Problem.NOT_BELOW_TARGET)
        }
        if (start != null && end != null && milestone.date != null && milestone.date !in start..end) {
            add(Field.MilestoneDate(index), Problem.DATE_NOT_ALLOWED)
        }
    }
    val byDate = milestones.withIndex()
        .filter { it.value.target != null && it.value.date != null }
        .sortedBy { it.value.date }
    for ((previous, next) in byDate.zipWithNext()) {
        if (next.value.date == previous.value.date) {
            add(Field.MilestoneDate(next.index), Problem.DATE_TAKEN)
        } else if (next.value.target!! <= previous.value.target!!) {
            add(Field.MilestoneTarget(next.index), Problem.NOT_ABOVE_PREVIOUS)
        }
    }
}

/**
 * [allowed] is usually [entryDates]. The date of an existing entry, [oldDate], can
 * stay as it is, even if the challenge has been moved since.
 */
fun EntryInput.problems(
    allowed: ClosedRange<LocalDate>,
    oldDate: LocalDate? = null,
): Map<Field, Problem> = buildMap {
    amountProblem(amount)?.let { put(Field.Amount, it) }
    if (date == null || date != oldDate) dateProblem(date, allowed)?.let { put(Field.Date, it) }
    lengthProblem(note, MAX_NOTE_LENGTH)?.let { put(Field.Note, it) }
}

/** The input must have no [problems]. */
fun ChallengeInput.toChallenge(
    id: Long,
    archived: Boolean = false,
    entries: List<Entry> = emptyList(),
): Challenge {
    require(problems().isEmpty()) { "The input has problems" }
    return Challenge(
        id = id,
        name = name.trim(),
        target = target!!,
        unit = unit.trim(),
        start = start!!,
        end = end!!,
        archived = archived,
        milestones = milestones.map { Milestone(it.target!!, it.date!!) }.sortedBy { it.date },
        entries = entries,
    )
}

/** The input must have no [problems]. */
fun EntryInput.toEntry(id: Long): Entry {
    require(problems(POSSIBLE_DATES).isEmpty()) { "The input has problems" }
    return Entry(id = id, date = date!!, amount = amount!!, note = note.trim())
}

private fun lengthProblem(text: String, max: Int) = Problem.TOO_LONG.takeIf { text.length > max }

private fun amountProblem(amount: Long?) = when {
    amount == null -> Problem.MISSING
    amount <= 0 -> Problem.NOT_ABOVE_ZERO
    amount > MAX_AMOUNT -> Problem.TOO_HIGH
    else -> null
}

private fun dateProblem(date: LocalDate?, allowed: ClosedRange<LocalDate>) = when (date) {
    null -> Problem.MISSING
    !in allowed -> Problem.DATE_NOT_ALLOWED
    else -> null
}
