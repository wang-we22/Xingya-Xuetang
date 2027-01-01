package com.englishstar.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class TabItem(val label: String, val icon: ImageVector)

val TABS = listOf(
    TabItem("首页", Icons.Default.Home),
    TabItem("学习", Icons.Default.List),
    TabItem("复习", Icons.Default.Star),
    TabItem("小豆", Icons.Default.Face),
    TabItem("设置", Icons.Default.Settings)
)

/**
 * 悬浮胶囊底栏（Material You 风格）：
 * - 外层是 surfaceContainer 色调底 + 大胶囊投影，不贴屏幕底边；
 * - 每个选项内部是 M3 NavigationBar 同款「小长方形」选中指示器（圆角 16dp、宽 56dp 高 32dp、secondaryContainer 填色），
 *   选中时指示器从窄变宽、图标与文字颜色柔和过渡，并叠加挤压弹性按压反馈。
 */
@Composable
private fun FloatingPillNavBar(selected: Int, onSelect: (Int) -> Unit) {
    Surface(
        shape = RoundedCornerShape(38.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TABS.forEachIndexed { i, item ->
                val isSelected = selected == i
                val indicatorColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    label = "navIndicatorBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "navIconTint"
                )
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 60.dp else 42.dp,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
                    label = "navIndicatorWidth"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.1f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
                    label = "navIconScale"
                )
                val interaction = remember(i) { MutableInteractionSource() }
                Surface(
                    onClick = { onSelect(i) },
                    interactionSource = interaction,
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    contentColor = iconTint,
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(interaction)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(indicatorColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = iconTint,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppRoot(state: AppState, onRequestPip: () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalHapticsEnabled provides state.hapticsEnabled,
        LocalAppleStyle provides state.appleStyle
    ) {
        AppRootContent(state, onRequestPip)
    }
}

@Composable
private fun AppRootContent(state: AppState, onRequestPip: () -> Unit) {
    EnglishStarTheme(state) {
        // 系统返回键：在非首页 Tab 先回到首页，只有首页再按返回才退出应用
        // （学习页单元详情里的返回由 LearnScreen 自己的 PredictiveBackHandler 处理，优先级更高）
        BackHandler(enabled = state.tab != 0) { state.tab = 0 }
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        val bg = MaterialTheme.colorScheme.surface
        val page: @Composable () -> Unit = {
            AnimatedContent(
                targetState = state.tab,
                transitionSpec = {
                    (
                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                            scaleIn(
                                initialScale = 0.92f,
                                animationSpec = spring(
                                    dampingRatio = 0.62f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        ).togetherWith(fadeOut() + scaleOut(targetScale = 0.97f))
                },
                label = "tabs"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(state) { state.tab = it }
                    1 -> LearnScreen(state)
                    2 -> ReviewScreen(state)
                    3 -> PetScreen(state, onRequestPip)
                    else -> SettingsScreen(state, onRequestPip)
                }
            }
        }

        // 整页底层：谷歌风 = M3 Expressive 大色块漂浮背景；苹果风 = 冷白玻璃壁纸 + 光斑
        Box(Modifier.fillMaxSize().background(if (state.appleStyle) Color.Transparent else bg)) {
            if (state.appleStyle) {
                AppleLiquidBackdrop(Modifier.fillMaxSize())
            } else {
                ExpressiveBackdrop(Modifier.fillMaxSize())
            }
            if (wide) {
                // 大屏 / 平板：遵循 Android 16 自适应的导航栏规范，改用侧边导航栏
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                        TABS.forEachIndexed { i, item ->
                            NavigationRailItem(
                                selected = state.tab == i,
                                onClick = { state.tab = i },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                    Box(Modifier.weight(1f)) { page() }
                }
            } else {
                // 手机：悬浮大胶囊底栏，每个页面都带底栏
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    bottomBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                        ) {
                            if (state.appleStyle) {
                                AppleGlassNavBar(selected = state.tab, onSelect = { state.tab = it })
                            } else {
                                FloatingPillNavBar(selected = state.tab, onSelect = { state.tab = it })
                            }
                        }
                    }
                ) { inner ->
                    Box(Modifier.fillMaxSize().padding(inner)) { page() }
                }
            }
        }
    }
}
