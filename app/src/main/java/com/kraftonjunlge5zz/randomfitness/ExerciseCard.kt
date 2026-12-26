package com.kraftonjunlge5zz.randomfitness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.InsetShape
import com.kraftonjunlge5zz.randomfitness.ui.glass.SectionCard
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassFieldColors
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassInset

/** 뽑을 운동을 추가하고 지우는 카드. */
@Composable
internal fun ExerciseCard(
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
