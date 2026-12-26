package com.kraftonjunlge5zz.randomfitness

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.kraftonjunlge5zz.randomfitness.ui.theme.RandomFitnessTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private var config by mutableStateOf(WorkoutConfig())
    private var canNotify by mutableStateOf(true)
    private var now by mutableStateOf(Instant.now())
    private var themeMode by mutableStateOf(ThemeMode.SYSTEM)

    private val notificationPermission = registerForActivityResult(RequestPermission()) { refresh() }

    private val backgroundPicker = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) changeBackground(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WorkoutNotifier.createChannel(this)
        config = ConfigStore(this).load()
        // 백업에서 복원된 새 기기에는 저장된 선택만 있고 시스템에는 적용되지 않은 상태다.
        themeMode = ThemeMode.load(this).also { it.apply(this) }
        BackgroundImage.load(this)
        setContent {
            val nextAlarm = config.nextAlarm(now, ZoneId.systemDefault())
            // 앱을 켜 둔 채 알림이 울리면 "다음 알림" 표시도 넘어간다.
            LaunchedEffect(nextAlarm) {
                if (nextAlarm != null) {
                    delay(Duration.between(Instant.now(), nextAlarm).toMillis().coerceAtLeast(0) + 500)
                    now = Instant.now()
                }
            }
            RandomFitnessTheme {
                WorkoutScreen(
                    config = config,
                    nextAlarm = nextAlarm,
                    canNotify = canNotify,
                    themeMode = themeMode,
                    background = BackgroundImage.current,
                    onChange = ::update,
                    onThemeModeChange = ::changeThemeMode,
                    onPickBackground = { backgroundPicker.launch(PickVisualMediaRequest(ImageOnly)) },
                    onResetBackground = { BackgroundImage.clear(this) },
                    onDrawNow = ::drawNow,
                    onOpenNotificationSettings = ::openNotificationSettings,
                )
            }
        }
    }

    /** 다크·라이트가 바뀌면 화면은 다시 그려지지만, 상태 표시줄 아이콘 색은 직접 맞춰야 한다. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        // 백업 복원이나 강제 종료 뒤에도 앱을 열면 예약이 되살아난다.
        AlarmScheduler.reschedule(this)
    }

    private fun refresh() {
        canNotify = WorkoutNotifier.canNotify(this)
        now = Instant.now()
    }

    private fun update(new: WorkoutConfig) {
        val turnedOn = new.enabled && !config.enabled
        config = new
        now = Instant.now()
        ConfigStore(this).save(new)
        AlarmScheduler.reschedule(this)
        if (turnedOn) requestNotificationPermission()
    }

    private fun changeThemeMode(new: ThemeMode) {
        themeMode = new
        new.save(this)
        new.apply(this)
    }

    private fun changeBackground(uri: Uri) {
        lifecycleScope.launch {
            val changed = try {
                BackgroundImage.replace(this@MainActivity, uri)
                true
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }
            if (!changed) {
                Toast.makeText(this@MainActivity, "이 이미지는 열 수 없어요. 다른 이미지를 골라 주세요.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun drawNow() {
        if (canNotify) {
            config.exercises.randomOrNull()?.let { WorkoutNotifier.show(this, it) }
        } else {
            requestNotificationPermission()
        }
    }

    private fun requestNotificationPermission() {
        if (!canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openNotificationSettings() = startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}
