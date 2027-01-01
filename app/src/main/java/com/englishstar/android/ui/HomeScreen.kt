package com.englishstar.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.graphics.shapes.RoundedPolygon
import com.englishstar.android.NotificationHelper
import com.englishstar.android.m3e.MorphPressButton
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(state: AppState, onGoTab: (Int) -> Unit) {
    val context = LocalContext.current
    val hour = remember { LocalTime.now().hour }
    val greet = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..17 -> "下午好"
        else -> "晚上好"
    }
    val dateText = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA))
    }
    val cs = MaterialTheme.colorScheme
    val totalTasks = DAILY_TASKS.size
    val progress = state.doneTasks.toFloat() / totalTasks
    val learned = state.totalLearned()
    val gradeData = state.currentGrade()
    val subjects = listOf(gradeData.chinese, gradeData.subject(1, state.mathEdition), gradeData.english)
    var showTasks by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            ExpressiveHeader(
                kicker = "星芽学堂 · $dateText",
                title = "$greet，同学",
                subtitle = "现在学的是 ${gradeData.name} 课本",
                modifier = Modifier.weight(1f)
            )
            GradePill(state, modifier = Modifier.padding(top = 4.dp))
        }

        // Hero 卡片：谷歌风 = M3E 主色→第三色渐变大色块；苹果风 = 液态玻璃大镜片（背后壁纸被放大 1.12 倍折射）
        val apple = state.appleStyle
        val heroInk = if (apple) cs.onSurface else cs.onPrimary
        val heroBody: @Composable BoxScope.() -> Unit = {
            ShapeBlob(
                polygon = MaterialShapes.Cookie9Sided,
                color = SunnyYellow,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 30.dp, y = (-34).dp)
                    .size(128.dp),
                rotation = 16f,
                alpha = if (apple) 0.72f else 0.95f
            )
            ShapeBlob(
                polygon = MaterialShapes.Clover4Leaf,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-28).dp, y = 42.dp)
                    .size(108.dp),
                rotation = -18f,
                alpha = if (apple) 0.22f else 0.16f
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "连续打卡",
                        style = MaterialTheme.typography.labelLarge,
                        color = heroInk.copy(alpha = 0.86f)
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${state.streak}",
                            style = MaterialTheme.typography.displayLarge.copy(letterSpacing = (-2).sp),
                            fontWeight = FontWeight.Black,
                            color = heroInk
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "天",
                            style = MaterialTheme.typography.titleMedium,
                            color = heroInk,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                    }
                    Text(
                        if (state.checkedToday) "今天已打卡，明天继续" else "今天还没有打卡哦",
                        style = MaterialTheme.typography.bodyMedium,
                        color = heroInk.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        onClick = { showTasks = true },
                        shape = CircleShape,
                        color = if (apple) cs.surface.copy(alpha = 0.55f) else cs.onPrimary.copy(alpha = 0.20f),
                        contentColor = heroInk
                    ) {
                        Text(
                            "今日任务 ${state.doneTasks}/$totalTasks  ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
                    CircularWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(88.dp),
                        color = if (apple) cs.primary else heroInk,
                        trackColor = heroInk.copy(alpha = 0.22f)
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = heroInk
                    )
                }
            }
        }
        if (apple) {
            AppleGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 36.dp,
                tintColor = cs.primary,
                tintAlpha = 0.10f,
                content = heroBody
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(36.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(cs.primary, cs.tertiary),
                            start = Offset(0f, 0f),
                            end = Offset(1080f, 820f)
                        )
                    ),
                content = heroBody
            )
        }

        // Bento 两块彩色统计卡（今日任务可点开勾选清单）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TonalStatCard(
                container = if (apple) Color.Transparent else cs.secondaryContainer,
                content = if (apple) cs.onSurface else cs.onSecondaryContainer,
                label = "今日任务",
                value = "${state.doneTasks}/${totalTasks}",
                modifier = Modifier.weight(1f),
                onClick = { showTasks = true }
            ) {
                LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    color = if (apple) cs.primary else cs.secondary,
                    trackColor = cs.surface.copy(alpha = 0.55f)
                )
                Text(
                    "点这里勾选任务 ›",
                    style = MaterialTheme.typography.labelSmall,
                    color = (if (apple) cs.onSurface else cs.onSecondaryContainer).copy(alpha = 0.8f)
                )
            }
            TonalStatCard(
                container = if (apple) Color.Transparent else cs.tertiaryContainer,
                content = if (apple) cs.onSurface else cs.onTertiaryContainer,
                label = "已学单元",
                value = "$learned",
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "错题 ${state.wrongCount} 道",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = (if (apple) cs.onSurface else cs.onTertiaryContainer).copy(alpha = 0.85f)
                )
            }
        }

        // 打卡大按钮：m3e.MorphPressButton —— MaterialShapes 路径级形变 + 官方 spatial 弹簧
        // + 原生 Ripple（颜色由主题的 RippleConfiguration 统一）+ 独立焦点环 + 平台触感
        val checkInAction = {
            state.checkIn()
            NotificationHelper.postStudyUpdate(context, state.streak, state.doneTasks, totalTasks)
        }
        if (state.appleStyle) {
            // 苹果风：青音液态玻璃按钮（按压镜片折射 + 高光扫过 + 松手回弹）
            AppleGlassPrimaryButton(
                text = if (state.checkedToday) "今天已打卡" else "立即打卡",
                icon = if (state.checkedToday) Icons.Default.CheckCircle else Icons.Default.Edit,
                onClick = checkInAction,
                enabled = !state.checkedToday,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            MorphPressButton(
                text = if (state.checkedToday) "今天已打卡" else "立即打卡",
                icon = if (state.checkedToday) Icons.Default.CheckCircle else Icons.Default.Edit,
                onClick = checkInAction,
                enabled = !state.checkedToday,
                height = 64.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SectionTitle("${gradeData.name}教材")

        // 三张 M3E 大色块科目卡：语文=第三色（暖粉橙）/ 数学=主色（靛蓝）/ 英语=辅色（薄荷）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            subjects.forEachIndexed { idx, s ->
                if (apple) {
                    val accent = when (idx) {
                        0 -> cs.tertiary
                        1 -> cs.primary
                        else -> cs.secondary
                    }
                    AppleGlassSubjectCard(
                        tag = AppData.SUBJECT_NAMES[idx],
                        count = s.units.size,
                        accent = accent,
                        onClick = {
                            state.pendingSubject = idx
                            onGoTab(1)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    return@forEachIndexed
                }
                val container: Color
                val content: Color
                val accent: Color
                val onAccent: Color
                when (idx) {
                    0 -> {
                        container = cs.tertiaryContainer; content = cs.onTertiaryContainer
                        accent = cs.tertiary; onAccent = cs.onTertiary
                    }
                    1 -> {
                        container = cs.primaryContainer; content = cs.onPrimaryContainer
                        accent = cs.primary; onAccent = cs.onPrimary
                    }
                    else -> {
                        container = cs.secondaryContainer; content = cs.onSecondaryContainer
                        accent = cs.secondary; onAccent = cs.onSecondary
                    }
                }
                val interaction = remember(idx) { MutableInteractionSource() }
                val blob: RoundedPolygon = when (idx) {
                    0 -> MaterialShapes.Cookie9Sided
                    1 -> MaterialShapes.Clover4Leaf
                    else -> MaterialShapes.SoftBurst
                }
                Card(
                    onClick = {
                        state.pendingSubject = idx
                        onGoTab(1)
                    },
                    interactionSource = interaction,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = container),
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(interaction)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        ShapeBlob(
                            polygon = blob,
                            color = accent,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 26.dp, y = (-22).dp)
                                .size(88.dp),
                            rotation = if (idx == 1) 20f else 10f,
                            alpha = 0.38f
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ExpressiveTag(
                                text = AppData.SUBJECT_NAMES[idx],
                                container = accent,
                                content = onAccent
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${s.units.size}",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Black,
                                    color = content
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "单元",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = content.copy(alpha = 0.82f),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "进入学习",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = content.copy(alpha = 0.85f)
                                )
                                Icon(
                                    Icons.Default.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = content.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            "数学版本：" + (if (state.mathEdition == 1) "人教版" else "冀教版") + " · 点右上角年级可切换 1–6 年级",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )

        SectionTitle("快捷开始")

        // M3E 连接按钮组：三枚 Tonal 按钮连成一体，外侧大圆角、内侧小圆角，按压有挤压回弹
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val connectedShapes = listOf(
                RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 24.dp),
                RoundedCornerShape(8.dp),
                RoundedCornerShape(topStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 8.dp)
            )
            val labels = listOf("继续学习", "问小豆", "小测")
            val icons = listOf(Icons.Default.PlayArrow, Icons.Default.Face, Icons.Default.Star)
            val tabs = listOf(1, 3, 2)
            for (i in 0..2) {
                if (apple) {
                    // 苹果风：三枚独立液态玻璃胶囊按钮（青音 GlassButton 物理折射）
                    SquishButton(
                        onClick = { onGoTab(tabs[i]) },
                        modifier = Modifier.weight(1f),
                        fillWidth = true
                    ) {
                        Icon(icons[i], contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            labels[i],
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    continue
                }
                val interaction = remember(i) { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = { onGoTab(tabs[i]) },
                    shape = connectedShapes[i],
                    interactionSource = interaction,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 15.dp),
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(interaction)
                ) {
                    Icon(icons[i], contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(labels[i], fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        }

        // 复习小测卡：苹果风=液态玻璃大镜片，谷歌风=M3 表面卡片
        val reviewBody: @Composable () -> Unit = {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ShapeBlob(
                        polygon = MaterialShapes.Gem,
                        color = if (apple) cs.primary.copy(alpha = 0.22f) else cs.primaryContainer,
                        modifier = Modifier.matchParentSize()
                    )
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("复习小测", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${gradeData.name}三科随堂小测，答错自动记入错题本",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                SquishButton(onClick = { onGoTab(2) }) {
                    Text("去复习", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (apple) {
            AppleGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 32.dp,
                tintColor = cs.primary,
                tintAlpha = 0.06f,
                content = { reviewBody() }
            )
        } else {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth(),
                content = { reviewBody() }
            )
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showTasks) {
        DailyTasksDialog(state) { showTasks = false }
    }
}

/** 今日任务勾选弹窗：从 Hero 胶囊 / 「今日任务」统计卡进入 */
@Composable
private fun DailyTasksDialog(state: AppState, onDismiss: () -> Unit) {
    val totalTasks = DAILY_TASKS.size
    val progress = state.doneTasks.toFloat() / totalTasks
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "今日任务（${state.doneTasks}/$totalTasks）",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                DAILY_TASKS.forEach { task ->
                    val checked = when (task.key) {
                        "checkin" -> state.checkedToday
                        else -> task.key in state.todayTasks
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = task.key != "checkin",
                            onCheckedChange = { state.toggleTask(task.key) }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                task.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                SquishButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("关闭", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TonalStatCard(
    container: Color,
    content: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    footer: @Composable () -> Unit
) {
    val apple = LocalAppleStyle.current
    if (apple) {
        AppleGlassPanel(
            modifier = modifier,
            cornerRadius = 28.dp,
            tintColor = MaterialTheme.colorScheme.primary,
            tintAlpha = if (onClick != null) 0.08f else 0.04f,
            onClick = onClick
        ) {
            StatCardBody(label, value, MaterialTheme.colorScheme.onSurface, footer)
        }
        return
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = container),
            modifier = modifier
        ) {
            StatCardBody(label, value, content, footer)
        }
    } else {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = container),
            modifier = modifier
        ) {
            StatCardBody(label, value, content, footer)
        }
    }
}

@Composable
private fun StatCardBody(
    label: String,
    value: String,
    content: Color,
    footer: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = content, fontWeight = FontWeight.Bold)
        Text(
            value,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            color = content
        )
        footer()
    }
}
