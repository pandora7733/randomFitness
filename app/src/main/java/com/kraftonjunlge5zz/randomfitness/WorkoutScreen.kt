package com.kraftonjunlge5zz.randomfitness

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassScene
import com.kraftonjunlge5zz.randomfitness.ui.theme.RandomFitnessTheme
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val timeFormat = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN)

/** 메인 화면과 설정 화면을 오간다. 유리 배경은 두 화면이 함께 쓴다. */
@Composable
fun WorkoutScreen(
    config: WorkoutConfig,
    nextAlarm: Instant?,
    canNotify: Boolean,
    themeMode: ThemeMode,
    background: ImageBitmap?,
    onChange: (WorkoutConfig) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPickBackground: () -> Unit,
    onResetBackground: () -> Unit,
    onDrawNow: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    var inSettings by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = inSettings) { inSettings = false }
    GlassScene(Modifier.fillMaxSize(), background) {
        Crossfade(inSettings, label = "screen") { showSettings ->
            if (showSettings) {
                SettingsScreen(
                    themeMode = themeMode,
                    hasCustomBackground = background != null,
                    onThemeModeChange = onThemeModeChange,
                    onPickBackground = onPickBackground,
                    onResetBackground = onResetBackground,
                    onBack = { inSettings = false },
                )
            } else {
                HomeScreen(
                    config = config,
                    nextAlarm = nextAlarm,
                    canNotify = canNotify,
                    onChange = onChange,
                    onDrawNow = onDrawNow,
                    onOpenSettings = { inSettings = true },
                    onOpenNotificationSettings = onOpenNotificationSettings,
                )
            }
        }
    }
}

/** 두 화면이 함께 쓰는 틀. 넓은 화면에서는 [content]에 twoColumns = true를 넘긴다. */
@Composable
internal fun ScreenFrame(
    header: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.(twoColumns: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val twoColumns = maxWidth >= 800.dp
        // 여백을 스크롤 안쪽에 두어 카드가 상태 표시줄 아래로 자연스럽게 지나가게 한다.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .widthIn(max = if (twoColumns) 1100.dp else 600.dp)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = header,
            )
            content(twoColumns)
        }
    }
}

@Composable
internal fun ScreenTitle(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier,
    color = MaterialTheme.colorScheme.onBackground,
    style = MaterialTheme.typography.headlineLarge,
    fontWeight = FontWeight.Bold,
)

/** 카드 두 개를 나란히 놓을 때는 더 긴 쪽에 맞춰 하단 높이를 같게 하고, 좁은 화면에서는 위아래로 쌓는다. */
@Composable
internal fun CardPair(
    twoColumns: Boolean,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    if (twoColumns) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            first(Modifier.weight(1f).fillMaxHeight())
            second(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        first(Modifier)
        second(Modifier)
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
            themeMode = ThemeMode.SYSTEM,
            background = null,
            onChange = {},
            onThemeModeChange = {},
            onPickBackground = {},
            onResetBackground = {},
            onDrawNow = {},
            onOpenNotificationSettings = {},
        )
    }
}
