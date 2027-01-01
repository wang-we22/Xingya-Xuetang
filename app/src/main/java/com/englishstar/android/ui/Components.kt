package com.englishstar.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 触感反馈总开关：由 AppRoot 根据设置项提供 */
val LocalHapticsEnabled = compositionLocalOf { true }

/**
 * M3 Expressive 弹性挤压反馈（Jelly / Squish）：
 * 弹簧参数全部取自主题的 MotionScheme（spatial spec 允许轻微超调），不再硬写时长：
 * - 按下：纵向压扁到 0.87、横向压到 0.93，像按在一块有弹性的果冻按钮上；
 * - 松手：同一套 spatial 弹簧自然回弹到 1.0，可被再次按压中途打断重定向；
 * - 触感反馈受设置里的「按压触感反馈」开关控制。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed && hapticsOn) {
            try {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } catch (_: Throwable) {
                // 个别设备不支持触感反馈，忽略
            }
        }
    }
    val motion = MaterialTheme.motionScheme
    val sx by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = motion.fastSpatialSpec<Float>(),
        label = "pressScaleX"
    )
    val sy by animateFloatAsState(
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = motion.fastSpatialSpec<Float>(),
        label = "pressScaleY"
    )
    return this.graphicsLayer {
        scaleX = sx
        scaleY = sy
    }
}

/** 带挤压弹性反馈的 M3E 胶囊按钮：按下压扁、松手过冲回弹 */
@Composable
fun SquishButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp? = null,
    fillWidth: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    if (LocalAppleStyle.current) {
        AppleGlassSquishButton(
            onClick = onClick,
            modifier = Modifier.then(modifier).then(if (fillWidth) Modifier.fillMaxWidth() else Modifier),
            enabled = enabled,
            height = height,
            fillWidth = fillWidth,
            content = content
        )
        return
    }
    Button(
        onClick = onClick,
        interactionSource = interaction,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = modifier
            .pressScale(interaction)
            .then(if (height != null) Modifier.height(height) else Modifier),
        content = content
    )
}

/**
 * M3 Expressive 演示片里的「大色块漂浮背景」：
 * 用径向渐变画出边缘完全柔化的三团色块，缓慢漂移，避免硬边圆圈显得生硬。
 */
@Composable
fun ExpressiveBackdrop(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiaryContainer
    val secondary = MaterialTheme.colorScheme.secondaryContainer
    val t by rememberInfiniteTransition(label = "backdrop").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "t"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun blob(color: Color, cx: Float, cy: Float, r: Float, alpha: Float) {
            val center = Offset(cx, cy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
        blob(primary, w * (0.90f - 0.08f * t), h * (0.05f + 0.02f * t), w * 0.62f, 0.55f)
        blob(tertiary, w * (-0.06f + 0.12f * t), h * (0.11f + 0.03f * t), w * 0.52f, 0.42f)
        blob(secondary, w * (0.40f + 0.10f * t), h * (-0.01f + 0.02f * t), w * 0.42f, 0.32f)
    }
}

/** 年级切换胶囊：点开列出 1–6 年级（带各科单元数），切换后所有页面即时生效 */
@Composable
fun GradePill(state: AppState, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    Box(modifier = modifier) {
        Surface(
            onClick = { open = true },
            interactionSource = interaction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.pressScale(interaction)
        ) {
            Row(
                modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    state.currentGrade().name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = "切换年级")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            state.grades.forEach { gd ->
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                gd.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "语文 ${gd.chinese.units.size} 单元 · 数学 ${gd.mathJj.units.size} 单元 · 英语 ${gd.english.units.size} 单元",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingIcon = if (gd.grade == state.grade) {
                        { Icon(Icons.Default.Check, contentDescription = "当前年级") }
                    } else null,
                    onClick = {
                        state.updateGrade(gd.grade)
                        open = false
                    }
                )
            }
        }
    }
}

/** 页面顶部的大标题区：小标签 + 特粗大标题 + 副标题（M3E 特粗紧排字风格） */
@Composable
fun ExpressiveHeader(
    kicker: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            kicker,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.6).sp),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 区块小标题（M3E 演示片里那种特粗标题 + 小色点） */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(12.dp)
        ) {}
        Text(
            text,
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.3).sp),
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

/** 色调圆形图标底座 */
@Composable
fun IconBadge(
    icon: ImageVector,
    container: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Int = 48
) {
    Surface(
        shape = CircleShape,
        color = container,
        modifier = modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size((size * 0.5f).dp)
            )
        }
    }
}

/**
 * M3 Expressive 的「大色块」装饰形状：用 MaterialShapes 里的圆润多边形（Cookie / 三叶草 / 花瓣…）
 * 裁出一块纯色块，叠在卡片角落做层次，不需要图片资源也不吃性能。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapeBlob(
    polygon: RoundedPolygon,
    color: Color,
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    alpha: Float = 1f
) {
    val shape = polygon.toShape()
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = rotation
                this.alpha = alpha
            }
            .clip(shape)
            .background(color)
    )
}

/** M3E 小标签：实心胶囊 + 粗体文字 */
@Composable
fun ExpressiveTag(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
