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
import com.kraftonjunlge5zz.randomfitness.ui.glass.SectionCard
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dateTimeFormat = DateTimeFormatter.ofPattern("M월 d일 (E) a h:mm", Locale.KOREAN)

/** 알림을 켜고 끄고, 지금 설정을 한눈에 보는 화면. */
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
            // 설정을 마쳐야 알림이 울리므로, 빠진 것이 있으면 버튼을 강조한다.
            GlassButton("설정", onOpenSettings, icon = R.drawable.ic_settings, prominent = config.problem != null)
        },
    ) { twoColumns ->
        StatusCard(config, nextAlarm, onChange)
        if (config.enabled && !canNotify) PermissionCard(onOpenNotificationSettings)
        CardPair(
            twoColumns,
            first = { ScheduleSummary(config, it) },
            second = { ExerciseSummary(config.exercises, it) },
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

@Composable
private fun ScheduleSummary(config: WorkoutConfig, modifier: Modifier) {
    SectionCard("알림 시간", modifier) {
        Text(
            DayOfWeek.entries.filter { it in config.days }
                .joinToString(" · ") { it.getDisplayName(TextStyle.SHORT, Locale.KOREAN) }
                .ifEmpty { "요일 없음" },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "${timeFormat.format(config.start)} ~ ${timeFormat.format(config.end)}",
            style = MaterialTheme.typography.headlineSmall,
        )
        val count = config.slots().size
        if (count > 0) {
            Text(
                "${config.intervalMinutes}분마다, 하루 ${count}번",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExerciseSummary(exercises: List<String>, modifier: Modifier) {
    SectionCard("운동 목록", modifier) {
        if (exercises.isEmpty()) {
            Text(
                "아직 없어요. 설정에서 운동을 추가해 주세요.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                exercises.forEach { Text(it, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
