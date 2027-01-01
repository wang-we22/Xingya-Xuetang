package com.englishstar.android.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.englishstar.android.m3e.M3ETheme
import com.englishstar.android.m3e.MotionStyle

/** M3 Expressive 形状刻度：比标准 M3 更圆、更饱满，大色块卡片用 extraLarge */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveTypography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.6).sp),
        displayMedium = displayMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.0).sp),
        displaySmall = displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.Bold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontWeight = FontWeight.SemiBold)
    )
}

data class SeedOption(val name: String, val color: Color)

val SEEDS = listOf(
    SeedOption("星靛", Color(0xFF4B3BF0)),
    SeedOption("薄荷", Color(0xFF10A67C)),
    SeedOption("珊瑚", Color(0xFFE8503A)),
    SeedOption("琥珀", Color(0xFFDD8600)),
    SeedOption("紫藤", Color(0xFF7A52F5)),
    SeedOption("青瓷", Color(0xFF0E8F84))
)

val SunnyYellow = Color(0xFFFFD34D)
val MintFresh = Color(0xFF7FF2C8)

private data class Hsl(val h: Float, val s: Float, val l: Float)

private fun Color.toHslLocal(): Hsl {
    val r = red
    val g = green
    val b = blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    val d = max - min
    val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }
    return Hsl((h + 360f) % 360f, s.coerceIn(0f, 1f), l)
}

private fun Color.shiftHue(deg: Float): Color {
    val hsl = toHslLocal()
    return Color.hsl((hsl.h + deg + 360f) % 360f, hsl.s, hsl.l)
}

private fun tone(seed: Color, lightness: Float, satScale: Float = 1f): Color {
    val hsl = seed.toHslLocal()
    return Color.hsl(hsl.h, (hsl.s * satScale).coerceIn(0f, 1f), lightness.coerceIn(0f, 1f))
}

private fun seedLight(seed: Color): ColorScheme {
    val tert = seed.shiftHue(78f)
    val sec = seed.shiftHue(-70f)
    val neutral = seed.shiftHue(12f)
    return lightColorScheme(
        primary = tone(seed, 0.46f, 1.18f),
        onPrimary = Color.White,
        primaryContainer = tone(seed, 0.85f, 1.30f),
        onPrimaryContainer = tone(seed, 0.17f, 1.25f),
        secondary = tone(sec, 0.42f, 0.95f),
        onSecondary = Color.White,
        secondaryContainer = tone(sec, 0.85f, 1.18f),
        onSecondaryContainer = tone(sec, 0.16f, 1.1f),
        tertiary = tone(tert, 0.50f, 1.08f),
        onTertiary = Color.White,
        tertiaryContainer = tone(tert, 0.85f, 1.10f),
        onTertiaryContainer = tone(tert, 0.17f, 1.15f),
        background = tone(neutral, 0.975f, 0.55f),
        onBackground = tone(neutral, 0.12f, 0.75f),
        surface = tone(neutral, 0.975f, 0.55f),
        onSurface = tone(neutral, 0.12f, 0.75f),
        surfaceVariant = tone(neutral, 0.92f, 0.5f),
        onSurfaceVariant = tone(neutral, 0.36f, 0.55f),
        outline = tone(neutral, 0.56f, 0.35f),
        outlineVariant = tone(neutral, 0.82f, 0.38f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = tone(neutral, 0.955f, 0.55f),
        surfaceContainer = tone(neutral, 0.935f, 0.55f),
        surfaceContainerHigh = tone(neutral, 0.915f, 0.55f),
        surfaceContainerHighest = tone(neutral, 0.89f, 0.55f)
    )
}

private fun seedDark(seed: Color): ColorScheme {
    val tert = seed.shiftHue(78f)
    val sec = seed.shiftHue(-70f)
    val neutral = seed.shiftHue(12f)
    return darkColorScheme(
        primary = tone(seed, 0.80f, 1.0f),
        onPrimary = tone(seed, 0.20f, 1.25f),
        primaryContainer = tone(seed, 0.32f, 1.15f),
        onPrimaryContainer = tone(seed, 0.93f, 0.95f),
        secondary = tone(sec, 0.82f, 0.95f),
        onSecondary = tone(sec, 0.20f, 0.95f),
        secondaryContainer = tone(sec, 0.30f, 0.98f),
        onSecondaryContainer = tone(sec, 0.93f, 0.85f),
        tertiary = tone(tert, 0.82f, 0.98f),
        onTertiary = tone(tert, 0.20f, 1.15f),
        tertiaryContainer = tone(tert, 0.32f, 1.05f),
        onTertiaryContainer = tone(tert, 0.93f, 0.92f),
        background = tone(neutral, 0.065f, 0.42f),
        onBackground = tone(neutral, 0.93f, 0.4f),
        surface = tone(neutral, 0.065f, 0.42f),
        onSurface = tone(neutral, 0.93f, 0.4f),
        surfaceVariant = tone(neutral, 0.18f, 0.42f),
        onSurfaceVariant = tone(neutral, 0.80f, 0.4f),
        outline = tone(neutral, 0.60f, 0.3f),
        outlineVariant = tone(neutral, 0.30f, 0.3f),
        surfaceContainerLowest = tone(neutral, 0.04f, 0.35f),
        surfaceContainerLow = tone(neutral, 0.09f, 0.4f),
        surfaceContainer = tone(neutral, 0.12f, 0.4f),
        surfaceContainerHigh = tone(neutral, 0.16f, 0.4f),
        surfaceContainerHighest = tone(neutral, 0.21f, 0.4f)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EnglishStarTheme(state: AppState, content: @Composable () -> Unit) {
    val dark = when (state.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val canDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme: ColorScheme = if (state.appleStyle) {
        if (dark) appleDarkScheme() else appleLightScheme()
    } else if (state.dynamicColor && canDynamic) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val seed = SEEDS[state.seedIndex.coerceIn(0, SEEDS.size - 1)].color
        if (dark) seedDark(seed) else seedLight(seed)
    }

    M3ETheme(
        colorScheme = scheme,
        motionStyle = if (state.expressive) MotionStyle.Expressive else MotionStyle.Standard,
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalAppleDark provides dark,
            content = content
        )
    }
}
