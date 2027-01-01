package com.englishstar.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 复习题：带上科目名，供「全科」混合复习时显示科目标签、记错题时写入正确科目 */
private data class ReviewQuestion(val subject: String, val item: QuizItem)

private const val SUBJECT_MIXED = 3
private const val REVIEW_QUIZ_GOAL = 3
private const val REVIEW_REDO_GOAL = 1

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReviewScreen(state: AppState) {
    // 复习页只保留任务、AI 分析、错题本；随堂小测单独成一页（点「随堂小测」入口进入）
    var wrongFilter by rememberSaveable { mutableIntStateOf(0) }
    var redoTarget by remember { mutableStateOf<WrongItem?>(null) }
    var showQuiz by rememberSaveable { mutableStateOf(false) }
    var quizSubject by rememberSaveable { mutableIntStateOf(0) }

    val cs = MaterialTheme.colorScheme
    val gradeData = state.currentGrade()
    // 小豆 AI 复习分析：每次状态变化（答题、错题、打卡、学单元）都会自动重新计算
    val advice = ReviewAdvisor.analyze(state)
    var showData by rememberSaveable { mutableStateOf(false) }

    fun applyAction(action: ReviewAction?) {
        when (action) {
            null -> Unit
            ReviewAction.MixedQuiz -> {
                quizSubject = SUBJECT_MIXED
                showQuiz = true
            }
            is ReviewAction.SubjectQuiz -> {
                quizSubject = action.subject
                showQuiz = true
            }
            is ReviewAction.FocusWrongBook -> {
                wrongFilter = action.subject?.let { it + 1 } ?: 0
            }
            is ReviewAction.StudyNextUnit -> {
                state.pendingSubject = action.subject
                state.tab = 1
            }
        }
    }

    if (showQuiz) {
        QuizPage(state = state, initialSubject = quizSubject, onBack = { showQuiz = false })
        return
    }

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
                    kicker = "${gradeData.name} · 语数英复习",
                    title = "复习",
                    subtitle = "小豆 AI 先分析下一步该复习什么，再练小测和错题",
                    modifier = Modifier.weight(1f)
                )
                GradePill(state, modifier = Modifier.padding(top = 4.dp))
            }
        }

        // 今日复习任务：3 道小测 + 重做对 1 道错题，按天自动统计
        item {
            ReviewTaskCard(state)
        }

        // 小豆 AI 复习分析：用真实学习数据给出下一步，而不是固定复习方法
        item {
            AiAdviceCard(
                advice = advice,
                state = state,
                showData = showData,
                onToggleData = { showData = !showData },
                onAction = ::applyAction
            )
        }


        // 随堂小测独立入口：点进去是专门的小测页（科目/全科切换、换一批题都在那边）
        item {
            Surface(
                onClick = {
                    quizSubject = SUBJECT_MIXED
                    showQuiz = true
                },
                shape = MaterialTheme.shapes.extraLarge,
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ShapeBlob(
                            polygon = MaterialShapes.Gem,
                            color = cs.primaryContainer,
                            modifier = Modifier.matchParentSize()
                        )
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "随堂小测",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "语文 / 数学 / 英语 / 全科 · 单独成页，答错自动收进错题本",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Text(
                        "进入 ›",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                }
            }
        }

        // 错题本：可按科目筛选 + 每道题可直接重做
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(
                    "错题本（${state.wrongCount}）",
                    modifier = Modifier.weight(1f)
                )
                if (state.wrongCount > 0) {
                    Text(
                        "答错的题自动收录",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
        if (state.wrongItems.isNotEmpty()) {
            item {
                val filterLabels = listOf("全部", "语文", "数学", "英语")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterLabels.forEachIndexed { idx, label ->
                        val selected = wrongFilter == idx
                        Surface(
                            onClick = { wrongFilter = idx },
                            shape = CircleShape,
                            color = if (selected) cs.secondaryContainer else cs.surfaceContainerHigh,
                            contentColor = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
        val wrongShown = state.wrongItems.filter { w ->
            when (wrongFilter) {
                1 -> w.subject.contains("语文")
                2 -> w.subject.contains("数学")
                3 -> w.subject.contains("英语")
                else -> true
            }
        }
        if (state.wrongItems.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "错题本还是空的。做错的小测题会自动收进来，复习时在这里重看解析或重做。",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else if (wrongShown.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "这个科目暂时没有错题，换一个筛选看看。",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(wrongShown, key = { it.id }) { w ->
                WrongCard(
                    w = w,
                    onRedo = { redoTarget = w },
                    onRemove = { state.removeWrong(w.id) }
                )
            }
        }
    }

    redoTarget?.let { w ->
        RedoWrongDialog(w, state) { redoTarget = null }
    }
}

/** 随堂小测独立页：返回 + 科目/全科切换 + 换一批题 + 作答解析，答错自动进错题本 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuizPage(state: AppState, initialSubject: Int, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var subjectIdx by rememberSaveable(initialSubject) { mutableIntStateOf(initialSubject) }
    var shuffleKey by rememberSaveable { mutableIntStateOf(0) }
    val cs = MaterialTheme.colorScheme
    val gradeData = state.currentGrade()
    val subjectLabels = listOf("语文", "数学", "英语", "全科")
    val subjectNames = AppData.SUBJECT_NAMES
    val ordered: List<ReviewQuestion> = remember(subjectIdx, state.grade, state.mathEdition, shuffleKey) {
        val pool: List<ReviewQuestion> = when (subjectIdx) {
            0 -> gradeData.subject(0, state.mathEdition).quizzes.map { ReviewQuestion("语文", it) }
            1 -> gradeData.subject(1, state.mathEdition).quizzes.map { ReviewQuestion("数学", it) }
            2 -> gradeData.subject(2, state.mathEdition).quizzes.map { ReviewQuestion("英语", it) }
            else -> subjectNames.flatMapIndexed { i, name ->
                gradeData.subject(i, state.mathEdition).quizzes.map { ReviewQuestion(name, it) }
            }
        }
        pool.shuffled()
    }
    var quizIdx by rememberSaveable(subjectIdx, state.grade, state.mathEdition, shuffleKey) { mutableIntStateOf(0) }
    var chosen by rememberSaveable(subjectIdx, state.grade, state.mathEdition, shuffleKey, quizIdx) { mutableStateOf(-1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface
                ) {
                    Text(
                        "← 返回复习",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "随堂小测",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    Text(
                        "${gradeData.name} · 答错自动收进错题本",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                subjectLabels.forEachIndexed { i, name ->
                    SegmentedButton(
                        selected = subjectIdx == i,
                        onClick = { subjectIdx = i },
                        shape = SegmentedButtonDefaults.itemShape(i, subjectLabels.size),
                        label = { Text(name, maxLines = 1) }
                    )
                }
            }
        }
        if (subjectIdx == 1 || subjectIdx == SUBJECT_MIXED) {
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

        if (ordered.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "这一科暂时没有小测题，先去学习页看看单元要点吧。",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (subjectIdx == 1 && state.mathEdition == 1) {
                            Text(
                                "提示：人教版六年级目前只有单元要点、没有小测题，想做题可以在上面切到「冀教版数学」。",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            val rq = ordered[quizIdx.coerceIn(0, ordered.size - 1)]
            val quiz = rq.item
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(
                        if (subjectIdx == SUBJECT_MIXED) "全科小测" else "随堂小测",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { shuffleKey += 1 },
                        shape = CircleShape,
                        color = cs.surfaceContainerHighest
                    ) {
                        Text(
                            "换一批题 ↻",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            "第 ${quizIdx.coerceIn(0, ordered.size - 1) + 1} / ${ordered.size} 题",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (subjectIdx == SUBJECT_MIXED) {
                            ExpressiveTag(
                                text = rq.subject,
                                container = cs.tertiary,
                                content = cs.onTertiary
                            )
                        }
                        Text(
                            quiz.question,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        quiz.options.forEachIndexed { i, option ->
                            val isAnswer = i == quiz.answer
                            val revealed = chosen >= 0
                            val bg = when {
                                revealed && isAnswer -> cs.primaryContainer
                                revealed && i == chosen -> cs.errorContainer
                                else -> cs.surfaceContainerLowest
                            }
                            val fg = when {
                                revealed && isAnswer -> cs.onPrimaryContainer
                                revealed && i == chosen -> cs.onErrorContainer
                                else -> cs.onSurface
                            }
                            val interaction = remember(subjectIdx, quizIdx, i) { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    if (chosen < 0) {
                                        chosen = i
                                        val correct = i == quiz.answer
                                        state.recordQuiz(correct, ReviewAdvisor.subjectIndexOf(rq.subject))
                                        state.recordReviewAnswer(correct)
                                        if (!correct) state.addWrong(rq.subject, quiz, i)
                                    }
                                },
                                interactionSource = interaction,
                                shape = MaterialTheme.shapes.large,
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressScale(interaction)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (revealed && isAnswer) cs.primary
                                        else cs.surfaceContainerHighest
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                "${'A' + i}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (revealed && isAnswer) cs.onPrimary
                                                else cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        option,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = fg
                                    )
                                }
                            }
                        }
                        if (chosen >= 0) {
                            val correct = chosen == quiz.answer
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (correct) cs.primaryContainer else cs.errorContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        if (correct) "回答正确！" else "答错了，正确答案是 ${'A' + quiz.answer}，已收进错题本",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (correct) cs.onPrimaryContainer else cs.onErrorContainer
                                    )
                                    if (quiz.explain.isNotBlank()) {
                                        Text(
                                            quiz.explain,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (correct) cs.onPrimaryContainer else cs.onErrorContainer
                                        )
                                    }
                                }
                            }
                            SquishButton(
                                onClick = {
                                    quizIdx = (quizIdx + 1) % ordered.size
                                    chosen = -1
                                },
                                height = 56.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (quizIdx + 1 >= ordered.size) "从头再来" else "下一题",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 小豆 AI 复习分析卡：
 * 不再固定教「怎么复习」，而是根据错题本、分科正确率、已学单元、今日复习进度算出三科优先级，
 * 直接给出 3 条可执行步骤，点一下就能跳到对应小测 / 错题本 / 学习页。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiAdviceCard(
    advice: ReviewAdvice,
    state: AppState,
    showData: Boolean,
    onToggleData: () -> Unit,
    onAction: (ReviewAction?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var aiText by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var aiRefresh by remember { mutableIntStateOf(0) }

    // 配置了真实 AI 时：进入复习页 / 切年级或教材 / 点「重新分析」会真正请求一次大模型
    LaunchedEffect(
        state.aiReady, state.aiProvider, state.aiBaseUrl, state.aiModel, state.aiApiKey,
        state.grade, state.mathEdition, aiRefresh
    ) {
        if (!state.aiReady) {
            aiText = ""
            aiError = null
            return@LaunchedEffect
        }
        aiLoading = true
        aiError = null
        val promptState = state
        val result = withContext(Dispatchers.IO) {
            runCatching { AiClient.analyzeReview(promptState) }
        }
        result.onSuccess { aiText = it }.onFailure { aiError = it.message ?: "请求失败" }
        aiLoading = false
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = cs.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpressiveTag(
                    text = if (state.aiReady) "小豆 AI · ${state.aiProviderName}" else "小豆 AI 复习分析",
                    container = cs.tertiary,
                    content = cs.onTertiary
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (state.aiReady) "真实大模型 · 联网" else "本机计算 · 不上传",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer.copy(alpha = 0.7f)
                )
            }
            Text(
                advice.headline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSecondaryContainer
            )
            Text(
                advice.summary,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSecondaryContainer.copy(alpha = 0.85f)
            )

            // 真实 AI 结论区（接入了服务商才出现请求）
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!state.aiReady) {
                        Text(
                            "想用真正的大模型分析？去「设置 → AI 接入」填服务商和 API Key，这里会自动联网分析这份学习数据。不填也能继续用下面的本机计划。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (aiLoading) {
                                LoadingIndicator(modifier = Modifier.width(28.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                if (aiLoading) "真实 AI 正在分析学习数据…" else "真实 AI 分析结论",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { if (!aiLoading) aiRefresh += 1 },
                                enabled = !aiLoading,
                                shape = CircleShape,
                                color = cs.secondaryContainer,
                                contentColor = cs.onSecondaryContainer
                            ) {
                                Text(
                                    if (aiLoading) "分析中…" else "重新分析 ↻",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (aiError != null) {
                            Text(
                                "AI 接口暂时调不通：$aiError\n下面先用本机分析顶上。",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        } else if (aiText.isNotBlank()) {
                            Text(
                                aiText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }

            Text(
                "本机快速计划（点一下直接执行）",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSecondaryContainer.copy(alpha = 0.9f)
            )
            advice.steps.forEachIndexed { i, step ->
                AdviceStepRow(i + 1, step, onAction)
            }
            Surface(
                onClick = onToggleData,
                shape = CircleShape,
                color = cs.surface.copy(alpha = 0.55f),
                contentColor = cs.onSecondaryContainer
            ) {
                Text(
                    if (showData) "收起三科数据 ▴" else "查看三科诊断数据 ▾",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            if (showData) {
                advice.subjects.forEach { d -> SubjectDiagRow(d) }
                Text(
                    advice.basis,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun AdviceStepRow(index: Int, step: ReviewStep, onAction: (ReviewAction?) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = { onAction(step.action) },
        enabled = step.action != null,
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerLowest,
        contentColor = cs.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(shape = CircleShape, color = cs.primary) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        "$index",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onPrimary
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    step.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    step.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                if (step.actionLabel != null) {
                    Text(
                        "${step.actionLabel} →",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectDiagRow(d: SubjectDiagnosis) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            d.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = cs.onSecondaryContainer,
            modifier = Modifier.width(42.dp)
        )
        Text(
            buildString {
                append(if (d.accuracyPercent != null) "正确率 ${d.accuracyPercent}%（${d.correct}/${d.answered}）" else "还没做过小测")
                append(" · 错题 ${d.wrong} 道 · 已学 ${d.learnedUnits}/${d.totalUnits} 单元")
            },
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSecondaryContainer.copy(alpha = 0.9f),
            modifier = Modifier.weight(1f)
        )
    }
}

/** 今日复习任务卡：自动统计今天做了多少题、重做对多少错题 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewTaskCard(state: AppState) {
    val cs = MaterialTheme.colorScheme
    val quizDone = state.reviewAnsweredToday.coerceAtMost(REVIEW_QUIZ_GOAL)
    val redoDone = state.reviewWrongFixedToday.coerceAtMost(REVIEW_REDO_GOAL)
    val progress = (quizDone + redoDone).toFloat() / (REVIEW_QUIZ_GOAL + REVIEW_REDO_GOAL)

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = cs.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "今日复习任务",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = cs.onPrimaryContainer
                )
            }
            LinearWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                color = cs.primary,
                trackColor = cs.surface.copy(alpha = 0.55f)
            )
            ReviewGoalRow(
                done = quizDone >= REVIEW_QUIZ_GOAL,
                text = "完成 $REVIEW_QUIZ_GOAL 道复习小测（$quizDone/$REVIEW_QUIZ_GOAL）",
                contentColor = cs.onPrimaryContainer
            )
            ReviewGoalRow(
                done = redoDone >= REVIEW_REDO_GOAL,
                text = "在错题本重做对 $REVIEW_REDO_GOAL 道错题（$redoDone/$REVIEW_REDO_GOAL）",
                contentColor = cs.onPrimaryContainer
            )
            Text(
                "今日已做 ${state.reviewAnsweredToday} 题 · 答对 ${state.reviewCorrectToday} 题" +
                    if (state.checkedToday) " · 今天已打卡" else "",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun ReviewGoalRow(done: Boolean, text: String, contentColor: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = if (done) "已完成" else "未完成",
            tint = contentColor.copy(alpha = if (done) 1f else 0.35f),
            modifier = Modifier.width(22.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
            color = contentColor.copy(alpha = if (done) 1f else 0.8f)
        )
    }
}

/** 错题重做弹窗：答对自动移出错题本，并完成今日任务里的「错题复习」 */
@Composable
private fun RedoWrongDialog(w: WrongItem, state: AppState, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var chosen by remember(w.id) { mutableStateOf(-1) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = cs.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveTag(
                    text = "${w.grade} 年级 · ${w.subject}",
                    container = cs.secondaryContainer,
                    content = cs.onSecondaryContainer
                )
                Text(
                    "错题重做",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    w.question,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                w.options.forEachIndexed { i, option ->
                    val isAnswer = i == w.answer
                    val revealed = chosen >= 0
                    val bg = when {
                        revealed && isAnswer -> cs.primaryContainer
                        revealed && i == chosen -> cs.errorContainer
                        else -> cs.surfaceContainerLowest
                    }
                    val fg = when {
                        revealed && isAnswer -> cs.onPrimaryContainer
                        revealed && i == chosen -> cs.onErrorContainer
                        else -> cs.onSurface
                    }
                    val interaction = remember(w.id, i) { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            if (chosen < 0) {
                                chosen = i
                                val correct = i == w.answer
                                state.recordQuiz(correct, ReviewAdvisor.subjectIndexOf(w.subject))
                                state.recordReviewAnswer(correct, fromWrongRedo = true)
                                if (correct) state.removeWrong(w.id)
                            }
                        },
                        interactionSource = interaction,
                        shape = MaterialTheme.shapes.large,
                        color = bg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interaction)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${'A' + i}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(option, style = MaterialTheme.typography.bodyLarge, color = fg)
                        }
                    }
                }
                if (chosen >= 0) {
                    val correct = chosen == w.answer
                    Text(
                        if (correct) "重做正确！已从错题本移出，今日「错题复习」任务完成。"
                        else "又答错了，正确答案是 ${'A' + w.answer}。看看解析，明天再重做一次。",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (correct) cs.primary else cs.error
                    )
                    if (w.explain.isNotBlank()) {
                        Text(
                            "解析：${w.explain}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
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
private fun WrongCard(w: WrongItem, onRedo: () -> Unit, onRemove: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Text(
                    "${w.grade} 年级 · ${w.subject}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Text(
                w.question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val chosenText = w.options.getOrNull(w.chosen) ?: ""
            val answerText = w.options.getOrNull(w.answer) ?: ""
            Text(
                "你的答案：${'A' + w.chosen.coerceAtLeast(0)}. $chosenText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                "正确答案：${'A' + w.answer.coerceAtLeast(0)}. $answerText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            if (w.explain.isNotBlank()) {
                Text(
                    "解析：${w.explain}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onRedo,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        "重做这道",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    onClick = onRemove,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Text(
                        "移出错题本",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
