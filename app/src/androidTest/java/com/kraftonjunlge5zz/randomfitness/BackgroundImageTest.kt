package com.kraftonjunlge5zz.randomfitness

import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import android.view.WindowManager
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class BackgroundImageTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val saved = BackgroundImage.file(context)
    private val picked = File(context.cacheDir, "picked-image")

    /** 테스트가 끝나면 기기에서 쓰던 배경을 그대로 돌려놓는다. */
    private val original = saved.takeIf(File::exists)?.readBytes()

    @Before
    fun setUp() = BackgroundImage.clear(context)

    @After
    fun tearDown() {
        picked.delete()
        if (original != null) saved.writeBytes(original) else saved.delete()
        BackgroundImage.load(context, force = true)
    }

    private fun writePicked(width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        picked.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }
    }

    private fun replace() = runBlocking { BackgroundImage.replace(context, Uri.fromFile(picked)) }

    private fun currentSize() = BackgroundImage.current?.let { it.width to it.height }

    @Test
    fun largeImageIsShrunkToTheScreenAndOutlivesTheOriginal() {
        val screen = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val longestEdge = maxOf(screen.width(), screen.height())
        writePicked(longestEdge * 2, longestEdge)
        replace()
        assertEquals(longestEdge to longestEdge / 2, currentSize())

        picked.delete()
        BackgroundImage.load(context, force = true)
        assertEquals(longestEdge to longestEdge / 2, currentSize())
    }

    @Test
    fun photoTakenSidewaysIsTurnedUpright() {
        writePicked(400, 200)
        ExifInterface(picked.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        replace()
        assertEquals(200 to 400, currentSize())
    }

    @Test
    fun unreadableImageKeepsThePreviousBackground() {
        writePicked(300, 200)
        replace()
        picked.writeText("이미지가 아님")
        assertThrows(IOException::class.java) { replace() }
        assertEquals(300 to 200, currentSize())
        BackgroundImage.load(context, force = true)
        assertEquals(300 to 200, currentSize())
    }

    @Test
    fun resetButtonGoesBackToTheDefaultBackground() {
        rule.onNodeWithText("설정").performClick()
        rule.onNodeWithText("기본 배경으로").assertIsNotEnabled()

        writePicked(300, 200)
        replace()
        rule.onNodeWithText("기본 배경으로").assertIsEnabled().performClick()
        rule.onNodeWithText("기본 배경으로").assertIsNotEnabled()
        assertNull(BackgroundImage.current)
        assertFalse(saved.exists())
    }
}
