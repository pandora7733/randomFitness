package com.kraftonjunlge5zz.randomfitness.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import kotlin.math.max
import kotlin.math.roundToInt

private val LocalBackdrop = staticCompositionLocalOf<GraphicsLayer> { error("GlassScene 안에서만 쓸 수 있다") }

/**
 * 유리 뒤로 비칠 배경을 그린다. [image]가 없으면 기본 배경을 쓴다.
 * 유리가 위치를 맞출 수 있도록 창의 (0, 0)에서 시작해야 한다.
 */
@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    image: ImageBitmap? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberGraphicsLayer()
    val dark = isSystemInDarkTheme()
    val palette = if (dark) DarkScene else LightScene
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            // record 안에서 dp를 px로 바꾸면 Compose가 density를 무한히 되물어 앱이 죽으므로 미리 계산한다.
            val veilFade = 200.dp.toPx()
            backdrop.record { if (image != null) drawImageScene(image, dark, veilFade) else drawScene(palette) }
            drawLayer(backdrop)
        }
        CompositionLocalProvider(LocalBackdrop provides backdrop) { content() }
    }
}

/**
 * 뒤 배경을 흐리게 비추고 가장자리에서 렌즈처럼 굴절시키는 유리판.
 * 굴절은 Android 13부터 되고, Android 12에서는 흐림 효과만 적용된다.
 */
@Composable
fun Modifier.liquidGlass(cornerRadius: Dp, tint: Color = Color.Unspecified): Modifier {
    val backdrop = LocalBackdrop.current
    val glass = rememberGraphicsLayer()
    val dark = isSystemInDarkTheme()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawWithCache {
            val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2)
            val blur = RenderEffect.createBlurEffect(12.dp.toPx(), 12.dp.toPx(), Shader.TileMode.CLAMP)
            glass.renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                RenderEffect.createChainEffect(lensEffect(size, radius, 28.dp.toPx(), 44.dp.toPx()), blur)
            } else {
                blur
            }.asComposeRenderEffect()

            val outline = Path().apply {
                addRoundRect(RoundRect(size.toRect(), CornerRadius(radius)))
            }
            val base = if (dark) Color(0xFF0B1218).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.48f)
            val sheen = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.12f else 0.35f),
                1f to Color.Transparent,
                endY = 96.dp.toPx(),
            )
            val rim = rimBrush(dark)
            val rimWidth = 1.5.dp.toPx()
            onDrawBehind {
                glass.record { translate(-position.x, -position.y) { drawLayer(backdrop) } }
                clipPath(outline) {
                    drawLayer(glass)
                    drawRect(base)
                    if (tint != Color.Unspecified) drawRect(tint)
                    drawRect(sheen)
                }
                drawRoundRect(
                    brush = rim,
                    topLeft = Offset(rimWidth / 2, rimWidth / 2),
                    size = Size(size.width - rimWidth, size.height - rimWidth),
                    cornerRadius = CornerRadius(radius - rimWidth / 2),
                    style = Stroke(rimWidth),
                )
            }
        }
}

/** 유리판 위에 올리는 버튼과 입력 칸. 배경을 다시 굴절시키지 않고 얇은 유리처럼만 보이게 한다. */
@Composable
fun Modifier.glassInset(shape: Shape, fill: Color = glassFill()): Modifier =
    background(fill, shape).border(1.dp, rimBrush(isSystemInDarkTheme()), shape)

@Composable
fun glassFill(): Color = Color.White.copy(alpha = if (isSystemInDarkTheme()) 0.10f else 0.50f)

/** 왼쪽 위에서 빛이 들어와 오른쪽 아래로 빠져나가는 테두리 하이라이트. */
private fun rimBrush(dark: Boolean): Brush = Brush.linearGradient(
    0f to Color.White.copy(alpha = if (dark) 0.60f else 0.95f),
    0.35f to Color.White.copy(alpha = if (dark) 0.12f else 0.40f),
    0.70f to Color.White.copy(alpha = if (dark) 0.08f else 0.30f),
    1f to Color.White.copy(alpha = if (dark) 0.40f else 0.80f),
)

private class ScenePalette(
    val top: Color,
    val bottom: Color,
    val coral: Color,
    val teal: Color,
    val blue: Color,
)

private val DarkScene = ScenePalette(
    top = Color(0xFF0C1A24),
    bottom = Color(0xFF070B12),
    coral = Color(0xFFF0603A),
    teal = Color(0xFF13A598),
    blue = Color(0xFF2F6BFF),
)

private val LightScene = ScenePalette(
    top = Color(0xFFF2F6F9),
    bottom = Color(0xFFDCE8F0),
    coral = Color(0xFFFF9B7D),
    teal = Color(0xFF7ADBD0),
    blue = Color(0xFF8FB6FF),
)

/**
 * 이미지를 화면에 꽉 차게 잘라 그리고, 어떤 사진이어도 글자가 읽히도록 화면 모드에 맞는 막을 덮는다.
 * 제목과 상태 표시줄은 유리 없이 배경 위에 바로 놓이므로 위쪽을 더 진하게 한다.
 */
private fun DrawScope.drawImageScene(image: ImageBitmap, dark: Boolean, veilFade: Float) {
    val scale = max(size.width / image.width, size.height / image.height)
    val visible = IntSize(
        (size.width / scale).roundToInt().coerceIn(1, image.width),
        (size.height / scale).roundToInt().coerceIn(1, image.height),
    )
    drawImage(
        image = image,
        srcOffset = IntOffset((image.width - visible.width) / 2, (image.height - visible.height) / 2),
        srcSize = visible,
        dstSize = size.toIntSize(),
        filterQuality = FilterQuality.Medium,
    )
    val veil = if (dark) Color.Black else Color.White
    drawRect(
        Brush.verticalGradient(
            0f to veil.copy(alpha = 0.55f),
            1f to veil.copy(alpha = 0.40f),
            endY = veilFade,
        ),
    )
}

/** 유리 가장자리에서 휘어지는 것이 보이도록, 윤곽이 뚜렷한 구를 카드 경계에 걸치게 놓는다. */
private fun DrawScope.drawScene(palette: ScenePalette) {
    drawRect(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
    val unit = size.minDimension
    orb(palette.blue, Offset(size.width * 0.52f, size.height * 0.40f), unit * 0.30f)
    orb(palette.coral, Offset(size.width * 0.86f, size.height * 0.12f), unit * 0.24f)
    orb(palette.teal, Offset(size.width * 0.13f, size.height * 0.66f), unit * 0.28f)
    orb(palette.coral, Offset(size.width * 0.72f, size.height * 0.86f), unit * 0.15f)
}

private fun DrawScope.orb(color: Color, center: Offset, radius: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to color.copy(alpha = 0.45f),
            1f to Color.Transparent,
            center = center,
            radius = radius * 2f,
        ),
        radius * 2f,
        center,
    )
    drawCircle(
        Brush.linearGradient(
            0f to color,
            1f to color.copy(alpha = 0.25f),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius),
        ),
        radius,
        center,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(size: Size, radius: Float, edge: Float, strength: Float): RenderEffect {
    val shader = RuntimeShader(LENS_SHADER).apply {
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("radius", radius)
        setFloatUniform("edge", edge)
        setFloatUniform("strength", strength)
    }
    return RenderEffect.createRuntimeShaderEffect(shader, "content")
}

// 가장자리에서 edge 픽셀 안쪽까지를 둥근 렌즈로 보고, 바깥으로 갈수록 더 안쪽의 배경을 끌어온다.
// 빨강과 파랑을 조금 다르게 꺾어 유리 끝의 색 번짐을 만든다.
private const val LENS_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float edge;
uniform float strength;

float outside(float2 p) {
    float2 q = abs(p) - size * 0.5 + radius;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
}

half4 main(float2 xy) {
    float2 p = xy - size * 0.5;
    float t = clamp(1.0 + outside(p) / edge, 0.0, 1.0);
    float2 slope = float2(
        outside(p + float2(1.0, 0.0)) - outside(p - float2(1.0, 0.0)),
        outside(p + float2(0.0, 1.0)) - outside(p - float2(0.0, 1.0)));
    float2 normal = slope / max(length(slope), 0.001);
    float2 bend = normal * (1.0 - sqrt(1.0 - t * t)) * strength;

    half4 color = content.eval(xy - bend);
    color.r = content.eval(xy - bend * 1.15).r;
    color.b = content.eval(xy - bend * 0.85).b;
    half luma = dot(color.rgb, half3(0.2126, 0.7152, 0.0722));
    color.rgb = clamp(mix(half3(luma), color.rgb, 1.3), 0.0, 1.0);
    return color;
}
"""
