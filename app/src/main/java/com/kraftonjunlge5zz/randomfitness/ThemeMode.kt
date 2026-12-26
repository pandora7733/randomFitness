package com.kraftonjunlge5zz.randomfitness

import android.app.UiModeManager
import android.content.Context
import androidx.core.content.edit

/** 앱의 화면 모드. 기기 전체가 아니라 이 앱에만 적용된다. */
enum class ThemeMode(val label: String, private val nightMode: Int) {
    SYSTEM("기기 설정", UiModeManager.MODE_NIGHT_AUTO),
    LIGHT("라이트", UiModeManager.MODE_NIGHT_NO),
    DARK("다크", UiModeManager.MODE_NIGHT_YES);

    /** 시스템이 앱의 화면 모드를 바꾸고 기억한다. 이미 같은 모드면 아무 일도 일어나지 않는다. */
    fun apply(context: Context) =
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(nightMode)

    fun save(context: Context) = prefs(context).edit { putString(KEY, name) }

    companion object {
        private const val KEY = "themeMode"

        // 앱에 적용된 모드를 시스템에서 다시 읽을 방법이 없어 선택한 값을 따로 저장한다.
        fun load(context: Context): ThemeMode {
            val saved = prefs(context).getString(KEY, null)
            return entries.find { it.name == saved } ?: SYSTEM
        }

        private fun prefs(context: Context) = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    }
}
