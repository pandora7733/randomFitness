package com.kraftonjunlge5zz.randomfitness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.theme.RandomFitnessTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN)
private val dateTimeFormat = DateTimeFormatter.ofPattern("M월 d일 (E) a h:mm", Locale.KOREAN)

@Composable
fun WorkoutScreen(
    config: WorkoutConfig,
    nextAlarm: Instant?,
    canNotify: Boolean,
    onChange: (WorkoutConfig) -> Unit,
    onDrawNow: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    Scaffold { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val twoColumns = maxWidth >= 800.dp
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = if (twoColumns) 1100.dp else 600.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("랜덤 운동", style = MaterialTheme.typography.headlineLarge)
                StatusCard(config, nextAlarm, onChange)
                if (config.enabled && !canNotify) PermissionCard(onOpenNotificationSettings)
                if (twoColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ScheduleCard(config, onChange, Modifier.weight(1f))
                        ExerciseCard(config, onChange, onDrawNow, Modifier.weight(1f))
                    }
                } else {
                    ScheduleCard(config, onChange)
                    ExerciseCard(config, onChange, onDrawNow)
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    config: WorkoutConfig,
    nextAlarm: Instant?,
    onChange: (WorkoutConfig) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (nextAlarm != null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
        ),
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
            Switch(checked = config.enabled, onCheckedChange = null)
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
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("알림 권한이 꺼져 있어서 운동을 알려드릴 수 없어요.", Modifier.weight(1f))
            TextButton(
                onClick = onOpenNotificationSettings,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) { Text("설정 열기") }
        }
    }
}

@Composable
private fun SectionCard(title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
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
        OutlinedTextField(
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
            modifier = Modifier.fillMaxWidth(),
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
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = CircleShape,
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = onToggle)
            .semantics { contentDescription = fullName },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(day.getDisplayName(TextStyle.SHORT, Locale.KOREAN), style = MaterialTheme.typography.titleMedium)
        }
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
    OutlinedCard(onClick = { open = true }, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(timeFormat.format(time), style = MaterialTheme.typography.titleLarge)
        }
    }
    if (open) {
        val state = rememberTimePickerState(time.hour, time.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { open = false },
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
    onDrawNow: () -> Unit,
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
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("운동과 횟수") },
                placeholder = { Text("푸시업 50개, 스쿼트 100개") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = ::add, enabled = input.isNotBlank()) { Text("추가") }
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
                    if (index > 0) HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(exercise, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TextButton(
                            onClick = { onChange(config.copy(exercises = config.exercises - exercise)) },
                            modifier = Modifier.semantics { contentDescription = "$exercise 삭제" },
                        ) { Text("삭제") }
                    }
                }
            }
            OutlinedButton(onClick = onDrawNow, modifier = Modifier.fillMaxWidth()) {
                Text("지금 하나 뽑아서 알림 받기")
            }
        }
    }
}

@Preview(widthDp = 866, heightDp = 700)
@Composable
private fun WorkoutScreenPreview() {
    RandomFitnessTheme {
        WorkoutScreen(
            config = WorkoutConfig(exercises = listOf("푸시업 50개", "스쿼트 100개", "크런치 30개")),
            nextAlarm = null,
            canNotify = true,
            onChange = {},
            onDrawNow = {},
            onOpenNotificationSettings = {},
        )
    }
}
