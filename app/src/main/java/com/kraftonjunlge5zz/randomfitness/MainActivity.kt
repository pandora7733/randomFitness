package com.kraftonjunlge5zz.randomfitness

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kraftonjunlge5zz.randomfitness.ui.theme.RandomFitnessTheme
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private var config by mutableStateOf(WorkoutConfig())
    private var canNotify by mutableStateOf(true)
    private var now by mutableStateOf(Instant.now())

    private val notificationPermission = registerForActivityResult(RequestPermission()) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WorkoutNotifier.createChannel(this)
        config = ConfigStore(this).load()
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
                    onChange = ::update,
                    onDrawNow = ::drawNow,
                    onOpenNotificationSettings = ::openNotificationSettings,
                )
            }
        }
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
