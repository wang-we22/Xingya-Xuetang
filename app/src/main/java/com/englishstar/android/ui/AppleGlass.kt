package com.englishstar.android.ui

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qyin.liquidglass.GlassLens
import com.qyin.liquidglass.GlassStyle
import com.qyin.liquidglass.compose.GlassButton
import com.qyin.liquidglass.compose.GlassSwitch
import com.qyin.liquidglass.compose.GlassTabs
import kotlin.math.min

/**
 * 界面风格开关：true = 苹果液态玻璃风（接入开源项目 Qyin Liquid Glass 2.0 / 青音，MIT 许可），
 * false = 谷歌 Material 3 Expressive 风。由 AppRoot 提供，SquishButton 等组件据此切换。
 */
val LocalAppleStyle = compositionLocalOf { false }

/** 当前是否处于深色模式（由 EnglishStarTheme 按 跟随系统/浅色/深色 设置统一提供，背景与玻璃都用它，避免出现半明半暗） */
val LocalAppleDark = compositionLocalOf { false }

// ---------------------------------------------------------------------------
// 苹果风配色（冷白玻璃）：与谷歌风的动态取色 / 种子色独立，切到苹果风后固定用这套冷白体系
// ---------------------------------------------------------------------------

/** 苹果风亮色：冷白半透明玻璃面板 + iOS 蓝主色 */
fun appleLightScheme(): ColorScheme = lightColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E8FF),
    onPrimaryContainer = Color(0xFF00315C),
    secondary = Color(0xFF28A8C4),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEEF6),
    onSecondaryContainer = Color(0xFF00363F),
    tertiary = Color(0xFF5E5CE6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE4E3FF),
    onTertiaryContainer = Color(0xFF1B1A60),
    background = Color(0xFFEFF5FC),
    onBackground = Color(0xFF0B1D33),
    surface = Color(0xFFEFF5FC),
    onSurface = Color(0xFF0B1D33),
    surfaceVariant = Color(0xCCFFFFFF),
    onSurfaceVariant = Color(0xFF41566E),
    outline = Color(0x550B1D33),
    outlineVariant = Color(0x330B1D33),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF5C0A06),
    // 半透明白色面板：盖在冷白壁纸和彩色光斑上，卡片自带「磨砂玻璃」通透感
    surfaceContainerLowest = Color(0xD9FFFFFF),
    surfaceContainerLow = Color(0xBFFFFFFF),
    surfaceContainer = Color(0xA6FFFFFF),
    surfaceContainerHigh = Color(0xB8FFFFFF),
    surfaceContainerHighest = Color(0xCCFFFFFF)
)

/** 苹果风暗色：深蓝黑半透明玻璃 + 亮青蓝主色 */
fun appleDarkScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFF64D2FF),
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF123A55),
    onPrimaryContainer = Color(0xFFD3EEFF),
    secondary = Color(0xFF7CE3F5),
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF123E47),
    onSecondaryContainer = Color(0xFFCFF4FC),
    tertiary = Color(0xFFA5A4FF),
    onTertiary = Color(0xFF1B1A60),
    tertiaryContainer = Color(0xFF2C2B6E),
    onTertiaryContainer = Color(0xFFE4E3FF),
    background = Color(0xFF07111E),
    onBackground = Color(0xFFF0F6FF),
    surface = Color(0xFF07111E),
    onSurface = Color(0xFFF0F6FF),
    surfaceVariant = Color(0x99243B55),
    onSurfaceVariant = Color(0xFFB6C7DB),
    outline = Color(0x66B6C7DB),
    outlineVariant = Color(0x33B6C7DB),
    error = Color(0xFFFF6961),
    onError = Color(0xFF3B0503),
    errorContainer = Color(0xFF5C1B18),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xB30B1626),
    surfaceContainerLow = Color(0xA60F1D30),
    surfaceContainer = Color(0x9C13243A),
    surfaceContainerHigh = Color(0xA6172C46),
    surfaceContainerHighest = Color(0xB31D3552)
)

/** 青音液态玻璃样式：颜色跟随当前主题，反射默认柔和，导航与主按钮用晶莹通透 */
@Composable
fun rememberAppleGlassStyle(crystal: Boolean = false): GlassStyle {
    val cs = MaterialTheme.colorScheme
    val accent = cs.primary.toArgb()
    val foreground = cs.onSurface.toArgb()
    return remember(accent, foreground, crystal) {
        GlassStyle().apply {
            appearance = GlassStyle.Appearance.PERSISTENT
            reflection = if (crystal) GlassStyle.Reflection.CRYSTAL else GlassStyle.Reflection.SOFT
            quality = GlassStyle.Quality.AUTO
            this.accent = accent
            this.foreground = foreground
            thickness = 1.1f
            refraction = 1.1f
            frost = 1f
            opacity = 1f
        }
    }
}

/**
 * 苹果风壁纸底层：冷白底 + 蓝 / 青 / 紫光斑。
 * 画面参数与 [drawAppleWallpaper] 完全一致（同一组色值 / 位置 / 半径），
 * 这样玻璃组件通过 Backdrop 回调折射的壁纸与屏幕上看到的真实背景无缝对齐。
 */
@Composable
fun AppleLiquidBackdrop(modifier: Modifier = Modifier) {
    val dark = LocalAppleDark.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = if (dark) listOf(Color(0xFF04101D), Color(0xFF0B2238), Color(0xFF14263E))
                else listOf(Color(0xFFEAF3FF), Color(0xFFF8FBFF), Color(0xFFE6F1FB)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        fun blob(color: Color, cx: Float, cy: Float, r: Float, alpha: Float) {
            val center = Offset(cx, cy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.5f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
        if (dark) {
            blob(Color(0xFF2F8FFF), w * 0.172f, h * 0.126f, w * 0.78f, 0.55f)
            blob(Color(0xFF19C3B3), w * 0.892f, h * 0.314f, w * 0.64f, 0.40f)
            blob(Color(0xFF7B6CFF), w * 0.542f, h * 0.868f, w * 0.72f, 0.38f)
        } else {
            blob(Color(0xFF7CC4FF), w * 0.148f, h * 0.110f, w * 0.80f, 0.52f)
            blob(Color(0xFF8FE9E0), w * 0.922f, h * 0.338f, w * 0.64f, 0.40f)
            blob(Color(0xFFB7A8FF), w * 0.485f, h * 0.886f, w * 0.74f, 0.30f)
            blob(Color(0xFFFFD9B8), w * 0.758f, h * 0.630f, w * 0.42f, 0.26f)
        }
        drawLine(
            color = Color.White.copy(alpha = if (dark) 0.05f else 0.35f),
            start = Offset(-w * 0.1f, h * 0.22f),
            end = Offset(w * 1.1f, h * 0.02f),
            strokeWidth = min(w, h) * 0.06f
        )
    }
}

/**
 * 用 Android Canvas 画出与 Compose 版 [AppleLiquidBackdrop] 完全一致的壁纸，
 * 作为 GlassLens.Backdrop 的真实背景来源。
 *
 * 坐标约定：GlassLens 传入的 canvas 已把「玻璃组件左上角」映射为 (0,0)，
 * 因此壁纸在根坐标系里的原点要平移到 (dx, dy) = (-组件在根布局里的 x, -y)。
 */
private fun drawAppleWallpaper(
    canvas: android.graphics.Canvas,
    rootW: Float,
    rootH: Float,
    dx: Float,
    dy: Float,
    dark: Boolean
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    paint.style = Paint.Style.FILL
    paint.shader = LinearGradient(
        dx, dy, dx + rootW, dy + rootH,
        if (dark) intArrayOf(0xFF04101D.toInt(), 0xFF0B2238.toInt(), 0xFF14263E.toInt())
        else intArrayOf(0xFFEAF3FF.toInt(), 0xFFF8FBFF.toInt(), 0xFFE6F1FB.toInt()),
        null, Shader.TileMode.CLAMP
    )
    canvas.drawRect(dx, dy, dx + rootW, dy + rootH, paint)

    fun blob(color: Int, cx: Float, cy: Float, r: Float, alpha: Float) {
        val c = (color and 0x00FFFFFF) or (((alpha.coerceIn(0f, 1f) * 255f).toInt()) shl 24)
        val c2 = (color and 0x00FFFFFF) or ((((alpha * 0.5f).coerceIn(0f, 1f)) * 255f).toInt() shl 24)
        paint.shader = RadialGradient(
            dx + cx, dy + cy, r,
            intArrayOf(c, c2, 0x00000000),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(dx + cx, dy + cy, r, paint)
    }
    if (dark) {
        blob(0xFF2F8FFF.toInt(), rootW * 0.172f, rootH * 0.126f, rootW * 0.78f, 0.55f)
        blob(0xFF19C3B3.toInt(), rootW * 0.892f, rootH * 0.314f, rootW * 0.64f, 0.40f)
        blob(0xFF7B6CFF.toInt(), rootW * 0.542f, rootH * 0.868f, rootW * 0.72f, 0.38f)
    } else {
        blob(0xFF7CC4FF.toInt(), rootW * 0.148f, rootH * 0.110f, rootW * 0.80f, 0.52f)
        blob(0xFF8FE9E0.toInt(), rootW * 0.922f, rootH * 0.338f, rootW * 0.64f, 0.40f)
        blob(0xFFB7A8FF.toInt(), rootW * 0.485f, rootH * 0.886f, rootW * 0.74f, 0.30f)
        blob(0xFFFFD9B8.toInt(), rootW * 0.758f, rootH * 0.630f, rootW * 0.42f, 0.26f)
    }
    paint.shader = null
    paint.style = Paint.Style.STROKE
    paint.color = android.graphics.Color.argb(if (dark) 13 else 89, 255, 255, 255)
    paint.strokeWidth = min(rootW, rootH) * 0.06f
    canvas.drawLine(dx - rootW * 0.1f, dy + rootH * 0.22f, dx + rootW * 1.1f, dy + rootH * 0.02f, paint)
}

/** 全局只渲染一次的壁纸位图缓存：避免每个玻璃组件、每一帧重复创建渐变/光斑对象，显著降低卡顿 */
private var cachedWallpaperBitmap: android.graphics.Bitmap? = null
private var cachedWallpaperKey: String = ""

@Composable
private fun rememberAppleWallpaperBitmap(): android.graphics.Bitmap {
    val dark = LocalAppleDark.current
    val view = LocalView.current
    val w = if (view.width > 0) view.width else 1080
    val h = if (view.height > 0) view.height else 2400
    return remember(w, h, dark) {
        val key = "$w-$h-$dark"
        val old = cachedWallpaperBitmap
        if (old != null && old.width == w && old.height == h && cachedWallpaperKey == key) {
            old
        } else {
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp)
            drawAppleWallpaper(c, w.toFloat(), h.toFloat(), 0f, 0f, dark)
            cachedWallpaperBitmap = bmp
            cachedWallpaperKey = key
            bmp
        }
    }
}

/**
 * 生成一个「真实背景」回调：告诉青音镜片它背后实际是什么（当前壁纸的精确位置与配色），
 * 这样 GlassLens 在 Android 13+ 会用 AGSL 着色器真正采样、模糊、折射这层背景，
 * 旧系统退回 Canvas 网格折射；不再只是玻璃自身的高光。
 * 注意：position 传 State 对象、不在组合期读取，避免滚动时每帧重组；
 * 绘制时直接采样缓存的壁纸位图，不再每帧重画整张矢量壁纸。
 */
@Composable
fun rememberAppleWallpaperBackdrop(componentPos: State<Offset>): GlassLens.Backdrop {
    val bmp = rememberAppleWallpaperBitmap()
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { isFilterBitmap = true }
    }
    return remember(bmp) {
        GlassLens.Backdrop { canvas ->
            val p = componentPos.value
            canvas.drawBitmap(bmp, -p.x, -p.y, paint)
        }
    }
}

private fun Color.luminanceLocal(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue

/** 苹果风底栏：青音 GlassTabs（真实玻璃镜片 + 拖拽回弹 + 连续切换），并传入壁纸作为真实折射背景 */
@Composable
fun AppleGlassNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val style = rememberAppleGlassStyle(crystal = true)
    val pos = remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberAppleWallpaperBackdrop(pos)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .onGloballyPositioned { pos.value = it.positionInRoot() }
    ) {
        GlassTabs(
            count = TABS.size,
            selected = selected,
            onSelect = onSelect,
            modifier = Modifier.fillMaxSize(),
            style = style,
            backdrop = backdrop
        ) { i ->
            val isSel = selected == i
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    TABS[i].icon,
                    contentDescription = TABS[i].label,
                    tint = if (isSel) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    TABS[i].label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isSel) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 苹果风液态玻璃大卡片（首页 Hero / Bento 统计 / 复习小测等非胶囊元素的玻璃底板）：
 * - 直接读取组件在根布局里的像素坐标，把正后方的壁纸放大 1.12 倍重新绘制（厚玻璃放大折射），
 *   所以卡片里透出来的背景与外部壁纸位置对齐、但被「镜片」放大推开，滚动和切换时会跟着动；
 * - 叠加冷白磨砂渐变 + 顺着圆角走的玻璃边缘高光 + 顶部斜向反光；
 * - 可选 onClick / 染色；纯自绘 Android Canvas，不依赖额外库。
 */
@Composable
fun AppleGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    tintColor: Color = Color.Transparent,
    tintAlpha: Float = 0f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val dark = LocalAppleDark.current
    val pos = remember { mutableStateOf(Offset.Zero) }
    val bmp = rememberAppleWallpaperBitmap()
    val panelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { isFilterBitmap = true }
    }
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val base = modifier
        .onGloballyPositioned { pos.value = it.positionInRoot() }
        .clip(shape)
        .drawWithContent {
            val w = size.width
            val h = size.height
            val nc = drawContext.canvas.nativeCanvas
            val saved = nc.save()
            // 1) 真实背景：直接采样缓存的壁纸位图并放大 1.12 倍（厚玻璃放大折射），不再每帧重画矢量壁纸
            val zoom = 1.12f
            nc.translate(
                -zoom * pos.value.x + w / 2f * (1f - zoom),
                -zoom * pos.value.y + h / 2f * (1f - zoom)
            )
            nc.scale(zoom, zoom)
            nc.drawBitmap(bmp, 0f, 0f, panelPaint)
            // 2) 冷白磨砂遮罩（亮色偏白、暗色偏深）
            val wash = Paint(Paint.ANTI_ALIAS_FLAG)
            wash.shader = LinearGradient(
                0f, 0f, w, h,
                if (dark) intArrayOf(0x33FFFFFF, 0x14FFFFFF, 0x22FFFFFF)
                else intArrayOf(0x8CFFFFFF.toInt(), 0x47FFFFFF, 0x66FFFFFF),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            nc.drawRect(0f, 0f, w, h, wash)
            if (tintAlpha > 0f) {
                val t = tintColor.toArgb()
                nc.drawColor(
                    android.graphics.Color.argb(
                        (tintAlpha.coerceIn(0f, 1f) * 255f).toInt(),
                        android.graphics.Color.red(t),
                        android.graphics.Color.green(t),
                        android.graphics.Color.blue(t)
                    )
                )
            }
            // 3) 玻璃边缘镜面描边
            val sw = 1.6f * density
            val rim = Paint(Paint.ANTI_ALIAS_FLAG)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = sw
            rim.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(0xFFFFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x33FFFFFF, 0xCCFFFFFF.toInt()),
                floatArrayOf(0f, 0.3f, 0.62f, 1f), Shader.TileMode.CLAMP
            )
            val radiusPx = cornerRadius.toPx()
            nc.drawRoundRect(sw / 2f, sw / 2f, w - sw / 2f, h - sw / 2f, radiusPx, radiusPx, rim)
            // 4) 顶部斜向反光
            val shine = Paint(Paint.ANTI_ALIAS_FLAG)
            shine.shader = LinearGradient(
                0f, 0f, w * 0.65f, h * 0.6f,
                0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP
            )
            nc.drawRoundRect(0f, 0f, w, h, radiusPx, radiusPx, shine)
            nc.restoreToCount(saved)
            drawContent()
        }

    val withClick = if (onClick != null) {
        base
            .then(Modifier.pressScale(interaction))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
    } else base

    Box(modifier = withClick, contentAlignment = Alignment.TopStart, content = content)
}

/** 苹果风科目卡：青音 GlassButton 做底板，按压时镜片真实折射壁纸并拉伸内容 */
@Composable
fun AppleGlassSubjectCard(
    tag: String,
    count: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val style = rememberAppleGlassStyle(crystal = true)
    val pos = remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberAppleWallpaperBackdrop(pos)
    Box(modifier = modifier.height(150.dp).onGloballyPositioned { pos.value = it.positionInRoot() }) {
        GlassButton(
            onClick = onClick,
            style = style,
            backdrop = backdrop,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().padding(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.88f),
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$count",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                            color = cs.onSurface
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "单元",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        "进入学习 →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

/** 苹果风主按钮：青音 GlassButton（按压镜片真实折射壁纸 + 高光扫过 + 松手回弹） */
@Composable
fun AppleGlassPrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val style = rememberAppleGlassStyle(crystal = true)
    val ink = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.45f)
    val pos = remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberAppleWallpaperBackdrop(pos)
    Box(
        modifier = modifier
            .height(64.dp)
            .onGloballyPositioned { pos.value = it.positionInRoot() }
    ) {
        GlassButton(
            onClick = onClick,
            enabled = enabled,
            style = style,
            backdrop = backdrop,
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = ink
                )
            }
        }
    }
}

/** 苹果风下的通用 SquishButton 形态：GlassButton + 居中的 Row 内容，同样传入壁纸折射背景 */
@Composable
fun AppleGlassSquishButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: androidx.compose.ui.unit.Dp? = null,
    fillWidth: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val style = rememberAppleGlassStyle()
    val pos = remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberAppleWallpaperBackdrop(pos)
    Box(
        modifier = Modifier
            .onGloballyPositioned { pos.value = it.positionInRoot() }
            .then(
                if (height != null) Modifier
                    .then(modifier)
                    .height(height)
                else Modifier.then(modifier)
            )
    ) {
        GlassButton(
            onClick = onClick,
            enabled = enabled,
            style = style,
            backdrop = backdrop,
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(height ?: 52.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides cs.onSurface) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (fillWidth) 4.dp else 8.dp),
                    modifier = Modifier.padding(
                        horizontal = if (fillWidth) 8.dp else 24.dp,
                        vertical = if (fillWidth) 10.dp else 12.dp
                    ),
                    content = content
                )
            }
        }
    }
}

/**
 * 全 App 统一开关：苹果风下自动使用青音 GlassSwitch（液态玻璃滑轨），
 * 谷歌风下使用原生 Material 3 Switch。设置页所有开关键都走这里。
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    if (LocalAppleStyle.current) {
        AppleGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    } else {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled
        )
    }
}

/**
 * 苹果风开关：直接使用青音 Liquid Glass 源码里的 GlassSwitch（GlassTrack.kt），
 * 玻璃滑轨 + 滑块按压/拖动时真实折射背后壁纸、松手按弹簧回弹，并传入壁纸 backdrop。
 */
@Composable
fun AppleGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val style = rememberAppleGlassStyle(crystal = true)
    val pos = remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberAppleWallpaperBackdrop(pos)
    Box(modifier = modifier.onGloballyPositioned { pos.value = it.positionInRoot() }) {
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            style = style,
            backdrop = backdrop
        )
    }
}
