package com.kraftonjunlge5zz.randomfitness

import android.Manifest
import android.app.NotificationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek

/** 화면에서 입력한 설정이 저장되고, 뽑힌 운동이 실제 알림으로 뜨는지 기기에서 확인한다. */
@RunWith(AndroidJUnit4::class)
class WorkoutFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        instrumentation.uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        reset()
    }

    @After
    fun reset() {
        ConfigStore(context).save(WorkoutConfig())
        AlarmScheduler.reschedule(context)
        notifications.cancelAll()
        rule.activityRule.scenario.recreate()
    }

    @Test
    fun enteringTheExampleSchedulesItAndDrawsOneOfTheExercises() {
        val exercises = listOf("푸시업 50개", "스쿼트 100개", "크런치 30개")

        rule.onNodeWithText("운동을 하나 이상 추가해 주세요").assertIsDisplayed()
        rule.onNodeWithText("운동과 횟수").performTextInput("푸시업 50개, 스쿼트 100개, 크런치 30개")
        rule.onNodeWithText("추가").performClick()
        exercises.forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("하루 15번: 오전 10:00, 오전 10:50 … 오후 9:40").assertExists()

        rule.onNodeWithText("운동 알림").performClick()
        rule.onNodeWithText("다음 알림", substring = true).assertExists()
        assertEquals(WorkoutConfig(enabled = true, exercises = exercises), ConfigStore(context).load())

        rule.onNodeWithText("지금 하나 뽑아서 알림 받기").performScrollTo().performClick()
        rule.waitUntil(5_000) { notifications.activeNotifications.isNotEmpty() }
        val title = notifications.activeNotifications.single().notification.extras.getString("android.title")
        assertTrue("unexpected exercise: $title", title in exercises)
    }

    @Test
    fun daysIntervalAndDeletionAreSaved() {
        rule.onNodeWithText("운동과 횟수").performTextInput("푸시업 50개, 플랭크 60초")
        rule.onNodeWithText("추가").performClick()
        rule.onNodeWithContentDescription("푸시업 50개 삭제").performScrollTo().performClick()
        rule.onNodeWithContentDescription("월요일").performScrollTo().performClick()
        rule.onNodeWithContentDescription("토요일").performClick()
        rule.onNodeWithText("간격").performScrollTo().performTextReplacement("30")

        val saved = ConfigStore(context).load()
        assertEquals(listOf("플랭크 60초"), saved.exercises)
        assertEquals(WorkoutConfig.WEEKDAYS - DayOfWeek.MONDAY + DayOfWeek.SATURDAY, saved.days)
        assertEquals(30, saved.intervalMinutes)

        rule.onNodeWithText("간격").performTextReplacement("")
        rule.onNodeWithText("알림 간격을 입력해 주세요").assertExists()
    }
}
