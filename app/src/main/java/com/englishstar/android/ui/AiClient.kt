package com.englishstar.android.ui

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/** 支持的 OpenAI 兼容服务商（地址和模型名都可在设置里手动修改） */
data class AiProvider(
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val note: String
)

object AiProviders {
    val list = listOf(
        AiProvider(
            "豆包·火山方舟",
            "https://ark.cn-beijing.volces.com/api/v3",
            "",
            "模型名填火山方舟控制台里的 Model ID 或推理接入点 ID（如 ep-xxxxxxxx），以控制台为准"
        ),
        AiProvider(
            "DeepSeek",
            "https://api.deepseek.com/v1",
            "deepseek-chat",
            "在 platform.deepseek.com 申请 API Key；默认模型 deepseek-chat，可手动改成控制台当前可用模型"
        ),
        AiProvider(
            "通义千问",
            "https://dashscope.aliyuncs.com/compatible-mode/v1",
            "qwen-plus",
            "在阿里云百炼控制台申请 API Key；模型名以控制台为准，可手动修改"
        ),
        AiProvider(
            "Kimi",
            "https://api.moonshot.cn/v1",
            "moonshot-v1-8k",
            "在 platform.moonshot.cn 申请 API Key；模型名可能随服务商调整，可手动修改"
        ),
        AiProvider(
            "智谱 GLM",
            "https://open.bigmodel.cn/api/paas/v4",
            "glm-4-flash",
            "在 open.bigmodel.cn 申请 API Key；模型名以控制台为准"
        ),
        AiProvider(
            "自定义（OpenAI 兼容）",
            "",
            "",
            "填任意兼容 /chat/completions 的接口地址和模型名"
        )
    )
}

/** 真实大模型接入：只用 Java 自带 HttpURLConnection + org.json，不新增第三方依赖 */
object AiClient {

    private const val TIMEOUT_MS = 45_000

    fun chat(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<Pair<String, String>>,
        timeoutMs: Int = TIMEOUT_MS
    ): String {
        val base = baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) throw IllegalStateException("接口地址为空")
        if (apiKey.isBlank()) throw IllegalStateException("API Key 为空")
        if (model.isBlank()) throw IllegalStateException("模型名为空")
        val url = URL(if (base.endsWith("/chat/completions")) base else "$base/chat/completions")

        val body = JSONObject().apply {
            put("model", model.trim())
            put("stream", false)
            put("temperature", 0.6)
            put("messages", JSONArray().apply {
                messages.forEach { (role, content) ->
                    put(JSONObject().apply {
                        put("role", role)
                        put("content", content)
                    })
                }
            })
        }.toString()

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText) ?: ""
            if (code !in 200..299) {
                val snippet = text.take(220).replace("\n", " ")
                throw IllegalStateException("HTTP $code：$snippet")
            }
            val content = JSONObject(text)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                .orEmpty()
            if (content.isEmpty()) throw IllegalStateException("返回内容为空：${text.take(160)}")
            return content
        } catch (e: java.net.SocketTimeoutException) {
            throw IllegalStateException("请求超时，请检查网络或稍后再试")
        } catch (e: java.net.UnknownHostException) {
            throw IllegalStateException("无法连接服务器，请检查网络和接口地址")
        } finally {
            conn.disconnect()
        }
    }

    fun dataBrief(state: AppState): String {
        val advice = ReviewAdvisor.analyze(state)
        val grade = state.currentGrade()
        return buildString {
            append("年级：").append(grade.name)
            append("，数学版本：").append(if (state.mathEdition == 1) "人教版" else "冀教版").append("\n")
            append("各科诊断（来自 App 内真实学习记录）：\n")
            advice.subjects.forEach { d ->
                append("- ").append(d.name).append("：错题 ").append(d.wrong).append(" 道；")
                if (d.accuracyPercent != null) {
                    append("做过 ").append(d.answered).append(" 题，正确率 ").append(d.accuracyPercent).append("%；")
                } else {
                    append("还没做过小测；")
                }
                append("已学 ").append(d.learnedUnits).append("/").append(d.totalUnits).append(" 单元；")
                append("下一个未学单元：").append(d.nextUnitTitle ?: "无（已全部学完）").append("\n")
            }
            append("今日复习：已做 ").append(state.reviewAnsweredToday).append(" 道题（答对 ")
                .append(state.reviewCorrectToday).append(" 道），重做对错题 ").append(state.reviewWrongFixedToday)
                .append(" 道；连续打卡 ").append(state.streak).append(" 天\n")
            if (state.wrongItems.isNotEmpty()) {
                append("错题本里的题目（最多列 6 道）：\n")
                state.wrongItems.take(6).forEachIndexed { i, w ->
                    val ans = w.options.getOrNull(w.answer) ?: ""
                    append("${i + 1}. [").append(w.subject).append("] ").append(w.question)
                    append(" 正确答案：").append(ans)
                    if (w.explain.isNotBlank()) append("（解析：").append(w.explain.take(60)).append("）")
                    append("\n")
                }
            } else {
                append("错题本：空\n")
            }
        }
    }

    fun reviewPrompt(state: AppState): String = dataBrief(state)

    fun analyzeReview(state: AppState): String = chat(
        state.aiBaseUrl, state.aiApiKey, state.aiModel,
        listOf(
            "system" to "你是一位耐心的小学学习教练，也是「星芽学堂」App 里的 AI 复习助手。请根据下面这个孩子在本 App 里的真实学习数据，判断下一步最该复习什么、怎么复习。用中文回答，语气亲近鼓励，总字数不超过 220 字，格式固定为：第一句一句结论（指出最该先补哪科/为什么），然后 3 条编号建议（1. 2. 3.），每条不超过 35 字，必须具体到科目、单元或错题数量。不要使用 Markdown 标题、加粗或表情符号。",
            "user" to reviewPrompt(state)
        )
    )

    fun chatTutor(state: AppState, history: List<ChatMessage>, input: String): String {
        val msgs = ArrayList<Pair<String, String>>()
        msgs.add(
            "system" to "你是「小豆老师」，星芽学堂 App 里的 AI 学习伙伴，服务小学六年级学生。回答简短清楚（一般不超过 130 字），语气亲切，适合孩子看；遇到算术题可以一步步算；问复习计划时以下面真实数据为准。\n\n学习数据：\n${dataBrief(state)}"
        )
        history.filter { it.text.isNotBlank() }.takeLast(8).forEach { m ->
            msgs.add((if (m.fromMe) "user" else "assistant") to m.text)
        }
        msgs.add("user" to input)
        return chat(state.aiBaseUrl, state.aiApiKey, state.aiModel, msgs)
    }
}
