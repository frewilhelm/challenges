package io.github.frewilhelm.challenges.core

import java.time.LocalDate

/** Amounts are whole numbers of hundredths, so this is the amount 1. */
const val ONE = 100L

/** Something to reach by a date. Use [ChallengeInput] to create a valid one. */
data class Challenge(
    val id: Long,
    val name: String,
    val target: Long,
    val unit: String,
    val start: LocalDate,
    val end: LocalDate,
    val archived: Boolean = false,
    /** Sorted by date. */
    val milestones: List<Milestone> = emptyList(),
    val entries: List<Entry> = emptyList(),
)

data class Milestone(val target: Long, val date: LocalDate)

data class Entry(val id: Long, val date: LocalDate, val amount: Long, val note: String = "")
