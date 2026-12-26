package com.kraftonjunlge5zz.randomfitness

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

/** 사용자가 고른 배경 이미지. 원본을 지워도 남도록 화면 크기로 줄여 앱 안에 복사해 둔다. */
object BackgroundImage {
    /** 고른 이미지가 없으면 null이고, 이때는 기본 배경을 그린다. */
    var current by mutableStateOf<ImageBitmap?>(null)
        private set

    private var loaded = false

    /** 저장된 이미지를 읽는다. 한 번 읽은 뒤에는 [force]일 때만 다시 읽는다. */
    fun load(context: Context, force: Boolean = false) {
        if (loaded && !force) return
        loaded = true
        current = file(context).takeIf(File::exists)?.let { saved ->
            runCatching { ImageDecoder.decodeBitmap(ImageDecoder.createSource(saved)).asImageBitmap() }.getOrNull()
        }
    }

    /**
     * [uri]의 이미지로 바꾼다. 열 수 없는 이미지면 예외를 던지고 지금 배경은 그대로 둔다.
     * 저장하는 중에 화면을 돌려도 끊기지 않는다.
     */
    @Throws(IOException::class)
    suspend fun replace(context: Context, uri: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val screen = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        val longestEdge = maxOf(screen.width(), screen.height())
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = longestEdge.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
        // 다 쓴 다음에 바꿔 끼워서, 중간에 실패해도 이전 이미지가 깨지지 않게 한다.
        val temp = File(context.filesDir, "background.tmp")
        val written = temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        if (!written || !temp.renameTo(file(context))) throw IOException("배경 이미지를 저장하지 못했다")
        load(context, force = true)
    }

    fun clear(context: Context) {
        file(context).delete()
        current = null
    }

    internal fun file(context: Context) = File(context.filesDir, "background.jpg")
}
