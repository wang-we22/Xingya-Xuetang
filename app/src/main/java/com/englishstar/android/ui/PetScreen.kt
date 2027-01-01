package com.englishstar.android.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SUGGESTIONS = listOf(
    "下一步复习什么？",
    "语文哪里弱？",
    "数学哪里弱？",
    "英语哪里弱？"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PetScreen(state: AppState, onRequestPip: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, thinking) {
        val target = state.messages.size - 1 + if (thinking) 1 else 0
        if (target >= 0) listState.animateScrollToItem(target)
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || thinking) return
        state.messages.add(ChatMessage(true, t))
        input = ""
        thinking = true
        scope.launch {
            val aiResult = if (state.aiReady) {
                val history = state.messages.dropLast(1).toList()
                withContext(Dispatchers.IO) {
                    runCatching { AiClient.chatTutor(state, history, t) }
                }
            } else null
            val reply = when {
                aiResult == null -> {
                    delay(650)
                    Xiaodou.reply(t, state)
                }
                aiResult.isSuccess -> aiResult.getOrThrow()
                else -> "（AI 接口暂时调不通：${aiResult.exceptionOrNull()?.message}）\n先用本机小豆回答：\n" +
                    Xiaodou.reply(t, state)
            }
            state.messages.add(ChatMessage(false, reply))
            thinking = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        // 顶部主视觉卡
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "豆",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "小豆老师",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "${if (state.aiReady) "已接入 ${state.aiProviderName} · 可切小窗" else "本地陪学助手 · 可切小窗"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                FilledTonalButton(
                    onClick = onRequestPip,
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("小窗")
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages) { msg ->
                if (msg.fromMe) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "豆",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
            if (thinking) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(modifier = Modifier.size(40.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "小豆正在思考…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SUGGESTIONS.forEachIndexed { i, s ->
                FilterChip(
                    selected = false,
                    onClick = { send(s) },
                    label = { Text(s) },
                    shape = MaterialTheme.shapes.small,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = if (i % 2 == 0) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer,
                        labelColor = if (i % 2 == 0) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inputInteraction = remember { MutableInteractionSource() }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("问问小豆…") },
                shape = MaterialTheme.shapes.large,
                singleLine = true,
                interactionSource = inputInteraction,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(
                onClick = { send(input) },
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = "发送")
            }
        }
    }
}

object Xiaodou {
    private val arith = Regex("""(-?\d+(?:\.\d+)?)\s*([+\-*/×÷xX])\s*(-?\d+(?:\.\d+)?)""")

    fun reply(input: String, state: AppState? = null): String {
        val text = input.trim()
        if (text.isEmpty()) return "写点什么吧，我会认真回答的。"

        // 小豆 AI 复习分析：结合 App 里真实的错题、正确率、已学单元回答
        if (state != null &&
            (text.contains("复习") || text.contains("下一步") || text.contains("接下来") ||
                text.contains("该学") || text.contains("哪里弱") || text.contains("薄弱") || text.contains("分析"))
        ) {
            val asked = when {
                text.contains("语文") -> 0
                text.contains("数学") -> 1
                text.contains("英语") -> 2
                else -> null
            }
            return ReviewAdvisor.chatReply(state, asked)
        }

        val m = arith.find(text)
        if (m != null) {
            val a = m.groupValues[1].toDouble()
            val op = m.groupValues[2]
            val b = m.groupValues[3].toDouble()
            val result = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*", "x", "X", "×" -> a * b
                else -> if (b == 0.0) Double.NaN else a / b
            }
            if (result.isNaN()) return "除数不能是 0 哦，换个数试试。"
            val shown = if (!result.isInfinite() && result == Math.floor(result)) {
                result.toLong().toString()
            } else {
                String.format("%.2f", result)
            }
            return "$text = $shown，算对了吗？要不要再来一道？"
        }

        return when {
            text.contains("复习") && text.contains("语文") ->
                "语文复习可以分三步：① 先大声朗读本单元课文 1 遍，读出问句和感叹句的语气；② 把生字遮住拼音认读并组词；③ 挑 2 道课后题口头回答。要不要我出几道语文小题？"
            text.contains("复习") && text.contains("数学") ->
                "数学复习：先把本单元例题盖住答案重做一遍，再做 10 道口算，错题记到错题本，第二天只重做错题。"
            text.contains("复习") && text.contains("英语") ->
                "英语复习：听读课文 10 分钟，再用「看—读—遮住回想」三步记 4～6 个单词，最后用新单词说一个短句。"
            text.contains("复习") ->
                "想复习哪一科？语文、数学、英语我都能带你过一遍。比如你可以说「怎么复习语文」。"
            text.contains("单词") ->
                "背单词小技巧：① 先听准发音再记拼写；② 遮住中文说英文、遮住英文说中文各一轮；③ 当晚和第二天各抽认一次，记得更牢。"
            text.contains("题") || text.contains("口算") ->
                "来一组口算：3 + 5 = ? 9 - 4 = ? 6 + 2 = ? 10 - 3 = ? 你也可以直接输入算式，比如「3+5」，我帮你算。"
            text.contains("重点") || text.contains("讲") ->
                "本单元重点：认识生字、按笔顺写字、朗读课文读出语气。去「学习」页打开具体单元，那里有要点和字词卡。"
            text.contains("你好") || text.contains("嗨") ->
                "你好呀！我是小豆老师，可以陪你复习、出题、讲重点。"
            else ->
                "我记下你的问题了：「$text」。可以试试问我：怎么复习语文 / 背单词技巧 / 出几道口算题。"
        }
    }
}
