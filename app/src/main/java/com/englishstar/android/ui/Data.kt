package com.englishstar.android.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class WordItem(val word: String, val pinyin: String, val tip: String)

data class QuizItem(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explain: String
)

data class EnLine(val en: String, val zh: String)

data class EnPart(val label: String, val lines: List<EnLine>)

data class UnitItem(
    val title: String,
    val sums: List<String>,
    val hows: List<String>,
    val words: List<WordItem>,
    val quizzes: List<QuizItem>,
    val open: List<Pair<String, String>>,
    val parts: List<EnPart>
)

data class SubjectData(
    val name: String,
    val units: List<UnitItem>,
    val quizzes: List<QuizItem>,
    val reviewTips: List<String>
)

data class GradeData(
    val grade: Int,
    val name: String,
    val chinese: SubjectData,
    val mathJj: SubjectData,
    val mathRj: SubjectData,
    val english: SubjectData
) {
    fun subject(index: Int, mathEdition: Int): SubjectData = when (index) {
        0 -> chinese
        1 -> if (mathEdition == 1) mathRj else mathJj
        else -> english
    }
}

object AppData {
    val SUBJECT_NAMES = listOf("语文", "数学", "英语")

    @Volatile
    private var loaded: List<GradeData>? = null

    fun load(context: Context): List<GradeData> {
        loaded?.let { return it }
        val text = context.applicationContext.assets.open("textbooks.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val arr = root.getJSONArray("grades")
        val list = ArrayList<GradeData>(arr.length())
        for (i in 0 until arr.length()) {
            val g = arr.getJSONObject(i)
            val gNum = g.getInt("g")
            val mathObj = g.getJSONObject("math")
            list.add(
                GradeData(
                    grade = gNum,
                    name = g.getString("name"),
                    chinese = buildSubject("语文", g.getJSONArray("cn"), "复习", false),
                    mathJj = buildSubject("数学（冀教版）", mathObj.getJSONArray("jj"), "学法", false),
                    mathRj = buildSubject("数学（人教版）", mathObj.getJSONArray("rj"), "学法", false),
                    english = buildEnglish(gNum, g.getJSONArray("en"), g.optJSONArray("enQuiz"))
                )
            )
        }
        loaded = list
        return list
    }

    private fun strArray(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        val out = ArrayList<String>(a.length())
        for (i in 0 until a.length()) out.add(a.optString(i))
        return out
    }

    private fun buildQuiz(a: JSONArray?): List<QuizItem> {
        val out = ArrayList<QuizItem>()
        if (a == null) return out
        for (i in 0 until a.length()) {
            val q = a.getJSONArray(i)
            out.add(
                QuizItem(
                    question = q.getString(0),
                    options = strArray(q.getJSONArray(1)),
                    answer = q.getInt(2),
                    explain = q.optString(3)
                )
            )
        }
        return out
    }

    private fun buildSubject(name: String, arr: JSONArray, howTitle: String, english: Boolean): SubjectData {
        val units = ArrayList<UnitItem>(arr.length())
        val allQuiz = ArrayList<QuizItem>()
        val tips = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val u = arr.getJSONObject(i)
            val words = ArrayList<WordItem>()
            val wa = u.getJSONArray("words")
            for (j in 0 until wa.length()) {
                val w = wa.getJSONArray(j)
                words.add(
                    if (english) WordItem(w.getString(0), w.optString(2), w.optString(1))
                    else WordItem(w.getString(0), w.getString(1), "部首 ${w.optString(2)} · ${w.optString(3)}")
                )
            }
            val quiz = buildQuiz(u.optJSONArray("quiz"))
            allQuiz.addAll(quiz)
            val open = ArrayList<Pair<String, String>>()
            val oa = u.optJSONArray("open")
            if (oa != null) for (j in 0 until oa.length()) {
                val o = oa.getJSONArray(j)
                open.add(o.getString(0) to o.optString(1))
            }
            val parts = ArrayList<EnPart>()
            val pa = u.optJSONArray("parts")
            if (pa != null) for (j in 0 until pa.length()) {
                val p = pa.getJSONObject(j)
                val la = p.getJSONArray("lines")
                val lines = ArrayList<EnLine>(la.length())
                for (k in 0 until la.length()) {
                    val ln = la.getJSONArray(k)
                    lines.add(EnLine(ln.getString(0), ln.optString(1)))
                }
                parts.add(EnPart(p.getString("k"), lines))
            }
            val hows = strArray(u.optJSONArray("how"))
            if (tips.size < 4) hows.firstOrNull()?.let { if (it.isNotBlank()) tips.add(it) }
            units.add(
                UnitItem(
                    title = u.getString("title"),
                    sums = strArray(u.optJSONArray("sum")),
                    hows = hows,
                    words = words,
                    quizzes = quiz,
                    open = open,
                    parts = parts
                )
            )
        }
        val tipsFinal = if (tips.isEmpty()) listOf("先读要点，再做题巩固", "错题当天整理，第二天重做") else tips
        return SubjectData(name, units, allQuiz, tipsFinal)
    }

    private fun buildEnglish(g: Int, arr: JSONArray, quizzes: JSONArray?): SubjectData {
        val units = ArrayList<UnitItem>(arr.length())
        for (i in 0 until arr.length()) {
            val u = arr.getJSONObject(i)
            val words = ArrayList<WordItem>()
            val wa = u.getJSONArray("enWords")
            for (j in 0 until wa.length()) {
                val w = wa.getJSONArray(j)
                words.add(WordItem(w.getString(0), w.optString(2), w.optString(1)))
            }
            val parts = ArrayList<EnPart>()
            val pa = u.optJSONArray("parts")
            if (pa != null) for (j in 0 until pa.length()) {
                val p = pa.getJSONObject(j)
                val la = p.getJSONArray("lines")
                val lines = ArrayList<EnLine>(la.length())
                for (k in 0 until la.length()) {
                    val ln = la.getJSONArray(k)
                    lines.add(EnLine(ln.getString(0), ln.optString(1)))
                }
                parts.add(EnPart(p.getString("k"), lines))
            }
            units.add(
                UnitItem(
                    title = u.getString("title"),
                    sums = strArray(u.optJSONArray("sum")),
                    hows = strArray(u.optJSONArray("how")),
                    words = words,
                    quizzes = emptyList(),
                    open = emptyList(),
                    parts = parts
                )
            )
        }
        val tips = if (g <= 2) listOf(
            "每天听读 5 分钟，跟着读并做动作",
            "单词只要求听懂、会说，不要求默写",
            "把句子和图片或实物对应起来记"
        ) else listOf(
            "先跟读 Let's talk 对话 2 遍，再看着中文说英文",
            "单词按「看—读—遮住回想」三步记，每天 6 个",
            "句型放在对话里背，不要孤立背单词"
        )
        return SubjectData("英语", units, buildQuiz(quizzes), tips)
    }
}
