package com.kraftonjunlge5zz.randomfitness

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** 알림을 예약할 수 없는 이유. */
enum class ConfigProblem { NO_EXERCISES, NO_DAYS, INVALID_INTERVAL, END_BEFORE_START }

data class WorkoutConfig(
    val enabled: Boolean = false,
    val days: Set<DayOfWeek> = WEEKDAYS,
    val start: LocalTime = LocalTime.of(10, 0),
    val end: LocalTime = LocalTime.of(22, 0),
    /** 0이면 아직 입력하지 않은 상태. */
    val intervalMinutes: Int = 50,
    val exercises: List<String> = emptyList(),
) {
    val problem: ConfigProblem?
        get() = when {
            exercises.isEmpty() -> ConfigProblem.NO_EXERCISES
            days.isEmpty() -> ConfigProblem.NO_DAYS
            intervalMinutes <= 0 -> ConfigProblem.INVALID_INTERVAL
            end < start -> ConfigProblem.END_BEFORE_START
            else -> null
        }

    /** 하루 동안 알림이 울리는 시각. 시작 시각부터 간격마다, 종료 시각까지(포함). */
    fun slots(): List<LocalTime> {
        if (intervalMinutes <= 0 || end < start) return emptyList()
        return (start.minuteOfDay..end.minuteOfDay step intervalMinutes)
            .map { LocalTime.of(it / 60, it % 60) }
    }

    /**
     * [after]보다 뒤에 오는 첫 알림 시각. 꺼져 있거나 설정이 잘못됐으면 null.
     *
     * 서머타임으로 같은 현지 시각이 두 번 나와도 과거를 돌려주지 않도록 Instant로 비교한다.
     */
    fun nextAlarm(after: Instant, zone: ZoneId): Instant? {
        if (!enabled || problem != null) return null
        val today = after.atZone(zone).toLocalDate()
        val slots = slots()
        // 오늘 알림이 모두 지났고 요일을 하나만 골랐다면 다음 주 같은 요일(7일 뒤)이 답이다.
        return (0L..7L).asSequence()
            .map(today::plusDays)
            .filter { it.dayOfWeek in days }
            .flatMap { date -> slots.asSequence().map { date.atTime(it).atZone(zone).toInstant() } }
            .firstOrNull { it > after }
    }

    companion object {
        val WEEKDAYS: Set<DayOfWeek> =
            DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    }
}

/** "푸시업 50개, 스쿼트 100개"처럼 한 번에 입력한 운동을 나눈다. "1,000개"의 쉼표는 나누지 않는다. */
fun parseExercises(input: String): List<String> =
    input.split(Regex("""\n|,(?!\d{3}(?!\d))"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

private val LocalTime.minuteOfDay get() = hour * 60 + minute
