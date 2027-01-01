package io.github.frewilhelm.challenges.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

val Challenge.progress: Long
    get() = entries.sumOf { it.amount }

val Challenge.isDone: Boolean
    get() = progress >= target

/** Done or over, so it can be archived. */
fun Challenge.isFinished(today: LocalDate): Boolean = isDone || today > end

/** A target of 1 is either done or not done, so it has no pace. */
val Challenge.isSingle: Boolean
    get() = target == ONE

/** The days an entry can be dated: within the challenge and not in the future. */
fun Challenge.entryDates(today: LocalDate): ClosedRange<LocalDate> = start..minOf(end, today)

/** How many days are left after [today], or null if the challenge is not running. */
fun Challenge.daysLeft(today: LocalDate): Long? = if (today in start..end) DAYS.between(today, end) else null

/**
 * Where the progress should be [today], as a whole number. It rises evenly from
 * the start to each milestone and then to the target. Only days that are over
 * count, so it is 0 on the first day.
 */
fun Challenge.pace(today: LocalDate): Long? {
    if (isSingle) return null
    val lastDay = today.minusDays(1)
    if (lastDay < start) return 0
    if (lastDay >= end) return target

    var from = Milestone(0, start.minusDays(1))
    for (to in milestones + Milestone(target, end)) {
        if (lastDay <= to.date) {
            val days = DAYS.between(from.date, to.date)
            val daysOver = DAYS.between(from.date, lastDay)
            // Dividing only once keeps the result exact
            val timesDays = from.target * days + (to.target - from.target) * daysOver
            return timesDays / (days * ONE) * ONE
        }
        from = to
    }
    return target
}

/** How a challenge is going. The app puts it into words. */
sealed interface State {
    data object NotStarted : State

    /** Running, with a target of 1 */
    data object Open : State
    data object OnTrack : State
    data class Ahead(val by: Long) : State
    data class Behind(val by: Long, val pace: Long) : State
    data object Done : State

    /** The end has passed before the target was reached. */
    data object NotReached : State
}

fun Challenge.state(today: LocalDate): State {
    if (isDone) return State.Done
    if (today > end) return State.NotReached
    if (today < start) return State.NotStarted
    val pace = pace(today) ?: return State.Open
    val difference = progress - pace
    return when {
        difference < 0 -> State.Behind(by = -difference, pace = pace)
        difference > 0 -> State.Ahead(by = difference)
        else -> State.OnTrack
    }
}

enum class MilestoneState { OPEN, REACHED, OVERDUE }

fun Challenge.state(milestone: Milestone, today: LocalDate): MilestoneState = when {
    progress >= milestone.target -> MilestoneState.REACHED
    today > milestone.date -> MilestoneState.OVERDUE
    else -> MilestoneState.OPEN
}

/** The units for which the app asks for the amount. All others are counted one by one. */
val MEASURED_UNITS = listOf("km", "hours", "pages")

val Challenge.isMeasured: Boolean
    get() = unit in MEASURED_UNITS
