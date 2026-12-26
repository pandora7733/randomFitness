package com.kraftonjunlge5zz.randomfitness

import android.content.Context
import androidx.core.content.edit
import java.time.DayOfWeek
import java.time.LocalTime

/** 설정을 SharedPreferences에 저장한다. 운동 이름에는 줄바꿈이 없으므로 줄바꿈으로 구분한다. */
class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("config", Context.MODE_PRIVATE)

    fun load(): WorkoutConfig {
        val default = WorkoutConfig()
        return WorkoutConfig(
            enabled = prefs.getBoolean("enabled", default.enabled),
            days = prefs.getStringSet("days", null)?.map(DayOfWeek::valueOf)?.toSet() ?: default.days,
            start = prefs.getString("start", null)?.let(LocalTime::parse) ?: default.start,
            end = prefs.getString("end", null)?.let(LocalTime::parse) ?: default.end,
            intervalMinutes = prefs.getInt("intervalMinutes", default.intervalMinutes),
            exercises = prefs.getString("exercises", null)?.lines()?.filter { it.isNotBlank() }
                ?: default.exercises,
        )
    }

    fun save(config: WorkoutConfig) = prefs.edit {
        putBoolean("enabled", config.enabled)
        putStringSet("days", config.days.map { it.name }.toSet())
        putString("start", config.start.toString())
        putString("end", config.end.toString())
        putInt("intervalMinutes", config.intervalMinutes)
        putString("exercises", config.exercises.joinToString("\n"))
    }
}
