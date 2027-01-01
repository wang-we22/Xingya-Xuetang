package com.englishstar.android.m3e

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** 主题动效风格：Expressive 带弹跳回弹，Standard 更克制。 */
enum class MotionStyle { Expressive, Standard }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3ETheme(
    colorScheme: ColorScheme? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    motionStyle: MotionStyle = MotionStyle.Expressive,
    shapes: Shapes = Shapes(),
    typography: Typography = Typography(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme: ColorScheme = colorScheme ?: remember(darkTheme, dynamicColor) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            darkTheme -> StaticDarkColors
            else -> StaticLightColors
        }
    }
    val motionScheme: MotionScheme = remember(motionStyle) {
        when (motionStyle) {
            MotionStyle.Expressive -> MotionScheme.expressive()
            MotionStyle.Standard -> MotionScheme.standard()
        }
    }
    val rippleConfiguration = remember(scheme.primary) {
        RippleConfiguration(color = scheme.primary)
    }

    CompositionLocalProvider(LocalRippleConfiguration provides rippleConfiguration) {
        MaterialTheme(
            colorScheme = scheme,
            motionScheme = motionScheme,
            shapes = shapes,
            typography = typography,
            content = content
        )
    }
}

private val StaticLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF4B3BF0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3DFFF),
    onPrimaryContainer = Color(0xFF11006A),
    secondary = Color(0xFF0F8F73),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB8F5E2),
    onSecondaryContainer = Color(0xFF002118),
    tertiary = Color(0xFFB83A2A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD3),
    onTertiaryContainer = Color(0xFF3F0300)
)

private val StaticDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFC3BFFF),
    onPrimary = Color(0xFF1E0F92),
    primaryContainer = Color(0xFF3626CE),
    onPrimaryContainer = Color(0xFFE3DFFF),
    secondary = Color(0xFF8ADBC4),
    onSecondary = Color(0xFF00382B),
    secondaryContainer = Color(0xFF005141),
    onSecondaryContainer = Color(0xFFB8F5E2),
    tertiary = Color(0xFFFFB4A6),
    onTertiary = Color(0xFF690900),
    tertiaryContainer = Color(0xFF8F2112),
    onTertiaryContainer = Color(0xFFFFDAD3)
)
