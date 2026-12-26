package com.kraftonjunlge5zz.randomfitness

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class WorkoutConfigTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    // 월~금, 10:00~22:00, 50분마다
    private val config = WorkoutConfig(
        enabled = true,
        exercises = listOf("푸시업 50개", "스쿼트 100개", "크런치 30개"),
    )

    // 2026-12-28은 월요일
    private fun at(text: String, zone: ZoneId = seoul): Instant =
        LocalDateTime.parse(text).atZone(zone).toInstant()

    @Test
    fun slots_startAtStartAndNeverPassEnd() {
        val slots = config.slots()
        assertEquals(15, slots.size)
        assertEquals(LocalTime.of(10, 0), slots.first())
        assertEquals(LocalTime.of(10, 50), slots[1])
        assertEquals(LocalTime.of(21, 40), slots.last())
    }

    @Test
    fun slots_includeEndWhenIntervalLandsOnIt() {
        assertEquals(LocalTime.of(22, 0), config.copy(intervalMinutes = 60).slots().last())
    }

    @Test
    fun slots_surviveEndOfDay() {
        val late = config.copy(start = LocalTime.of(23, 0), end = LocalTime.of(23, 59), intervalMinutes = 30)
        assertEquals(listOf(LocalTime.of(23, 0), LocalTime.of(23, 30)), late.slots())
    }

    @Test
    fun next_beforeWindowIsStart() {
        assertEquals(at("2026-12-28T10:00"), config.nextAlarm(at("2026-12-28T07:12"), seoul))
    }

    @Test
    fun next_isStrictlyAfterCurrentSlot() {
        assertEquals(at("2026-12-28T10:50"), config.nextAlarm(at("2026-12-28T10:00"), seoul))
        assertEquals(at("2026-12-28T10:50"), config.nextAlarm(at("2026-12-28T10:49:59"), seoul))
    }

    @Test
    fun next_afterLastSlotIsTomorrow() {
        assertEquals(at("2026-12-29T10:00"), config.nextAlarm(at("2026-12-28T21:40"), seoul))
    }

    @Test
    fun next_skipsWeekend() {
        assertEquals(at("2026-12-28T10:00"), config.nextAlarm(at("2026-12-25T21:40"), seoul))
        assertEquals(at("2026-12-28T10:00"), config.nextAlarm(at("2026-12-26T12:00"), seoul))
    }

    @Test
    fun next_singleDayWrapsToNextWeek() {
        val mondayOnly = config.copy(days = setOf(DayOfWeek.MONDAY))
        assertEquals(at("2027-01-04T10:00"), mondayOnly.nextAlarm(at("2026-12-28T21:40"), seoul))
    }

    @Test
    fun next_neverGoesBackwardsWhenDstRepeatsAnHour() {
        // 2026-11-01 뉴욕: 01:00~02:00이 두 번 온다.
        val newYork = ZoneId.of("America/New_York")
        val nightly = config.copy(
            days = DayOfWeek.entries.toSet(),
            start = LocalTime.of(0, 0),
            end = LocalTime.of(5, 0),
            intervalMinutes = 10,
        )
        var now = at("2026-11-01T00:00", newYork)
        repeat(30) {
            val next = nightly.nextAlarm(now, newYork)!!
            assertTrue("$next should be after $now", next > now)
            now = next
        }
    }

    @Test
    fun next_isNullWhenOffOrInvalid() {
        val now = at("2026-12-28T07:00")
        assertNull(config.copy(enabled = false).nextAlarm(now, seoul))
        assertNull(config.copy(exercises = emptyList()).nextAlarm(now, seoul))
        assertNull(config.copy(days = emptySet()).nextAlarm(now, seoul))
        assertNull(config.copy(intervalMinutes = 0).nextAlarm(now, seoul))
        assertNull(config.copy(end = LocalTime.of(9, 0)).nextAlarm(now, seoul))
    }

    @Test
    fun parseExercises_splitsOnCommasAndNewlines() {
        assertEquals(
            listOf("푸시업 50개", "스쿼트 100개", "크런치 30개"),
            parseExercises("푸시업 50개, 스쿼트 100개,크런치 30개\n , "),
        )
        assertEquals(listOf("줄넘기 1,000개", "플랭크 60초"), parseExercises("줄넘기 1,000개, 플랭크 60초"))
    }
}
