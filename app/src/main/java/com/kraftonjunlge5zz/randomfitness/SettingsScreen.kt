package com.kraftonjunlge5zz.randomfitness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.GlassIconButton
import com.kraftonjunlge5zz.randomfitness.ui.glass.InsetShape
import com.kraftonjunlge5zz.randomfitness.ui.glass.SectionCard
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassFill
import com.kraftonjunlge5zz.randomfitness.ui.glass.glassInset

/** 앱 자체의 설정. 고르는 즉시 적용되고 저장된다. */
@Composable
internal fun SettingsScreen(
    themeMode: ThemeMode,
    hasCustomBackground: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPickBackground: () -> Unit,
    onResetBackground: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenFrame(
        header = {
            GlassIconButton(R.drawable.ic_back, "뒤로", onBack)
            ScreenTitle("설정")
        },
    ) { twoColumns ->
        CardPair(
            twoColumns,
            first = { ThemeCard(themeMode, onThemeModeChange, it) },
            second = { BackgroundCard(hasCustomBackground, onPickBackground, onResetBackground, it) },
        )
    }
}

@Composable
private fun ThemeCard(themeMode: ThemeMode, onChange: (ThemeMode) -> Unit, modifier: Modifier) {
    SectionCard("화면 모드", modifier) {
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                ThemeOption(mode, mode == themeMode, { onChange(mode) }, Modifier.weight(1f))
            }
        }
        Hint("기기 설정을 고르면 태블릿의 다크 모드를 따라가요.")
    }
}

@Composable
private fun BackgroundCard(
    hasCustomBackground: Boolean,
    onPick: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier,
) {
    SectionCard("배경", modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton("이미지 고르기", onPick, Modifier.weight(1f))
            GlassButton("기본 배경으로", onReset, Modifier.weight(1f), enabled = hasCustomBackground)
        }
        Hint("고른 이미지는 앱 안에 복사해 두니 원본을 지워도 괜찮아요.")
    }
}

@Composable
private fun Hint(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun ThemeOption(mode: ThemeMode, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(InsetShape)
            .glassInset(InsetShape, if (selected) colors.primary.copy(alpha = 0.9f) else glassFill())
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            mode.label,
            color = if (selected) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
