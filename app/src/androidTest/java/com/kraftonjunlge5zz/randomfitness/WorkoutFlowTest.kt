package com.kraftonjunlge5zz.randomfitness

import android.Manifest
import android.app.NotificationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
import org.junit.Assume.assumeTrue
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

    /** 테스트가 끝나면 기기에서 쓰던 설정을 그대로 돌려놓는다. */
    private val original = ConfigStore(context).load()

    @Before
    fun setUp() {
        instrumentation.uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        use(WorkoutConfig())
    }

    @After
    fun tearDown() = use(original)

    private fun use(config: WorkoutConfig) {
        ConfigStore(context).save(config)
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
    fun scheduleAndExerciseCardsEndAtTheSameHeight() {
        fun assertSameBottom() {
            val schedule = rule.onNodeWithTag("언제").getUnclippedBoundsInRoot()
            val exercise = rule.onNodeWithTag("무슨 운동").getUnclippedBoundsInRoot()
            assumeTrue("한 줄 배치에서는 비교할 필요가 없다", schedule.top == exercise.top)
            assertEquals(schedule.bottom, exercise.bottom)
        }
        assertSameBottom() // 운동이 없어 왼쪽이 더 길 때
        rule.onNodeWithText("운동과 횟수").performTextInput("a,b,c,d,e,f,g,h")
        rule.onNodeWithText("추가").performClick()
        rule.waitForIdle()
        assertSameBottom() // 운동이 많아 오른쪽이 더 길 때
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
