package com.englishstar.android.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LearnScreen(state: AppState) {
    var subjectIdx by rememberSaveable { mutableIntStateOf(0) }
    var openUnit by rememberSaveable { mutableIntStateOf(-1) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var previewWord by remember { mutableStateOf<WordItem?>(null) }
    val tts = rememberTtsController()

    // 首页点了某科教材卡片 → 预选对应科目
    LaunchedEffect(state.pendingSubject) {
        if (state.pendingSubject >= 0) {
            subjectIdx = state.pendingSubject
            openUnit = -1
            state.pendingSubject = -1
        }
    }
    // 换年级或换教材版本后返回列表
    LaunchedEffect(state.grade, state.mathEdition) { openUnit = -1 }

    // Android 16 预测性返回：侧滑返回时详情页跟随手势缩放淡出
    PredictiveBackHandler(enabled = openUnit >= 0) { progress ->
        try {
            progress.collect { event -> backProgress = event.progress }
            backProgress = 0f
            openUnit = -1
        } catch (e: CancellationException) {
            backProgress = 0f
            throw e
        }
    }

    val gradeData = state.currentGrade()
    val subject = state.subject(subjectIdx)
    val units = subject.units
    val learnedCount = units.indices.count { state.isLearned(subjectIdx, it) }
    // 用具体单元下标（-1 表示列表）作为 AnimatedContent 的 targetState：
    // 退出详情时旧内容仍会在淡出动画期间重组，若直接读 openUnit 会变成 -1 并越界崩溃。
    val detailIndex = if (openUnit in units.indices) openUnit else -1

    AnimatedContent(
        targetState = detailIndex,
        transitionSpec = {
            (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(220)))
                .togetherWith(slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(180)))
        },
        label = "learnDetail"
    ) { idx ->
        val unit = units.getOrNull(idx)
        if (idx < 0 || unit == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        ExpressiveHeader(
                            kicker = "语 · 数 · 英 全年级课内同步",
                            title = "学习",
                            subtitle = "选一科，再点开单元看要点、字词和课文",
                            modifier = Modifier.weight(1f)
                        )
                        GradePill(state, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        AppData.SUBJECT_NAMES.forEachIndexed { i, name ->
                            SegmentedButton(
                                selected = subjectIdx == i,
                                onClick = { subjectIdx = i },
                                shape = SegmentedButtonDefaults.itemShape(i, AppData.SUBJECT_NAMES.size),
                                label = { Text(name) }
                            )
                        }
                    }
                }
                if (subjectIdx == 1) {
                    item {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            val eds = listOf("冀教版数学", "人教版数学")
                            eds.forEachIndexed { i, label ->
                                SegmentedButton(
                                    selected = state.mathEdition == i,
                                    onClick = { state.updateMathEdition(i) },
                                    shape = SegmentedButtonDefaults.itemShape(i, eds.size),
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${gradeData.name} · ${subject.name} · 学习进度",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "$learnedCount / ${units.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            LinearWavyProgressIndicator(
                                progress = { if (units.isEmpty()) 0f else learnedCount.toFloat() / units.size },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
                if (units.isEmpty()) {
                    item { Text("这一科暂无单元数据", modifier = Modifier.padding(16.dp)) }
                }
                itemsIndexed(units) { idx, unit ->
                    val learned = state.isLearned(subjectIdx, idx)
                    val container = when (idx % 3) {
                        0 -> MaterialTheme.colorScheme.primaryContainer
                        1 -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val contentColor = when (idx % 3) {
                        0 -> MaterialTheme.colorScheme.onPrimaryContainer
                        1 -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val badge = when (idx % 3) {
                        0 -> MaterialTheme.colorScheme.primary
                        1 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val badgeText = when (idx % 3) {
                        0 -> MaterialTheme.colorScheme.onPrimary
                        1 -> MaterialTheme.colorScheme.onTertiary
                        else -> MaterialTheme.colorScheme.onPrimary
                    }
                    val interaction = remember(idx, subjectIdx, state.grade, state.mathEdition) { MutableInteractionSource() }
                    ElevatedCard(
                        onClick = {
                            backProgress = 0f
                            openUnit = idx
                        },
                        interactionSource = interaction,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(containerColor = container),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interaction)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = badge, modifier = Modifier.size(48.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (idx + 1 < 10) "0${idx + 1}" else "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    unit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor
                                )
                                val sub = unit.sums.firstOrNull() ?: ""
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.78f),
                                        maxLines = 2
                                    )
                                }
                                val meta = buildList {
                                    if (unit.words.isNotEmpty()) add(if (subjectIdx == 2) "单词 ${unit.words.size}" else "生字词 ${unit.words.size}")
                                    if (unit.parts.isNotEmpty()) add("课文 ${unit.parts.size} 板块")
                                    if (unit.quizzes.isNotEmpty()) add("小测 ${unit.quizzes.size} 题")
                                }.joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = contentColor.copy(alpha = 0.65f)
                                    )
                                }
                                if (learned) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = badge,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "已学",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = badge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Icon(
                                Icons.Default.KeyboardArrowRight,
                                contentDescription = "进入单元",
                                tint = contentColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        } else {
            val learned = state.isLearned(subjectIdx, idx)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress.coerceIn(0f, 1f)
                        scaleX = 1f - 0.06f * p
                        scaleY = 1f - 0.06f * p
                        alpha = 1f - 0.45f * p
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { openUnit = -1 }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回学习列表")
                    }
                    Text(
                        "返回学习列表",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 单元主视觉块（M3E：大圆角 + 主色容器 + 超大序号）
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                "${gradeData.name} · ${subject.name}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            unit.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "第 ${idx + 1} 单元 / 共 ${units.size} 单元",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }

                // 单元要点
                if (unit.sums.isNotEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("单元要点", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            unit.sums.forEachIndexed { i, p ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "${i + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(p, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }

                // 数学：从要点文字里提取算式，给出竖式计算演示
                if (subjectIdx == 1) {
                    val exprs = remember(unit) { unit.sums.flatMap { extractMathExprs(it) } }
                    if (exprs.isNotEmpty()) {
                        SectionTitle("竖式计算演示")
                        exprs.forEach { expr -> VerticalCalcCard(expr) }
                    }
                }

                // 学法 / 复习方法
                if (unit.hows.isNotEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                if (subjectIdx == 2) "这样学单词和课文" else "学法指导",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            unit.hows.forEachIndexed { i, p ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.padding(top = 1.dp).size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "${i + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        p,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // 字词卡 / 单词卡
                if (unit.words.isNotEmpty()) {
                    SectionTitle(if (subjectIdx == 2) "单词卡（${unit.words.size}）" else "字词卡（${unit.words.size}）")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        unit.words.forEachIndexed { i, w ->
                            val bg = when (i % 3) {
                                0 -> MaterialTheme.colorScheme.secondaryContainer
                                1 -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                            val fg = when (i % 3) {
                                0 -> MaterialTheme.colorScheme.onSecondaryContainer
                                1 -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            if (subjectIdx != 2) {
                                Card(
                                    onClick = { previewWord = w },
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = bg),
                                    modifier = Modifier.width(108.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            w.word,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            maxLines = 1
                                        )
                                        Text(
                                            w.pinyin,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = fg.copy(alpha = 0.8f),
                                            maxLines = 1
                                        )
                                        Text(
                                            w.tip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg.copy(alpha = 0.72f),
                                            maxLines = 2,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Text(
                                            "田字格 ›",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            } else {
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = bg),
                                    modifier = Modifier.width(108.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            w.word,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            maxLines = 1
                                        )
                                        Text(
                                            w.pinyin,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = fg.copy(alpha = 0.8f),
                                            maxLines = 1
                                        )
                                        Text(
                                            w.tip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg.copy(alpha = 0.72f),
                                            maxLines = 2,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        SpeakButton(
                                            tts = tts,
                                            text = w.word,
                                            english = true,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 课文板块（英语）
                if (unit.parts.isNotEmpty()) {
                    SectionTitle("课文与对话")
                    unit.parts.forEachIndexed { pi, part ->
                        val container = if (pi % 2 == 0) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.surfaceContainerLow
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = container),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.Start)
                                ) {
                                    Text(
                                        part.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                part.lines.forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                line.en,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (line.zh.isNotBlank()) {
                                                Text(
                                                    line.zh,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        SpeakButton(tts = tts, text = line.en, english = true)
                                    }
                                }
                            }
                        }
                    }
                }

                // 语文：想一想 / 说一说（开放题）
                if (unit.open.isNotEmpty()) {
                    SectionTitle("想一想 · 说一说")
                    unit.open.forEach { (q, a) ->
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    q,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                if (a.isNotBlank()) {
                                    Text(
                                        "参考答案：$a",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                SquishButton(
                    onClick = { state.toggleLearned(subjectIdx, idx) },
                    height = 56.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (learned) "已学 ✓（点击取消）" else "标记为已学",
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.padding(bottom = 16.dp))
            }
        }
    }

    val pw = previewWord
    if (pw != null) {
        TianZiGeDialog(word = pw) { previewWord = null }
    }
}
