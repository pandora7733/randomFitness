package com.kraftonjunlge5zz.randomfitness

import android.Manifest
import android.app.NotificationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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

    private fun openSettings() = rule.onNodeWithText("설정").performClick()

    private fun assertOnHome() = rule.onNodeWithText("랜덤 운동").assertIsDisplayed()

    private fun assertOnSettings() = rule.onNodeWithContentDescription("뒤로").assertIsDisplayed()

    @Test
    fun enteringTheExampleSchedulesItAndDrawsOneOfTheExercises() {
        val exercises = listOf("푸시업 50개", "스쿼트 100개", "크런치 30개")

        rule.onNodeWithText("운동을 하나 이상 추가해 주세요").assertIsDisplayed()
        rule.onNodeWithText("지금 하나 뽑아서 알림 받기").assertIsNotEnabled()

        openSettings()
        rule.onNodeWithText("운동과 횟수").performTextInput("푸시업 50개, 스쿼트 100개, 크런치 30개")
        rule.onNodeWithText("추가").performClick()
        exercises.forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("하루 15번: 오전 10:00, 오전 10:50 … 오후 9:40").assertExists()

        rule.onNodeWithContentDescription("뒤로").performClick()
        exercises.forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("50분마다, 하루 15번").assertExists()

        rule.onNodeWithText("운동 알림").performClick()
        rule.onNodeWithText("다음 알림", substring = true).assertExists()
        assertEquals(WorkoutConfig(enabled = true, exercises = exercises), ConfigStore(context).load())

        rule.onNodeWithText("지금 하나 뽑아서 알림 받기").performScrollTo().performClick()
        rule.waitUntil(5_000) { notifications.activeNotifications.isNotEmpty() }
        val title = notifications.activeNotifications.single().notification.extras.getString("android.title")
        assertTrue("unexpected exercise: $title", title in exercises)
    }

    @Test
    fun settingsOpensAndEveryWayBackReturnsHome() {
        assertOnHome()
        openSettings()
        assertOnSettings()

        rule.activityRule.scenario.recreate() // 화면을 돌려도 설정 화면에 머문다
        assertOnSettings()

        rule.onNodeWithContentDescription("뒤로").performClick()
        assertOnHome()

        openSettings()
        assertOnSettings() // 화면이 뜬 다음에 눌러야 뒤로 가기가 설정 화면에 전달된다
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        assertOnHome()
    }

    @Test
    fun sideBySideCardsEndAtTheSameHeight() {
        fun assertSameBottom(left: String, right: String) {
            val leftBounds = rule.onNodeWithTag(left).getUnclippedBoundsInRoot()
            val rightBounds = rule.onNodeWithTag(right).getUnclippedBoundsInRoot()
            assumeTrue("한 줄 배치에서는 비교할 필요가 없다", leftBounds.top == rightBounds.top)
            assertEquals(leftBounds.bottom, rightBounds.bottom)
        }
        // 운동이 없어 왼쪽이 더 길 때
        assertSameBottom("알림 시간", "운동 목록")
        openSettings()
        assertSameBottom("언제", "무슨 운동")
        // 운동이 많아 오른쪽이 더 길 때
        rule.onNodeWithText("운동과 횟수").performTextInput("a,b,c,d,e,f,g,h")
        rule.onNodeWithText("추가").performClick()
        assertSameBottom("언제", "무슨 운동")
        rule.onNodeWithContentDescription("뒤로").performScrollTo().performClick()
        assertSameBottom("알림 시간", "운동 목록")
    }

    @Test
    fun daysIntervalAndDeletionAreSaved() {
        openSettings()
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
