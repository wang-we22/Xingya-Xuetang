package com.englishstar.android.ui

import kotlin.math.max
import kotlin.math.roundToInt

/** AI 复习分析里对单科的诊断 */
data class SubjectDiagnosis(
    val index: Int,
    val name: String,
    val wrong: Int,
    val answered: Int,
    val correct: Int,
    val learnedUnits: Int,
    val totalUnits: Int,
    val nextUnitIndex: Int?,
    val nextUnitTitle: String?,
    /** 越需要优先复习，分数越高 */
    val score: Float
) {
    val accuracyPercent: Int? get() = if (answered > 0) (correct * 100f / answered).roundToInt() else null
}

/** AI 给出的可执行动作，复习页据此直接跳转，而不是只给一段文字建议 */
sealed interface ReviewAction {
    data object MixedQuiz : ReviewAction
    data class SubjectQuiz(val subject: Int) : ReviewAction
    data class FocusWrongBook(val subject: Int?) : ReviewAction
    data class StudyNextUnit(val subject: Int) : ReviewAction
}

data class ReviewStep(
    val title: String,
    val detail: String,
    val actionLabel: String?,
    val action: ReviewAction?
)

data class ReviewAdvice(
    val headline: String,
    val summary: String,
    val steps: List<ReviewStep>,
    val subjects: List<SubjectDiagnosis>,
    /** 当前最该优先复习的科目下标（0 语文 / 1 数学 / 2 英语） */
    val focusSubject: Int,
    /** 诊断依据一句话 */
    val basis: String
)

/**
 * 小豆 AI 复习分析（本机规则引擎，不上传任何数据）：
 * 读取 App 里真实产生的学习数据——错题本、分科答题数与正确率、已学单元数、今日复习任务进度——
 * 给三科打分排序，并输出「今天下一步该做什么」的 3 条可执行步骤。
 */
object ReviewAdvisor {
    private val NAMES = AppData.SUBJECT_NAMES

    /** 错题本里的科目名可能是「数学（冀教版）」，统一按关键字归到 0/1/2 */
    fun subjectIndexOf(subjectName: String): Int = when {
        subjectName.contains("语文") -> 0
        subjectName.contains("数学") -> 1
        else -> 2
    }

    fun analyze(state: AppState): ReviewAdvice {
        val grade = state.currentGrade()
        val diags = (0..2).map { i ->
            val subjectData = grade.subject(i, state.mathEdition)
            val wrong = state.wrongItems.count { it.subject.contains(NAMES[i]) }
            val answered = state.subjectAnswered[i]
            val correct = state.subjectCorrect[i]
            val learned = state.learnedUnitsFor(i).coerceAtMost(subjectData.units.size)
            val nextIdx = subjectData.units.indices.firstOrNull { !state.isLearned(i, it) }
            val nextTitle = nextIdx?.let { subjectData.units[it].title }
            val acc = if (answered > 0) correct.toFloat() / answered else null

            // 打分：错题权重最高，其次正确率，没做过题给一个"待摸底"的基础分
            var score = wrong * 4f
            score += if (acc != null) (1f - acc) * 6f else 1.5f
            if (wrong > 0 && acc == null) score += 1f
            if (wrong == 0 && nextIdx != null) score += 0.5f

            SubjectDiagnosis(
                index = i,
                name = NAMES[i],
                wrong = wrong,
                answered = answered,
                correct = correct,
                learnedUnits = learned,
                totalUnits = subjectData.units.size,
                nextUnitIndex = nextIdx,
                nextUnitTitle = nextTitle,
                score = score
            )
        }
        val sorted = diags.sortedByDescending { it.score }
        val top = sorted.first()
        val mostWrong = diags.maxByOrNull { it.wrong }?.takeIf { it.wrong > 0 }

        val totalWrong = state.wrongItems.size
        val totalLearned = diags.sumOf { it.learnedUnits }
        val totalUnits = diags.sumOf { it.totalUnits }
        val totalAnswered = state.subjectAnswered.sum()
        val totalCorrect = state.subjectCorrect.sum()
        val overallAcc = if (totalAnswered > 0) totalCorrect * 100 / totalAnswered else null

        val headline = when {
            totalAnswered == 0 && totalWrong == 0 ->
                "先做一轮全科小测，让小豆认识你现在的水平"
            mostWrong != null ->
                "今天先补${mostWrong.name}：错题最多（${mostWrong.wrong} 道）"
            top.accuracyPercent != null && top.accuracyPercent!! < 70 ->
                "${top.name}正确率只有 ${top.accuracyPercent}%，优先再练一练"
            top.nextUnitTitle != null && top.learnedUnits == 0 ->
                "${top.name}还没开始学，建议先学「${top.nextUnitTitle}」"
            else -> "三科状态不错，保持每天 3 道小测 + 重做错题"
        }

        val summary = buildString {
            append(grade.name).append(" · 三科已学 ").append(totalLearned).append("/").append(totalUnits).append(" 单元")
            append(" · 累计做题 ").append(totalAnswered).append(" 道")
            if (overallAcc != null) append("（总正确率 ").append(overallAcc).append("%）")
            append(" · 错题本 ").append(totalWrong).append(" 道")
        }

        val steps = ArrayList<ReviewStep>(3)
        // 第 1 步：优先处理错题；没有错题则保持手感 / 先摸底
        when {
            mostWrong != null -> steps.add(
                ReviewStep(
                    title = "第 1 步：先清${mostWrong.name}错题（${mostWrong.wrong} 道）",
                    detail = "在下面错题本点「重做这道」，做对会自动移出错题本，还能完成今日「错题复习」任务",
                    actionLabel = "看${mostWrong.name}错题",
                    action = ReviewAction.FocusWrongBook(mostWrong.index)
                )
            )
            totalAnswered == 0 -> steps.add(
                ReviewStep(
                    title = "第 1 步：全科摸底 3 题",
                    detail = "还没做过小测，先做 3 道语文、数学、英语混合题，小豆会按结果重新排计划",
                    actionLabel = "去做全科小测",
                    action = ReviewAction.MixedQuiz
                )
            )
            else -> steps.add(
                ReviewStep(
                    title = "第 1 步：保持手感",
                    detail = "错题本已清空，做 3 道${top.name}题巩固一下，别让手感凉了",
                    actionLabel = "做${top.name}小测",
                    action = ReviewAction.SubjectQuiz(top.index)
                )
            )
        }
        // 第 2 步：正确率偏低就专项练题；否则去学下一个没学的单元
        if (totalAnswered == 0 && top.nextUnitTitle != null) {
            steps.add(
                ReviewStep(
                    title = "第 2 步：学${top.name}「${top.nextUnitTitle}」",
                    detail = "这是${top.name}还没学的第一个单元，先去学习页看要点，再回来做小测",
                    actionLabel = "去学这一单元",
                    action = ReviewAction.StudyNextUnit(top.index)
                )
            )
        } else if (top.accuracyPercent != null && top.accuracyPercent!! < 80) {
            steps.add(
                ReviewStep(
                    title = "第 2 步：${top.name}专项小测",
                    detail = "${top.name}目前正确率 ${top.accuracyPercent}%（${top.correct}/${top.answered}），再练 3 道把正确率拉到 80% 以上",
                    actionLabel = "做${top.name}小测",
                    action = ReviewAction.SubjectQuiz(top.index)
                )
            )
        } else if (top.nextUnitTitle != null) {
            steps.add(
                ReviewStep(
                    title = "第 2 步：学${top.name}下一个单元",
                    detail = "「${top.nextUnitTitle}」还没学，先去学习页看要点，再回来做小测",
                    actionLabel = "去学这一单元",
                    action = ReviewAction.StudyNextUnit(top.index)
                )
            )
        } else {
            steps.add(
                ReviewStep(
                    title = "第 2 步：三科混合小测",
                    detail = "三科书本单元都已学完，来一轮全科混合小测查漏补缺",
                    actionLabel = "去做全科小测",
                    action = ReviewAction.MixedQuiz
                )
            )
        }
        // 第 3 步：今日复习任务还差多少
        val quizLeft = max(0, 3 - state.reviewAnsweredToday)
        val redoLeft = max(0, 1 - state.reviewWrongFixedToday)
        if (quizLeft > 0 || redoLeft > 0) {
            steps.add(
                ReviewStep(
                    title = "第 3 步：完成今日复习任务",
                    detail = "还差 $quizLeft 道复习小测" + (if (redoLeft > 0) " + $redoLeft 道错题重做" else "") + "，做完今天复习就达标",
                    actionLabel = "去做小测",
                    action = ReviewAction.MixedQuiz
                )
            )
        } else {
            steps.add(
                ReviewStep(
                    title = "第 3 步：今日复习任务已完成",
                    detail = "今天 3 道小测和错题重做都完成了，去首页打卡收下星星吧",
                    actionLabel = null,
                    action = null
                )
            )
        }

        val basis = "分析依据：错题本 ${state.wrongItems.size} 道、分科答题 " +
            "${state.subjectAnswered[0]}/${state.subjectAnswered[1]}/${state.subjectAnswered[2]} 道（语/数/英）、" +
            "已学单元 ${totalLearned}/${totalUnits}、今日已做复习题 ${state.reviewAnsweredToday} 道（全部在本机计算）"

        return ReviewAdvice(headline, summary, steps, diags, top.index, basis)
    }

    /** 给小豆对话用的个性化复习回答 */
    fun chatReply(state: AppState, askedSubject: Int?): String {
        val advice = analyze(state)
        val diag = if (askedSubject != null) advice.subjects[askedSubject] else null
        if (diag != null) {
            val acc = diag.accuracyPercent
            return buildString {
                append("看你 App 里的数据，").append(diag.name).append("目前：")
                append("错题 ").append(diag.wrong).append(" 道，")
                append(if (acc != null) "做过 ${diag.answered} 道题、正确率 $acc%，" else "还没做过小测，")
                append("已学 ${diag.learnedUnits}/${diag.totalUnits} 个单元。")
                append("\n下一步：")
                if (diag.wrong > 0) append("先去复习页错题本把 ${diag.wrong} 道错题重做掉；")
                if (diag.nextUnitTitle != null) append("再学「${diag.nextUnitTitle}」；")
                if (acc != null && acc < 80) append("最后做 3 道${diag.name}小测把正确率提上来。")
                else append("最后做 3 道小测保持手感。")
            }
        }
        return buildString {
            append(advice.headline).append("。\n")
            advice.steps.forEachIndexed { i, s -> append("${i + 1}. ${s.title}").append(if (i == advice.steps.lastIndex) "" else "\n") }
            append("\n").append(advice.summary)
        }
    }
}
