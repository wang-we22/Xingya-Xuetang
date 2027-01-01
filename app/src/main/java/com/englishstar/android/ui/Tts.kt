package com.englishstar.android.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

class TtsController(context: Context) {
    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    var ready by mutableStateOf(false)
        private set
    var initFailed by mutableStateOf(false)
        private set

    init {
        try {
            engine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                } else {
                    initFailed = true
                }
            }
        } catch (_: Throwable) {
            initFailed = true
        }
    }

    fun speak(text: String, english: Boolean): Boolean {
        val t = engine ?: return false
        if (!ready) return false
        return try {
            val locale = if (english) Locale.US else Locale.CHINA
            val res = t.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                false
            } else {
                t.setSpeechRate(if (english) 0.82f else 0.88f)
                t.setPitch(1.0f)
                t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "es_${System.currentTimeMillis()}")
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun shutdown() {
        try {
            engine?.stop()
            engine?.shutdown()
        } catch (_: Throwable) {
            // ignore
        }
    }
}

@Composable
fun rememberTtsController(): TtsController {
    val ctx = LocalContext.current
    val tts = remember { TtsController(ctx) }
    DisposableEffect(tts) {
        onDispose { tts.shutdown() }
    }
    return tts
}

@Composable
fun SpeakButton(
    tts: TtsController,
    text: String,
    english: Boolean,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    IconButton(
        onClick = {
            val ok = tts.speak(text, english)
            if (!ok) {
                Toast.makeText(
                    ctx,
                    "语音引擎不可用：请到 系统设置 → 更多设置 → 文字转语音 选择并下载英文语音（小米手机可安装讯飞语音引擎）",
                    Toast.LENGTH_LONG
                ).show()
            }
        },
        modifier = modifier.size(36.dp)
    ) {
        Icon(
            Icons.Default.PlayArrow,
            contentDescription = "朗读",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}
