package com.englishstar.android.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class ChatMessage(val fromMe: Boolean, val text: String)

data class WrongItem(
    val id: Long,
    val subject: String,
    val grade: Int,
    val question: String,
    val options: List<String>,
    val chosen: Int,
    val answer: Int,
    val explain: String
)

data class DailyTask(val key: String, val title: String, val tip: String)

data class BadgeInfo(val title: String, val desc: String, val unlocked: Boolean)

class AppState(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("english_star", Context.MODE_PRIVATE)

    /** 数据源：assets/textbooks.json（1–6 年级 语数英 全册教材内容） */
    val grades: List<GradeData> by lazy { AppData.load(appContext) }

    var tab by mutableIntStateOf(0)

    /** 首页快捷入口跳转到学习页时要预选的科目（-1 表示不指定） */
    var pendingSubject by mutableIntStateOf(-1)

    /** 当前年级 1–6 */
    var grade by mutableIntStateOf(prefs.getInt("grade", 1).coerceIn(1, 6))
        private set
    /** 数学教材版本：0 = 冀教版，1 = 人教版 */
    var mathEdition by mutableIntStateOf(prefs.getInt("mathEdition", 0).coerceIn(0, 1))
        private set

    fun updateGrade(v: Int) {
        val g = v.coerceIn(1, 6)
        grade = g
        prefs.edit().putInt("grade", g).apply()
    }

    fun updateMathEdition(v: Int) {
        val e = v.coerceIn(0, 1)
        mathEdition = e
        prefs.edit().putInt("mathEdition", e).apply()
    }

    // ---------- 真实 AI 接入（OpenAI 兼容服务商，可选） ----------
    var aiProvider by mutableIntStateOf(prefs.getInt("aiProvider", 0))
        private set
    var aiBaseUrl by mutableStateOf(prefs.getString("aiBaseUrl", AiProviders.list[0].baseUrl) ?: "")
        private set
    var aiModel by mutableStateOf(prefs.getString("aiModel", AiProviders.list[0].defaultModel) ?: "")
        private set
    var aiApiKey by mutableStateOf(prefs.getString("aiApiKey", "") ?: "")
        private set

    /** 服务商、地址、模型、Key 都填好才算就绪；否则自动退回本机分析 */
    val aiReady: Boolean
        get() = aiApiKey.isNotBlank() && aiBaseUrl.isNotBlank() && aiModel.isNotBlank()

    val aiProviderName: String
        get() = AiProviders.list.getOrNull(aiProvider)?.name ?: "自定义"

    fun updateAiProvider(index: Int) {
        val i = index.coerceIn(0, AiProviders.list.lastIndex)
        val p = AiProviders.list[i]
        aiProvider = i
        aiBaseUrl = p.baseUrl
        aiModel = p.defaultModel
        prefs.edit().putInt("aiProvider", i).putString("aiBaseUrl", aiBaseUrl).putString("aiModel", aiModel).apply()
    }

    fun updateAiBaseUrl(v: String) {
        aiBaseUrl = v.trim()
        prefs.edit().putString("aiBaseUrl", aiBaseUrl).apply()
    }

    fun updateAiModel(v: String) {
        aiModel = v.trim()
        prefs.edit().putString("aiModel", aiModel).apply()
    }

    fun updateAiApiKey(v: String) {
        aiApiKey = v.trim()
        prefs.edit().putString("aiApiKey", aiApiKey).apply()
    }

    fun currentGrade(): GradeData =
        grades.firstOrNull { it.grade == grade } ?: grades.firstOrNull()
        ?: error("textbooks.json 为空")

    /** 当前年级、当前数学版本下的某一科（0 语文 / 1 数学 / 2 英语） */
    fun subject(index: Int): SubjectData = currentGrade().subject(index, mathEdition)

    var themeMode by mutableIntStateOf(prefs.getInt("themeMode", 0))
        private set
    var dynamicColor by mutableStateOf(prefs.getBoolean("dynamicColor", true))
        private set
    var seedIndex by mutableIntStateOf(prefs.getInt("seedIndex", 0))
        private set
    var expressive by mutableStateOf(prefs.getBoolean("expressive", true))
        private set

    /** 按压触感反馈开关（默认开） */
    var hapticsEnabled by mutableStateOf(prefs.getBoolean("haptics", true))
        private set

    /** 界面风格：0 = 谷歌风（Material 3 Expressive），1 = 苹果风（青音液态玻璃） */
    var uiStyle by mutableIntStateOf(prefs.getInt("uiStyle", 0).coerceIn(0, 1))
        private set
    val appleStyle: Boolean get() = uiStyle == 1

    fun updateUiStyle(v: Int) {
        val s = v.coerceIn(0, 1)
        uiStyle = s
        prefs.edit().putInt("uiStyle", s).apply()
    }

    private val today: LocalDate get() = LocalDate.now()
    private val todayIso: String get() = today.toString()

    var streak by mutableIntStateOf(prefs.getInt("streak", 0))
        private set
    var checkedToday by mutableStateOf(false)
        private set

    /** 今日已完成的每日任务 key 集合 */
    var todayTasks by mutableStateOf(setOf<String>())
        private set

    val doneTasks: Int get() = DAILY_TASKS.count { it.key in todayTasks }

    // ---------- 打卡日历 ----------
    val checkinDays = mutableStateListOf<String>()
    private var lastCheckDate: String = ""

    // ---------- 错题本 ----------
    val wrongItems = mutableStateListOf<WrongItem>()
    val wrongCount: Int get() = wrongItems.size

    // ---------- 学习统计 / 积分 ----------
    var stars by mutableIntStateOf(prefs.getInt("stars", 0))
        private set
    var quizAnswered by mutableIntStateOf(prefs.getInt("quizAnswered", 0))
        private set
    var quizCorrect by mutableIntStateOf(prefs.getInt("quizCorrect", 0))
        private set

    /** 分科累计答题数：[语文, 数学, 英语]，供 AI 复习分析判断哪科最弱 */
    var subjectAnswered by mutableStateOf(loadTriple("subjAnswered"))
        private set
    /** 分科累计答对数：[语文, 数学, 英语] */
    var subjectCorrect by mutableStateOf(loadTriple("subjCorrect"))
        private set

    private fun loadTriple(key: String): List<Int> {
        val list = (prefs.getString(key, "") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }
        return if (list.size == 3) list else listOf(0, 0, 0)
    }

    // ---------- 今日复习任务（按天重置） ----------
    /** 今天完成的复习小测题数 */
    var reviewAnsweredToday by mutableIntStateOf(0)
        private set
    /** 今天答对的复习小测题数 */
    var reviewCorrectToday by mutableIntStateOf(0)
        private set
    /** 今天重做对的错题数 */
    var reviewWrongFixedToday by mutableIntStateOf(0)
        private set

    private var parentPin: String = prefs.getString("parentPin", "1234") ?: "1234"

    val learnedUnits = mutableStateListOf<Int>()

    val messages = mutableStateListOf(
        ChatMessage(false, "你好，我是小豆老师 🌟 今天想先复习哪一科？也可以让我给你出几道口算题。")
    )

    init {
        // 新编码：年级*10000 + 科目*1000 + 教材版本*100 + 单元序号；旧版的两位数编码丢弃
        val saved = prefs.getString("learned", "") ?: ""
        saved.split(",").mapNotNull { it.toIntOrNull() }.filter { it >= 10000 }.distinct().forEach { learnedUnits.add(it) }

        // 打卡状态按日期判断，跨天自动重置“今天是否打卡”
        lastCheckDate = prefs.getString("lastCheckDate", "") ?: ""
        if (lastCheckDate.isEmpty() && prefs.getBoolean("checkedToday", false)) {
            lastCheckDate = todayIso
        }
        checkedToday = lastCheckDate == todayIso

        prefs.getString("checkinDays", "")?.split(",")?.filter { it.isNotBlank() }?.distinct()?.forEach { checkinDays.add(it) }
        if (checkedToday && todayIso !in checkinDays) checkinDays.add(todayIso)

        // 今日任务
        val savedTasks = prefs.getString("tasks_$todayIso", "") ?: ""
        val loadedTasks = savedTasks.split(",").filter { it.isNotBlank() }.toMutableSet()
        // 修复：老版本升级上来时「已打卡」是从旧键 checkedToday 迁移的，新的今日任务里没有 checkin，
        // 导致已打卡但进度还是 0%。这里补上并写回。
        if (checkedToday && loadedTasks.add("checkin")) {
            prefs.edit().putString("tasks_$todayIso", loadedTasks.joinToString(",")).apply()
        }
        todayTasks = loadedTasks

        // 今日复习任务统计（按天存）
        try {
            val rs = JSONObject(prefs.getString("reviewStats_$todayIso", "{}") ?: "{}")
            reviewAnsweredToday = rs.optInt("a", 0)
            reviewCorrectToday = rs.optInt("c", 0)
            reviewWrongFixedToday = rs.optInt("w", 0)
        } catch (_: Throwable) {
            // 损坏数据忽略，按 0 开始
        }

        // 错题本
        prefs.getString("wrongBook", "")?.let { raw ->
            if (raw.isNotBlank()) {
                try {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        wrongItems.add(
                            WrongItem(
                                id = o.optLong("id"),
                                subject = o.optString("subject"),
                                grade = o.optInt("grade"),
                                question = o.optString("question"),
                                options = (0 until o.optJSONArray("options").let { it?.length() ?: 0 })
                                    .map { o.getJSONArray("options").optString(it) },
                                chosen = o.optInt("chosen"),
                                answer = o.optInt("answer"),
                                explain = o.optString("explain")
                            )
                        )
                    }
                } catch (_: Throwable) {
                    // 损坏数据直接忽略
                }
            }
        }
    }

    private fun unitKey(subject: Int, edition: Int, unit: Int): Int =
        grade * 10000 + subject * 1000 + edition * 100 + unit

    fun updateThemeMode(v: Int) {
        themeMode = v
        prefs.edit().putInt("themeMode", v).apply()
    }

    fun updateDynamicColor(v: Boolean) {
        dynamicColor = v
        prefs.edit().putBoolean("dynamicColor", v).apply()
    }

    fun updateSeedIndex(v: Int) {
        seedIndex = v
        prefs.edit().putInt("seedIndex", v).apply()
    }

    fun updateExpressive(v: Boolean) {
        expressive = v
        prefs.edit().putBoolean("expressive", v).apply()
    }

    fun updateHaptics(v: Boolean) {
        hapticsEnabled = v
        prefs.edit().putBoolean("haptics", v).apply()
    }

    // ---------- 每日任务 ----------
    fun toggleTask(key: String) {
        if (key == "checkin") return
        todayTasks = if (key in todayTasks) todayTasks - key else todayTasks + key
        prefs.edit().putString("tasks_$todayIso", todayTasks.joinToString(",")).apply()
    }

    private fun markTask(key: String) {
        if (key !in todayTasks) {
            todayTasks = todayTasks + key
            prefs.edit().putString("tasks_$todayIso", todayTasks.joinToString(",")).apply()
        }
    }

    // ---------- 打卡 ----------
    fun checkIn() {
        if (checkedToday) {
            // 已打卡但任务里缺 checkin（升级迁移场景），补上保证进度正确
            markTask("checkin")
            return
        }
        val yesterday = today.minusDays(1).toString()
        streak = when {
            lastCheckDate == yesterday -> streak + 1
            lastCheckDate == todayIso -> streak
            lastCheckDate.isEmpty() -> maxOf(1, streak + 1)
            else -> 1
        }
        lastCheckDate = todayIso
        checkedToday = true
        if (todayIso !in checkinDays) checkinDays.add(todayIso)
        if (checkinDays.size > 400) checkinDays.removeAt(0)
        markTask("checkin")
        addStars(3)
        prefs.edit()
            .putBoolean("checkedToday", true)
            .putString("lastCheckDate", lastCheckDate)
            .putInt("streak", streak)
            .putString("checkinDays", checkinDays.joinToString(","))
            .apply()
    }

    // ---------- 学习单元 ----------
    fun isLearned(subject: Int, unit: Int): Boolean =
        learnedUnits.contains(unitKey(subject, if (subject == 1) mathEdition else 0, unit))

    fun toggleLearned(subject: Int, unit: Int) {
        val key = unitKey(subject, if (subject == 1) mathEdition else 0, unit)
        if (learnedUnits.contains(key)) {
            learnedUnits.remove(key)
        } else {
            learnedUnits.add(key)
            addStars(2)
        }
        prefs.edit().putString("learned", learnedUnits.joinToString(",")).apply()
    }

    // ---------- 错题本 ----------
    fun addWrong(subject: String, quiz: QuizItem, chosen: Int) {
        val item = WrongItem(
            id = System.currentTimeMillis(),
            subject = subject,
            grade = grade,
            question = quiz.question,
            options = quiz.options,
            chosen = chosen,
            answer = quiz.answer,
            explain = quiz.explain
        )
        wrongItems.add(0, item)
        if (wrongItems.size > 300) wrongItems.removeAt(wrongItems.size - 1)
        persistWrong()
    }

    fun removeWrong(id: Long) {
        wrongItems.removeAll { it.id == id }
        persistWrong()
    }

    fun clearWrong() {
        wrongItems.clear()
        persistWrong()
    }

    private fun persistWrong() {
        val arr = JSONArray()
        wrongItems.forEach { w ->
            val o = JSONObject()
            o.put("id", w.id)
            o.put("subject", w.subject)
            o.put("grade", w.grade)
            o.put("question", w.question)
            o.put("options", JSONArray(w.options))
            o.put("chosen", w.chosen)
            o.put("answer", w.answer)
            o.put("explain", w.explain)
            arr.put(o)
        }
        prefs.edit().putString("wrongBook", arr.toString()).apply()
    }

    // ---------- 小测与积分 ----------
    /**
     * @param subjectIndex 0 语文 / 1 数学 / 2 英语；传入后会累计该科的答题与答对数量，供 AI 复习分析使用
     */
    fun recordQuiz(correct: Boolean, subjectIndex: Int? = null) {
        quizAnswered += 1
        if (correct) {
            quizCorrect += 1
            addStars(5)
        }
        if (subjectIndex != null && subjectIndex in 0..2) {
            val a = subjectAnswered.toMutableList()
            val c = subjectCorrect.toMutableList()
            a[subjectIndex] = a[subjectIndex] + 1
            if (correct) c[subjectIndex] = c[subjectIndex] + 1
            subjectAnswered = a
            subjectCorrect = c
        }
        prefs.edit()
            .putInt("quizAnswered", quizAnswered)
            .putInt("quizCorrect", quizCorrect)
            .putString("subjAnswered", subjectAnswered.joinToString(","))
            .putString("subjCorrect", subjectCorrect.joinToString(","))
            .apply()
    }

    /** 当前年级、当前数学版本下，某科已标记「已学」的单元数 */
    fun learnedUnitsFor(subject: Int): Int {
        val edition = if (subject == 1) mathEdition else 0
        return learnedUnits.count { key ->
            key / 10000 == grade && (key / 1000) % 10 == subject && (key / 100) % 10 == edition
        }
    }

    /**
     * 记录一次复习答题：计入今日复习任务。
     * @param fromWrongRedo 是否来自「错题重做」；重做答对会累计「重做对错题」并使今日任务的「错题复习」自动完成。
     */
    fun recordReviewAnswer(correct: Boolean, fromWrongRedo: Boolean = false) {
        reviewAnsweredToday += 1
        if (correct) reviewCorrectToday += 1
        if (fromWrongRedo && correct) {
            reviewWrongFixedToday += 1
            // 重做对错题 → 今日任务里的「错题复习」自动完成
            markTask("wrong")
        }
        prefs.edit()
            .putString(
                "reviewStats_$todayIso",
                JSONObject()
                    .put("a", reviewAnsweredToday)
                    .put("c", reviewCorrectToday)
                    .put("w", reviewWrongFixedToday)
                    .toString()
            )
            .apply()
    }

    fun addStars(n: Int) {
        stars += n
        prefs.edit().putInt("stars", stars).apply()
    }

    fun totalLearned(): Int = learnedUnits.size

    fun accuracyText(): String =
        if (quizAnswered == 0) "还没有答题记录" else "${quizCorrect * 100 / quizAnswered}%（${quizCorrect}/${quizAnswered}）"

    fun badges(): List<BadgeInfo> = listOf(
        BadgeInfo("初次打卡", "完成第一次打卡", checkinDays.isNotEmpty()),
        BadgeInfo("坚持 3 天", "连续打卡 3 天", streak >= 3),
        BadgeInfo("坚持 7 天", "连续打卡 7 天", streak >= 7),
        BadgeInfo("学习 10 单元", "累计标记 10 个单元已学", totalLearned() >= 10),
        BadgeInfo("答题小能手", "累计答对 10 道题", quizCorrect >= 10),
        BadgeInfo("错题清零", "错题本清空（且不再错）", wrongItems.isEmpty() && quizAnswered >= 5)
    )

    // ---------- 家长中心 ----------
    fun verifyParentPin(input: String): Boolean = input == parentPin

    fun updateParentPin(newPin: String): Boolean {
        if (newPin.length != 4 || newPin.any { !it.isDigit() }) return false
        parentPin = newPin
        prefs.edit().putString("parentPin", newPin).apply()
        return true
    }
}

val DAILY_TASKS = listOf(
    DailyTask("cn", "语文朗读", "读一篇课文或生字词"),
    DailyTask("math", "数学练习", "完成一页口算或例题"),
    DailyTask("en", "英语单词", "读 6 个单词或一段对话"),
    DailyTask("wrong", "错题复习", "重做 1 道错题"),
    DailyTask("checkin", "每日打卡", "点一次「立即打卡」")
)
