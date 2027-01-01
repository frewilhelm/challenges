package io.github.frewilhelm.challenges.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val workouts = challenge(target = 52)
    private val withMilestone = workouts.copy(milestones = listOf(Milestone(26 * ONE, day("2027-06-30"))))
    private val scarf = challenge(target = 1)

    @Test
    fun `progress is the sum of all entries`() {
        assertEquals(0, workouts.progress)
        assertEquals(1040, workouts.withEntries(520, 520).progress)
    }

    @Test
    fun `pace has the values from the documents`() {
        assertEquals(25 * ONE, workouts.pace(day("2027-06-30")))
        assertEquals(23 * ONE, withMilestone.pace(day("2027-06-14")))
        assertEquals(2 * ONE, challenge(target = 5).pace(day("2027-06-14")))
        assertEquals(224 * ONE, challenge(target = 500).pace(day("2027-06-14")))
    }

    @Test
    fun `pace counts only days that are over`() {
        val dailyForTenDays = challenge(target = 10, start = "2027-03-01", end = "2027-03-10")
        assertEquals(0L, dailyForTenDays.pace(day("2027-02-01")))
        assertEquals(0L, dailyForTenDays.pace(day("2027-03-01")))
        assertEquals(1 * ONE, dailyForTenDays.pace(day("2027-03-02")))
        assertEquals(9 * ONE, dailyForTenDays.pace(day("2027-03-10")))
        assertEquals(10 * ONE, dailyForTenDays.pace(day("2027-03-11")))
        assertEquals(10 * ONE, dailyForTenDays.pace(day("2028-01-01")))
    }

    @Test
    fun `pace reaches a milestone when its day is over`() {
        assertEquals(25 * ONE, withMilestone.pace(day("2027-06-30")))
        assertEquals(26 * ONE, withMilestone.pace(day("2027-07-01")))
    }

    @Test
    fun `milestones can be on the first and on the last day`() {
        val edges = challenge(target = 100, start = "2027-03-01", end = "2027-03-11").copy(
            milestones = listOf(Milestone(10 * ONE, day("2027-03-01")), Milestone(90 * ONE, day("2027-03-11"))),
        )
        assertEquals(0L, edges.pace(day("2027-03-01")))
        assertEquals(10 * ONE, edges.pace(day("2027-03-02")))
        assertEquals(82 * ONE, edges.pace(day("2027-03-11")))
        assertEquals(100 * ONE, edges.pace(day("2027-03-12")))
    }

    @Test
    fun `pace never falls, and is a whole number up to the target`() {
        val uneven = challenge(target = 365, start = "2026-11-17", end = "2029-02-03").copy(
            target = 36_550,
            milestones = listOf(Milestone(1, day("2026-12-01")), Milestone(33_333, day("2027-01-01"))),
        )
        for (challenge in listOf(workouts, withMilestone, uneven, challenge(target = 2, end = "2027-01-01"))) {
            var before = 0L
            var today = challenge.start.minusDays(3)
            while (today <= challenge.end.plusDays(1)) {
                val pace = challenge.pace(today)!!
                assertTrue("$today: $pace after $before", pace in before..challenge.target)
                assertTrue("$today: $pace", pace % ONE == 0L || pace == challenge.target)
                before = pace
                today = today.plusDays(1)
            }
            assertEquals(challenge.target, before)
        }
    }

    @Test
    fun `pace does not overflow with the highest values`() {
        val highest = challenge(target = 1).copy(
            target = MAX_AMOUNT,
            start = POSSIBLE_DATES.start,
            end = POSSIBLE_DATES.endInclusive,
        )
        val pace = highest.pace(POSSIBLE_DATES.endInclusive)!!
        assertTrue("$pace", pace in MAX_AMOUNT / 1000 * 999..MAX_AMOUNT)
    }

    @Test
    fun `a target of 1 has no pace`() {
        assertNull(scarf.pace(day("2027-06-14")))
        assertEquals(State.Open, scarf.state(day("2027-06-14")))
        assertEquals(State.Done, scarf.withEntries(ONE).state(day("2027-06-14")))
    }

    @Test
    fun `a running challenge is behind, on track or ahead`() {
        val today = day("2027-06-14")
        assertEquals(State.Behind(2 * ONE, 23 * ONE), withMilestone.withEntries(21 * ONE).state(today))
        assertEquals(State.Behind(50, 23 * ONE), withMilestone.withEntries(22 * ONE + 50).state(today))
        assertEquals(State.OnTrack, withMilestone.withEntries(23 * ONE).state(today))
        assertEquals(State.Ahead(1 * ONE), withMilestone.withEntries(24 * ONE).state(today))
    }

    @Test
    fun `a new challenge is on track`() {
        assertEquals(State.OnTrack, challenge(target = 50_000).state(day("2027-01-01")))
    }

    @Test
    fun `a challenge starts, ends and runs again with a later end`() {
        assertEquals(State.NotStarted, workouts.state(day("2026-12-31")))
        assertEquals(State.Behind(51 * ONE, 51 * ONE), workouts.state(day("2027-12-31")))
        assertEquals(State.NotReached, workouts.state(day("2028-01-01")))
        val longer = workouts.copy(end = day("2028-12-31"))
        assertEquals(State.Behind(25 * ONE, 25 * ONE), longer.state(day("2028-01-01")))
    }

    @Test
    fun `a challenge stays done after its end and when more is logged`() {
        val done = workouts.withEntries(52 * ONE)
        assertEquals(State.Done, done.state(day("2027-06-14")))
        assertEquals(State.Done, done.state(day("2030-01-01")))
        assertEquals(State.Done, done.withEntries(60 * ONE).state(day("2027-06-14")))
    }

    @Test
    fun `a milestone is open, reached or overdue`() {
        val milestone = withMilestone.milestones.single()
        assertEquals(MilestoneState.OPEN, withMilestone.state(milestone, day("2027-06-30")))
        assertEquals(MilestoneState.OVERDUE, withMilestone.state(milestone, day("2027-07-01")))
        val reached = withMilestone.withEntries(26 * ONE)
        assertEquals(MilestoneState.REACHED, reached.state(milestone, day("2027-03-01")))
        assertEquals(MilestoneState.REACHED, reached.state(milestone, day("2027-07-01")))
    }

    @Test
    fun `a challenge is finished when it is done or over`() {
        assertFalse(workouts.isFinished(day("2027-12-31")))
        assertTrue(workouts.isFinished(day("2028-01-01")))
        assertTrue(workouts.withEntries(52 * ONE).isFinished(day("2027-06-14")))
    }

    @Test
    fun `days left are counted without today`() {
        assertEquals(200L, workouts.daysLeft(day("2027-06-14")))
        assertEquals(0L, workouts.daysLeft(day("2027-12-31")))
        assertNull(workouts.daysLeft(day("2026-12-31")))
        assertNull(workouts.daysLeft(day("2028-01-01")))
    }

    @Test
    fun `entries are dated within the challenge and not in the future`() {
        assertTrue(day("2027-06-14") in workouts.entryDates(day("2027-06-14")))
        assertFalse(day("2027-06-15") in workouts.entryDates(day("2027-06-14")))
        assertFalse(day("2026-12-31") in workouts.entryDates(day("2027-06-14")))
        assertEquals(day("2027-12-31"), workouts.entryDates(day("2028-02-01")).endInclusive)
        assertTrue(workouts.entryDates(day("2026-12-31")).isEmpty())
    }
}

internal fun day(text: String): LocalDate = LocalDate.parse(text)

internal fun challenge(target: Int, start: String = "2027-01-01", end: String = "2027-12-31") =
    Challenge(id = 1, name = "Test", target = target * ONE, unit = "", start = day(start), end = day(end))

internal fun Challenge.withEntries(vararg amounts: Long) =
    copy(entries = amounts.mapIndexed { index, amount -> Entry(index + 1L, start, amount) })
