package io.github.frewilhelm.challenges.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class InputTest {
    private val valid = ChallengeInput(
        name = "Work out",
        target = 52 * ONE,
        unit = "workouts",
        start = day("2027-01-01"),
        end = day("2027-12-31"),
    )

    private fun withMilestones(vararg milestones: Pair<Long?, String?>) =
        valid.copy(milestones = milestones.map { (target, date) -> MilestoneInput(target, date?.let(::day)) })

    @Test
    fun `numbers can have a comma or a point`() {
        assertEquals(100L, parseAmount("1"))
        assertEquals(520L, parseAmount("5.2"))
        assertEquals(520L, parseAmount("5,2"))
        assertEquals(525L, parseAmount(" 5,25 "))
        assertEquals(5L, parseAmount("0.05"))
        assertEquals(0L, parseAmount("0"))
    }

    @Test
    fun `anything else is not a number`() {
        for (text in listOf("", " ", "abc", "-1", "+1", "5.", ".5", "1.000", "1.000,5", "1,2,3", "1 000", "1e3", "٣", "9".repeat(16))) {
            assertNull("'$text'", parseAmount(text))
        }
    }

    @Test
    fun `valid input has no problems`() {
        assertEquals(emptyMap<Field, Problem>(), valid.problems())
        assertEquals(emptyMap<Field, Problem>(), valid.copy(unit = "", end = valid.start).problems())
        assertEquals(
            emptyMap<Field, Problem>(),
            withMilestones(26 * ONE to "2027-06-30", 10 * ONE to "2027-01-01", 51 * ONE to "2027-12-31").problems(),
        )
    }

    @Test
    fun `every field is checked`() {
        val empty = ChallengeInput(name = " ", target = null, unit = "", start = null, end = null)
        assertEquals(
            listOf(Field.Name, Field.Target, Field.Start, Field.End).associateWith { Problem.MISSING },
            empty.problems(),
        )
        assertEquals(
            mapOf(Field.Name to Problem.TOO_LONG, Field.Unit to Problem.TOO_LONG, Field.Target to Problem.TOO_HIGH),
            valid.copy(name = "x".repeat(101), unit = "x".repeat(31), target = MAX_AMOUNT + 1).problems(),
        )
        assertEquals(mapOf(Field.Target to Problem.NOT_ABOVE_ZERO), valid.copy(target = 0).problems())
        assertEquals(mapOf(Field.End to Problem.BEFORE_START), valid.copy(end = day("2026-12-31")).problems())
        assertEquals(mapOf(Field.Start to Problem.DATE_NOT_ALLOWED), valid.copy(start = day("1899-12-31")).problems())
        assertEquals(mapOf(Field.End to Problem.DATE_NOT_ALLOWED), valid.copy(end = day("3000-01-01")).problems())
    }

    @Test
    fun `milestones must be complete, between start and end, and below the target`() {
        assertEquals(
            mapOf(Field.MilestoneTarget(0) to Problem.MISSING, Field.MilestoneDate(0) to Problem.MISSING),
            withMilestones(null to null).problems(),
        )
        assertEquals(
            mapOf(Field.MilestoneDate(0) to Problem.DATE_NOT_ALLOWED, Field.MilestoneDate(1) to Problem.DATE_NOT_ALLOWED),
            withMilestones(10 * ONE to "2026-12-31", 20 * ONE to "2028-01-01").problems(),
        )
        assertEquals(
            mapOf(Field.MilestoneTarget(0) to Problem.NOT_BELOW_TARGET),
            withMilestones(52 * ONE to "2027-06-30").problems(),
        )
        assertEquals(
            mapOf(Field.MilestoneTarget(0) to Problem.NOT_ABOVE_ZERO),
            withMilestones(0L to "2027-06-30").problems(),
        )
    }

    @Test
    fun `a later milestone must be higher, in whatever order they are typed`() {
        assertEquals(
            mapOf(Field.MilestoneTarget(0) to Problem.NOT_ABOVE_PREVIOUS),
            withMilestones(20 * ONE to "2027-09-30", 26 * ONE to "2027-06-30").problems(),
        )
        assertEquals(
            mapOf(Field.MilestoneTarget(1) to Problem.NOT_ABOVE_PREVIOUS),
            withMilestones(26 * ONE to "2027-06-30", 26 * ONE to "2027-09-30").problems(),
        )
        assertEquals(
            mapOf(Field.MilestoneTarget(1) to Problem.NOT_ABOVE_PREVIOUS),
            withMilestones(26 * ONE to "2027-06-30", 30 * ONE to "2027-06-30").problems(),
        )
    }

    @Test
    fun `input becomes a challenge`() {
        val entries = listOf(Entry(3, day("2027-01-04"), ONE))
        val challenge = withMilestones(26 * ONE to "2027-06-30", 10 * ONE to "2027-03-01")
            .copy(name = " Work out ", unit = " workouts ")
            .toChallenge(id = 7, archived = true, entries = entries)
        assertEquals(
            Challenge(
                id = 7,
                name = "Work out",
                target = 52 * ONE,
                unit = "workouts",
                start = day("2027-01-01"),
                end = day("2027-12-31"),
                archived = true,
                milestones = listOf(Milestone(10 * ONE, day("2027-03-01")), Milestone(26 * ONE, day("2027-06-30"))),
                entries = entries,
            ),
            challenge,
        )
        assertThrows(IllegalArgumentException::class.java) { valid.copy(target = null).toChallenge(id = 7) }
    }

    @Test
    fun `entries are checked`() {
        val allowed = day("2027-01-01")..day("2027-06-14")
        fun problems(amount: Long?, date: String?, note: String = "", oldDate: String? = null) =
            EntryInput(amount, date?.let(::day), note).problems(allowed, oldDate?.let(::day))

        assertEquals(emptyMap<Field, Problem>(), problems(ONE, "2027-06-14", "x".repeat(200)))
        assertEquals(mapOf(Field.Amount to Problem.MISSING, Field.Date to Problem.MISSING), problems(null, null))
        assertEquals(mapOf(Field.Amount to Problem.NOT_ABOVE_ZERO), problems(0, "2027-06-14"))
        assertEquals(mapOf(Field.Amount to Problem.TOO_HIGH), problems(MAX_AMOUNT + 1, "2027-06-14"))
        assertEquals(mapOf(Field.Date to Problem.DATE_NOT_ALLOWED), problems(ONE, "2027-06-15"))
        assertEquals(mapOf(Field.Note to Problem.TOO_LONG), problems(ONE, "2027-06-14", "x".repeat(201)))
    }

    @Test
    fun `an entry can keep a date that is no longer allowed`() {
        val allowed = day("2027-02-01")..day("2027-06-14")
        val entry = EntryInput(ONE, day("2027-01-15"))
        assertEquals(emptyMap<Field, Problem>(), entry.problems(allowed, oldDate = day("2027-01-15")))
        assertEquals(
            mapOf(Field.Date to Problem.DATE_NOT_ALLOWED),
            entry.problems(allowed, oldDate = day("2027-01-16")),
        )
    }
}
