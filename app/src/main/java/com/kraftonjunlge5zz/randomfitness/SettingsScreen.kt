package com.kraftonjunlge5zz.randomfitness

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassIconButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassPanel
import com.kraftonjunlge5zz.randomfitness.ui.glass.InsetShape
import com.kraftonjunlge5zz.randomfitness.ui.glass.PanelRadius
import com.kraftonjunlge5zz.randomfitness.ui.glass.SectionCard
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassFieldColors
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassFill
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassInset
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** 알림 시간과 운동을 편집하는 화면. 바꾸는 즉시 저장되고 다시 예약된다. */
@Composable
internal fun SettingsScreen(
    config: WorkoutConfig,
    onChange: (WorkoutConfig) -> Unit,
    onBack: () -> Unit,
) {
    ScreenFrame(
        header = {
            GlassIconButton(R.drawable.ic_back, "뒤로", onBack)
            ScreenTitle("설정")
        },
    ) { twoColumns ->
        config.problem?.let { problem ->
            GlassPanel(tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)) {
                Text(
                    problem.message,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        CardPair(
            twoColumns,
            first = { ScheduleCard(config, onChange, it) },
            second = { ExerciseCard(config, onChange, it) },
        )
    }
}

@Composable
private fun ScheduleCard(
    config: WorkoutConfig,
    onChange: (WorkoutConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard("언제", modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayOfWeek.entries.forEach { day ->
                DayToggle(
                    day = day,
                    selected = day in config.days,
                    onToggle = { on ->
                        onChange(config.copy(days = if (on) config.days + day else config.days - day))
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeField("시작", config.start, { onChange(config.copy(start = it)) }, Modifier.weight(1f))
            TimeField("종료", config.end, { onChange(config.copy(end = it)) }, Modifier.weight(1f))
        }
        // 입력 중 빈 칸을 허용하기 위해 글자를 따로 들고 있는다.
        var intervalText by rememberSaveable {
            mutableStateOf(config.intervalMinutes.takeIf { it > 0 }?.toString().orEmpty())
        }
        TextField(
            value = intervalText,
            onValueChange = { input ->
                intervalText = input.filter { it in '0'..'9' }.take(3)
                onChange(config.copy(intervalMinutes = intervalText.toIntOrNull() ?: 0))
            },
            label = { Text("간격") },
            suffix = { Text("분마다") },
            isError = config.problem == ConfigProblem.INVALID_INTERVAL,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            colors = glassFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .glassInset(InsetShape),
        )
        val slots = config.slots()
        if (slots.isNotEmpty()) {
            val times = slots.map(timeFormat::format)
            Text(
                text = "하루 ${times.size}번: " +
                    if (times.size <= 3) times.joinToString(", ")
                    else "${times[0]}, ${times[1]} … ${times.last()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayToggle(
    day: DayOfWeek,
    selected: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullName = day.getDisplayName(TextStyle.FULL, Locale.KOREAN)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .glassInset(CircleShape, if (selected) colors.primary.copy(alpha = 0.9f) else glassFill())
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = onToggle)
            .semantics { contentDescription = fullName },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.getDisplayName(TextStyle.SHORT, Locale.KOREAN),
            color = if (selected) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeField(
    label: String,
    time: LocalTime,
    onChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier
            .clip(InsetShape)
            .glassInset(InsetShape)
            .clickable(role = Role.Button) { open = true }
            .padding(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(timeFormat.format(time), style = MaterialTheme.typography.titleLarge)
    }
    if (open) {
        val state = rememberTimePickerState(time.hour, time.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(PanelRadius),
            title = { Text("$label 시간") },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    open = false
                    onChange(LocalTime.of(state.hour, state.minute))
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("취소") } },
        )
    }
}

@Composable
private fun ExerciseCard(
    config: WorkoutConfig,
    onChange: (WorkoutConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("") }
    fun add() {
        val added = parseExercises(input)
        if (added.isNotEmpty()) onChange(config.copy(exercises = (config.exercises + added).distinct()))
        input = ""
    }
    SectionCard("무슨 운동", modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("운동과 횟수") },
                placeholder = { Text("푸시업 50개, 스쿼트 100개") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                colors = glassFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .glassInset(InsetShape),
            )
            GlassButton("추가", ::add, enabled = input.isNotBlank(), prominent = true)
        }
        if (config.exercises.isEmpty()) {
            Text(
                "여기에 넣은 운동 중 하나를 랜덤으로 뽑아 알려드려요.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                config.exercises.forEachIndexed { index, exercise ->
                    if (index > 0) HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.15f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(exercise, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TextButton(
                            onClick = { onChange(config.copy(exercises = config.exercises - exercise)) },
                            modifier = Modifier.semantics { contentDescription = "$exercise 삭제" },
                        ) { Text("삭제") }
                    }
                }
            }
        }
    }
}
