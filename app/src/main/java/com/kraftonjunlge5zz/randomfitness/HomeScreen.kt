package com.kraftonjunlge5zz.randomfitness

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassPanel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTimeFormat = DateTimeFormatter.ofPattern("M월 d일 (E) a h:mm", Locale.KOREAN)

/** 알림을 켜고 끄고, 언제 무슨 운동을 할지 정하는 화면. 바꾸는 즉시 저장되고 다시 예약된다. */
@Composable
internal fun HomeScreen(
    config: WorkoutConfig,
    nextAlarm: Instant?,
    canNotify: Boolean,
    onChange: (WorkoutConfig) -> Unit,
    onDrawNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    ScreenFrame(
        header = {
            ScreenTitle("랜덤 운동", Modifier.weight(1f))
            GlassButton("설정", onOpenSettings, icon = R.drawable.ic_settings)
        },
    ) { twoColumns ->
        StatusCard(config, nextAlarm, onChange)
        if (config.enabled && !canNotify) PermissionCard(onOpenNotificationSettings)
        CardPair(
            twoColumns,
            first = { ScheduleCard(config, onChange, it) },
            second = { ExerciseCard(config, onChange, it) },
        )
        DrawNowButton(enabled = config.exercises.isNotEmpty(), onDrawNow)
    }
}

/** 카드와 같은 유리판 하나로 된 큰 버튼. */
@Composable
private fun DrawNowButton(enabled: Boolean, onClick: () -> Unit) {
    GlassPanel {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "지금 하나 뽑아서 알림 받기",
                modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun StatusCard(
    config: WorkoutConfig,
    nextAlarm: Instant?,
    onChange: (WorkoutConfig) -> Unit,
) {
    GlassPanel(
        tint = if (nextAlarm != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Unspecified,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = config.enabled,
                    role = Role.Switch,
                    onValueChange = { onChange(config.copy(enabled = it)) },
                )
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("운동 알림", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when {
                        nextAlarm != null ->
                            "다음 알림 " + dateTimeFormat.format(nextAlarm.atZone(ZoneId.systemDefault()))
                        config.problem != null -> config.problem!!.message
                        else -> "꺼져 있어요"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = Color.White.copy(alpha = 0.5f),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.35f),
                ),
            )
        }
    }
}

private val ConfigProblem.message
    get() = when (this) {
        ConfigProblem.NO_EXERCISES -> "운동을 하나 이상 추가해 주세요"
        ConfigProblem.NO_DAYS -> "요일을 하나 이상 골라 주세요"
        ConfigProblem.INVALID_INTERVAL -> "알림 간격을 입력해 주세요"
        ConfigProblem.END_BEFORE_START -> "종료 시간을 시작 시간보다 늦게 설정해 주세요"
    }

@Composable
private fun PermissionCard(onOpenNotificationSettings: () -> Unit) {
    GlassPanel(tint = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("알림 권한이 꺼져 있어서 운동을 알려드릴 수 없어요.", Modifier.weight(1f))
            GlassButton("설정 열기", onOpenNotificationSettings)
        }
    }
}
