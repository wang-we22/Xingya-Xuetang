package com.englishstar.android.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.englishstar.android.NotificationHelper
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: AppState, onRequestPip: () -> Unit) {
    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted) {
            NotificationHelper.postStudyUpdate(context, state.streak, state.doneTasks, 5)
        }
    }
    val sdk = Build.VERSION.SDK_INT
    val dynamicOk = sdk >= Build.VERSION_CODES.S
    val liveOk = sdk >= 36
    val semanticOk = sdk >= 37
    val island = remember { NotificationHelper.queryIslandStatus(context) }
    var showParent by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpressiveHeader(
                kicker = "个性化 · 系统能力",
                title = "设置",
                subtitle = "主题、通知、小豆和 Material 3 特性都在这里"
            )
        }
        item { SettingsSectionLabel("学习与外观") }

        item {
            SettingsCard("年级与教材") {
                Text("当前年级", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.grades.forEach { gd ->
                        FilterChip(
                            selected = state.grade == gd.grade,
                            onClick = { state.updateGrade(gd.grade) },
                            label = { Text(gd.name) }
                        )
                    }
                }
                Text("数学教材版本", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val eds = listOf("冀教版", "人教版")
                    eds.forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = state.mathEdition == i,
                            onClick = { state.updateMathEdition(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, eds.size),
                            label = { Text(label) }
                        )
                    }
                }
                val cnTotal = state.grades.sumOf { it.chinese.units.size }
                val jjTotal = state.grades.sumOf { it.mathJj.units.size }
                val rjTotal = state.grades.sumOf { it.mathRj.units.size }
                val enTotal = state.grades.sumOf { it.english.units.size }
                Text(
                    "已内置：语文 $cnTotal 单元 · 数学 冀教版 $jjTotal / 人教版 $rjTotal 单元 · 英语 $enTotal 单元（1–6 年级全部）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsCard("界面风格（苹果风开关）") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "苹果风 · 液态玻璃",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "开启：青音 Liquid Glass（玻璃底栏、玻璃按钮、玻璃卡片、玻璃开关）；关闭：Material 3 Expressive 谷歌风。切换立即生效并保存在本机。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.appleStyle) {
                        // 直接接入青音源码里的 GlassSwitch（玻璃滑轨 + 拖动折射回弹）
                        AppleGlassSwitch(
                            checked = true,
                            onCheckedChange = { if (!it) state.updateUiStyle(0) }
                        )
                    } else {
                        AppSwitch(
                            checked = false,
                            onCheckedChange = { if (it) state.updateUiStyle(1) }
                        )
                    }
                }
                Text(
                    "苹果风接入开源项目 Qyin Liquid Glass 2.0（青音，MIT 许可）的 Jetpack Compose 组件，开关即青音 GlassSwitch。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsCard("外观 · Material You") {
                Text("主题模式", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val modes = listOf("跟随系统", "浅色", "深色")
                    modes.forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = state.themeMode == i,
                            onClick = { state.updateThemeMode(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                            label = { Text(label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("动态取色（跟随壁纸）", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (dynamicOk) "Material You：当前系统支持（Android 12+）"
                            else "当前系统低于 Android 12，将使用下方种子色",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppSwitch(
                        checked = state.dynamicColor && dynamicOk,
                        enabled = dynamicOk,
                        onCheckedChange = { state.updateDynamicColor(it) }
                    )
                }
                if (!state.dynamicColor || !dynamicOk) {
                    Text("主题种子色", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SEEDS.forEachIndexed { i, seed ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(seed.color, CircleShape)
                                    .then(
                                        if (state.seedIndex == i) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    )
                                    .clickable { state.updateSeedIndex(i) }
                            )
                        }
                    }
                    Text(
                        "当前种子色：${SEEDS[state.seedIndex.coerceIn(0, SEEDS.size - 1)].name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("M3 Expressive 弹簧动效", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "按下回弹、形变加载、大圆角形状刻度（Android 8.0+ 均可用）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppSwitch(
                        checked = state.expressive,
                        onCheckedChange = { state.updateExpressive(it) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("按压触感反馈", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "按钮按下时轻微震动，增强挤压手感（部分小米机型需在系统设置里打开触感反馈）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppSwitch(
                        checked = state.hapticsEnabled,
                        onCheckedChange = { state.updateHaptics(it) }
                    )
                }
            }
        }

        item { SettingsSectionLabel("家庭与成就") }

        item {
            SettingsCard("家长中心") {
                Text(
                    "查看孩子的学习报告、各科进度、正确率、打卡与错题统计，也可以清空错题本、修改家长密码。默认密码 1234。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showParent = true },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开家长中心")
                }
            }
        }

        item {
            SettingsCard("我的成就（星星积分与徽章）") {
                CapRow("星星积分", "${state.stars} 颗")
                Text(
                    "打卡 +3、标记已学 +2、答对一题 +5",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.badges().forEach { b ->
                        Surface(
                            shape = CircleShape,
                            color = if (b.unlocked) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (b.unlocked) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Text(
                                if (b.unlocked) "★ ${b.title}" else "☆ ${b.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item { SettingsSectionLabel("通知与智能") }

        item {
            SettingsCard("通知 · Live Updates + 小米超级岛") {
                Text(
                    "本机：Android ${Build.VERSION.RELEASE} · API $sdk\n" + when {
                        sdk >= 37 -> "支持分段进度 + 语义颜色"
                        sdk >= 36 -> "支持 Live Updates 分段进度"
                        else -> "低于 Android 16：自动降级为普通进度通知"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CapRow("小米超级岛", island.describe())
                Text(
                    "说明：Android 16 的语义颜色是系统给进度分段标「安全=绿 / 注意=橙 / 危险=红 / 信息=蓝」的含义色；" +
                        "超级岛走的是小米自己的 miui.focus.param 通道，第三方应用需在澎湃 OS 后台开通焦点通知权限后才能上岛，未开通时仍显示普通进度通知。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (notifGranted) {
                                NotificationHelper.postStudyUpdate(context, state.streak, state.doneTasks, 5)
                            } else {
                                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("发送打卡通知")
                    }
                    FilledTonalButton(
                        onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (notifGranted) "已授权" else "申请权限")
                    }
                }
            }
        }

        item {
            SettingsCard("小豆 · 系统能力") {
                Text(
                    "小窗模式（画中画）：把小豆缩小悬浮在其他应用之上（Android 8.0+）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onRequestPip,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("进入小窗模式")
                }
            }
        }

        item {
            SettingsCard("AI 接入（真实大模型 · 可选）") {
                Text(
                    "不填也能用：复习页和小豆继续用本机分析。选好服务商并填 API Key、模型名后，复习页的「AI 复习分析」和小豆对话会真正联网调用大模型；请求时会把当前年级、各科错题数/正确率、已学单元和错题本摘要发给该服务商。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AiProviders.list.forEachIndexed { i, p ->
                        FilterChip(
                            selected = state.aiProvider == i,
                            onClick = { state.updateAiProvider(i) },
                            label = { Text(p.name) },
                            shape = MaterialTheme.shapes.small
                        )
                    }
                }
                Text(
                    "说明：${AiProviders.list[state.aiProvider].note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.aiBaseUrl,
                    onValueChange = { state.updateAiBaseUrl(it) },
                    label = { Text("接口地址 Base URL") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.aiModel,
                    onValueChange = { state.updateAiModel(it) },
                    label = { Text("模型名 / Model ID") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.aiApiKey,
                    onValueChange = { state.updateAiApiKey(it) },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                CapRow(
                    "当前状态",
                    if (state.aiReady) "已配置：${state.aiProviderName} · ${state.aiModel}（复习页与小豆将联网调用）"
                    else "未配置（使用本机分析，不需要网络）"
                )
                Text(
                    "API Key 只保存在这台手机本机 App 私有存储中，仅用于直接请求你选择的服务商；不会发给我或任何第三方。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsCard("系统能力检测") {
                CapRow("Android 版本", "${Build.VERSION.RELEASE} · API $sdk")
                CapRow("动态取色 Material You", if (dynamicOk) "可用（Android 12+）" else "不可用")
                CapRow("M3 Expressive 动效", if (state.expressive) "已开启" else "已关闭（标准 M3）")
                CapRow("Live Updates 分段进度", if (liveOk) "可用（Android 16+）" else "需 Android 16+")
                CapRow("语义颜色 Semantic Color", if (semanticOk) "可用（Android 17+）" else "需 Android 17+")
                CapRow("通知权限", if (notifGranted) "已授权" else "未授权")
                CapRow("预测性返回", if (sdk >= 33) "可用（Android 13+）" else "需 Android 13+")
            }
        }

        item { SettingsSectionLabel("关于与更新") }

        item {
            SettingsCard("更新内容（v1.8.6 最新）") {
                Text(
                    "当前版本 1.8.6。每次发布新版本都会重新编译安装包，直接把 APK 发给你，手机上覆盖安装即可升级，学习进度和聊天记录都会保留。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ChangelogRow(
                    "v1.8.6",
                    "① 全 App 所有开关键统一：新增 AppSwitch，苹果风下设置页里的动态取色、Expressive 动效、触感反馈、界面风格等全部开关都换成青音源码里的 GlassSwitch（液态玻璃滑轨 + 拖动折射回弹），谷歌风仍是原生 M3 Switch。② 设置页重新分区：学习与外观 / 家庭与成就 / 通知与智能 / 关于与更新，四组标题把原来一长串卡片分清楚。③ 复习页瘦身：原来夹在复习页中间的分科小测整块拆出去，做成独立的「随堂小测」页（从复习页一个入口点进去，顶部有返回，科目标签、换一批题、答题解析都在小测页里），复习页现在只剩今日任务、小豆 AI 分析和错题本。"
                )
                ChangelogRow(
                    "v1.8.5",
                    "① 修复深色模式下文字发黑看不清的问题：页面 Scaffold 之前把容器设为透明却没给内容色，导致没单独指定颜色的标题、卡片文字全部退回纯黑；现在统一提供 onSurface 内容色，首页大标题也显式跟随主题色，深色下为亮白文字，且背景/玻璃卡片/文字明暗严格统一（由主题直接把深色状态下发给玻璃层，不再靠亮度猜测）。② 设置页「界面风格」改成开关：苹果风用青音 Liquid Glass 源码里的 GlassSwitch（玻璃滑轨，按压/拖动时折射壁纸并弹簧回弹），关闭则由普通 M3 开关切回谷歌风。"
                )
                ChangelogRow(
                    "v1.8.4",
                    "苹果风性能优化，解决滚动卡顿：① 壁纸改为只渲染一次的离屏位图缓存，所有玻璃卡片和玻璃按钮的折射背景直接采样位图，不再每一帧重复创建渐变/光斑对象重画整张壁纸；② 玻璃组件坐标改为只在绘制阶段读取，滚动时不再触发整块组件重组，只做必要的局部重绘。"
                )
                ChangelogRow(
                    "v1.8.3",
                    "修复苹果风下 SquishButton 强制撑满宽度导致首页排版错乱的问题：「复习小测」卡片的玻璃按钮不再把说明文字挤成竖排，改回按文字自适应宽度的胶囊；「快捷开始」三枚玻璃胶囊按钮收紧内边距、字号适配，文字不再被截断成单字；其余弹窗/卡片里的玻璃按钮同样恢复按内容自适应宽度。"
                )
                ChangelogRow(
                    "v1.8.2",
                    "首页整体玻璃化（苹果风）：① Hero 连续打卡卡、今日任务/已学单元两张 Bento 卡、复习小测卡全部换成自研液态玻璃大镜片底板——按组件真实屏幕坐标把背后壁纸放大 1.12 倍重新绘制（厚玻璃放大折射），叠加冷白磨砂渐变、沿圆角的镜面描边和顶部斜向反光，滚动时透出的背景跟着移动；② 语文/数学/英语三张科目卡换成青音 GlassButton 玻璃卡片，按压时镜片实时折射拉伸背景；③ 「快捷开始」三枚按钮换成独立液态玻璃胶囊。谷歌风完全保持原样。"
                )
                ChangelogRow(
                    "v1.8.1",
                    "苹果风接入真实背景折射：给底栏 GlassTabs 和所有 GlassButton 传入青音的 backdrop 回调——按组件在屏幕里的真实像素坐标，用 Android Canvas 画出与页面壁纸完全一致的冷白渐变与光斑；Android 13+ 由 AGSL 着色器（GlassShader）实时采样、模糊、折射这层真实背景，Android 8–12 走 Canvas 网格折射，按压时镜片里的背景会被真正推开、拉长、放大，不再是只靠玻璃自身高光。壁纸改为静态（与折射采样保持严格对齐，同时更省电）。"
                )
                ChangelogRow(
                    "v1.8.0",
                    "设置新增「界面风格：谷歌风 / 苹果风」两种选项，随时切换立即生效。苹果风接入开源项目 Qyin Liquid Glass 2.0（青音，MIT 许可）的 Jetpack Compose 组件：① 底栏换成 GlassTabs —— 真实玻璃镜片、手指按住可左右拖动切换、松手按速度回弹、连续切换不打断；② 首页「立即打卡」换成 GlassButton（按压镜片折射拉伸 + 高光扫过 + 松手回弹），复习/学习/设置里的 SquishButton 也自动切换成 GlassButton；③ 全 App 换成冷白半透明玻璃色板 + 冷白玻璃壁纸（缓慢漂移的蓝/青/紫光斑），卡片半透明磨砂感；④ 保留深浅色切换，苹果风下固定用冷白玻璃配色，不跟壁纸动态取色。谷歌风仍是原来的 Material 3 Expressive，不受影响。"
                )
                ChangelogRow(
                    "v1.7.0",
                    "接入真实 AI（OpenAI 兼容接口，可选）：设置页新增「AI 接入」——内置 豆包·火山方舟 / DeepSeek / 通义千问 / Kimi / 智谱 GLM / 自定义 六种服务商预设，可改接口地址、模型名、API Key（密码隐藏显示）。配置后：① 复习页「小豆 AI 分析」会真正联网请求大模型，把当前年级、各科错题数与正确率、已学单元、错题本摘要发给模型，显示大模型给出的结论 + 3 条编号建议，可点「重新分析」刷新；接口出错时自动保留本机分析兜底。② 小豆对话改成真正的大模型对话，带上最近 8 条对话与学习数据，失败自动退回本机小豆规则回答。不配置时一切照旧用本机分析，不需要网络。新增 INTERNET 权限；只使用系统自带 HttpURLConnection，不新增第三方库。"
                )
                ChangelogRow(
                    "v1.6.0",
                    "复习页换成「小豆 AI 复习分析」：不再给固定复习方法卡片，而是读取 App 里真实产生的学习数据——错题本各科错题数、分科答题数与正确率、各科已学单元数、今日复习进度——给语文 / 数学 / 英语打分排序，自动生成「今天先补哪科 + 三步该做什么」；每一步都能直接点：看该科错题、做该科小测、做全科混合小测、或跳到学习页学下一个没学的单元。卡片下方可展开「三科诊断数据」查看判断依据（本机计算，不上传）。小豆对话也接入同一套分析：问「下一步复习什么」「数学哪里弱」会按真实数据回答。新增分科答题与正确率统计（覆盖安装后从新版本开始累计）。"
                )
                ChangelogRow(
                    "v1.5.0",
                    "复习页大改版：① 科目分段新增「全科」——语文、数学、英语三科题目混合随机出题，每题显示科目标签，适合六年级一轮全科复习；② 新增「今日复习任务」卡：完成 3 道复习小测 + 在错题本重做对 1 道错题，按天自动统计并显示波浪进度条，重做对错题会自动完成首页今日任务里的「错题复习」；③ 错题本新增「重做这道」——点开弹窗重新作答，答对自动移出错题本并计入任务；④ 错题本支持按 全部 / 语文 / 数学 / 英语 筛选；⑤ 小测新增「换一批题」重新打乱顺序，单科与全科都会显示题号进度；人教版数学没有小测题时会提示切到冀教版。"
                )
                ChangelogRow(
                    "v1.4.0",
                    "接入原生 M3 Expressive 工程化组件：① 主题统一改走 M3ETheme —— 官方 MaterialTheme 4 参重载接入 MotionScheme（设置里的「M3 Expressive 动效」开关现在在 Expressive / Standard 两套官方弹簧方案之间切换，关闭时不再只是退回无动效主题），并通过 LocalRippleConfiguration 统一全 App 原生水波纹颜色为当前主题主色；Android 12+ 继续跟随壁纸动态取色。② 首页「立即打卡」换成 MorphPressButton：按下时用 androidx.graphics.shapes.Morph 把胶囊路径实时形变成 Cookie9Sided 九边饼干形（真正的路径级形状形变，不是换圆角），松手由主题 spatial 弹簧超调回弹，带原生 Ripple、独立焦点环、无障碍最小 48dp 热区与平台触感。③ 全 App 挤压按压反馈（底栏、教材卡、复习按钮等）改走 MaterialTheme.motionScheme 官方弹簧，不再写死 0.15s 时长，连按可中途打断重定向。"
                )
                ChangelogRow(
                    "v1.3.0",
                    "全新品牌「星芽学堂」：应用名、通知标题、关于页与图标全部换新——星夜靛紫渐变大色块 + 奶油白四角星芒 + 两片嫩芽，支持主题图标（Monochrome）。整套界面按 Material 3 Expressive 重构：更饱和的三角色大色块配色（主色 / 薄荷辅色 / 暖调第三色）、特粗紧排的 M3E 字体刻度、更大的圆角形状刻度；首页改成主色→第三色渐变的 Hero 大色块（带 MaterialShapes 的 Cookie9Sided 装饰形状与波浪进度环）、三张语文 / 数学 / 英语大色块科目卡、快捷开始换成 M3E ButtonGroup 连接按钮组；底栏选中指示器加宽并带图标弹性缩放。"
                )
                ChangelogRow(
                    "v1.2.8",
                    "修复「从单元详情返回学习列表时应用直接闪退」：详情页淡出动画期间仍会读取已重置的单元下标，越界导致崩溃；现在把单元下标作为切换动画的固定状态，返回时只播放收起动画、不再崩溃。另加了系统返回键逻辑：在非首页 Tab 按返回先回到首页，只有首页再按返回才退出应用。"
                )
                ChangelogRow(
                    "v1.2.7",
                    "修复「今天已打卡但进度环还是 0%」：从旧版本升级上来时，已打卡状态由旧键迁移，但新的今日任务列表里缺少「每日打卡」这一项，导致 0/5。现在启动时自动补上并写回，旧数据升级后立即显示 1/5（20%）。"
                )
                ChangelogRow(
                    "v1.2.6",
                    "首页退回 v1.2.4 之前的 Material You 版面：恢复连续打卡大卡 + 今日任务 / 已学单元两张色调统计卡 + 打卡按钮 + 教材 + 快捷开始 + 复习小测；移除打卡日历弹窗、首页任务清单和徽章墙。今日任务清单改为点「今日任务」卡片弹出；星星积分与徽章移到设置页「我的成就」卡片。"
                )
                ChangelogRow(
                    "v1.2.5",
                    "新增：错题本（自动收录错题、显示你的答案 / 正确答案 / 解析，可移除）；首页今日任务 5 项可勾选并与进度环联动；打卡日历 + 近 12 周打卡热力图（点连续打卡卡打开）；家长中心（默认密码 1234，可看学习报告、改密码、清空错题本）；英语单词与课文朗读（系统 TTS）；按压触感反馈开关；生字田字格（点生字卡打开）；数学算式竖式演示；星星积分与 6 个成就徽章。"
                )
                ChangelogRow(
                    "v1.2.4",
                    "底栏重做：外层 surfaceContainer 色调底 + M3 NavigationBar 同款「小长方形」选中指示器（圆角 16dp、宽 56dp 高 32dp、secondaryContainer 填色），选中时指示器从 40dp 弹性变宽到 56dp，图标文字颜色柔和过渡，仍保留挤压回弹；设置页新增完整更新日志，补齐 v1.1.0 以来的所有版本更新内容。"
                )
                ChangelogRow(
                    "v1.2.3",
                    "按压改成「挤压」物理反馈：按下横向压到 0.93、纵向压到 0.87，松手低阻尼弹簧过冲回弹；接入 MotionScheme.expressive()、圆形/线性波浪进度指示器；背景硬边色块改为柔化径向渐变、去掉常转加载圈与 💡 emoji、统一圆角与底栏字号。"
                )
                ChangelogRow(
                    "v1.2.2",
                    "修复底栏只剩「首页」的问题：改为自绘五项等宽悬浮胶囊底栏，首页 / 学习 / 复习 / 小豆 / 设置全部恢复。"
                )
                ChangelogRow(
                    "v1.2.1",
                    "底栏改成不贴屏幕底边的悬浮大胶囊；接入小米超级岛焦点通知参数（miui.focus.param / 大岛小岛 / ticker / AOD）与三项检测；设置页可查看超级岛协议与权限状态。"
                )
                ChangelogRow(
                    "v1.2.0",
                    "补齐 1–6 年级全册教材：语文 94 单元、数学冀教 70 + 人教 79 单元、英语 54 单元（含课文、单词、小测）；首页 / 学习 / 复习右上角可切换年级，进度按年级、科目、数学版本分别记录；按 M3 Expressive 演示片重做界面。"
                )
                ChangelogRow(
                    "v1.1.0",
                    "接入 Material 3 Expressive：MaterialExpressiveTheme、大色块漂浮背景、Bento 彩色卡片、按压弹性、大圆角形状刻度；系统能力检测与特性清单收进设置页；打开预测性返回。"
                )
                ChangelogRow(
                    "v1.0.0",
                    "首个安卓版：Kotlin + Jetpack Compose，五个页面（首页 / 学习 / 复习 / 小豆 / 设置）、Material You 动态取色、主题模式与种子色、小豆本地问答、连续打卡与学习通知、画中画小窗。"
                )
            }
        }

        item {
            SettingsCard("关于 · Material 3 特性清单") {
                Text(
                    "星芽学堂（原 English Star）· 1.8.6\nJetpack Compose · Material 3 1.5.0 · Qyin Liquid Glass 2.0 · compileSdk 37",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FeatureRow("1–6 年级全册教材", "已接入：1–6 年级语文 / 数学（冀教+人教）/ 英语全部单元，右上角可随时切换年级")
                FeatureRow("M3 Expressive 主题", "已接入：M3ETheme（MaterialTheme + 可切换 MotionScheme.expressive()/standard()）+ LocalRippleConfiguration 原生波纹 + 渐变柔化漂浮背景")
                FeatureRow("形状形变按钮 MorphPressButton", "已接入：MaterialShapes Path Morph + spatial 弹簧 + 原生 Ripple + 独立焦点环（首页「立即打卡」）")
                FeatureRow("小豆 AI 复习分析", "已接入：本机规则分析错题数 / 分科正确率 / 已学单元 / 今日复习进度，输出三科优先级与三步可执行计划（不上传数据）")
                FeatureRow("真实 AI 接入（可选）", "已接入：OpenAI 兼容接口（火山方舟 / DeepSeek / 通义千问 / Kimi / 智谱 / 自定义），在设置页填 API Key 后复习页与小豆真正联网调用大模型")
                FeatureRow("苹果液态玻璃风（可选）", "已接入：Qyin Liquid Glass 2.0（青音，MIT）GlassTabs 底栏 + GlassButton 按钮 + 冷白玻璃色板与壁纸，设置里与谷歌风一键切换")
                FeatureRow("悬浮胶囊底栏（Material You 选中指示器）", "已接入：surfaceContainer 色调底 + 圆角小长方形选中指示器，选中时指示器弹性拉宽")
                FeatureRow("挤压弹性按压", "已接入：按下压扁（横向 0.93 / 纵向 0.87），全部走主题 MotionScheme 官方弹簧，松手超调回弹")
                FeatureRow("波浪进度指示器 WavyProgressIndicator", "已接入：首页圆形波浪进度环、学习页线性波浪进度条")
                FeatureRow("Material You 动态取色", "已接入：Android 12+ 跟随壁纸，低版本用种子色")
                FeatureRow("Edge-to-Edge 全面屏", "已接入：Android 15+ 强制规范")
                FeatureRow("预测性返回 Predictive Back", "已接入：Android 13+ 侧滑返回跟随手势")
                FeatureRow("自适应布局", "已接入：手机底栏，宽屏自动切侧边导航栏")
                FeatureRow("Live Updates 实时进度", "已接入：Android 16+ 分段进度，低版本自动降级")
                FeatureRow("语义颜色 Semantic Color", "已接入：Android 17+ 进度分段标记安全语义")
                FeatureRow("画中画 PiP 小窗", "已接入：小豆可进入 16:9 悬浮小窗")
                FeatureRow("应用气泡 / 联系人选择器 / 取色器", "Android 17 新 API，当前 SDK 无对应类，已列入后续迭代")
            }
        }
    }

    if (showParent) {
        ParentCenterDialog(state) { showParent = false }
    }
}

/** 家长中心：PIN 校验后查看学习报告、改密码、清空错题本 */
@Composable
private fun ParentCenterDialog(state: AppState, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var verified by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinMsg by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "家长中心",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!verified) {
                    Text(
                        "请输入 4 位家长密码（默认 1234）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                        label = { Text("家长密码") },
                        singleLine = true,
                        isError = error.isNotBlank(),
                        supportingText = if (error.isNotBlank()) { { Text(error) } } else null,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("取消")
                        }
                        Button(
                            onClick = {
                                if (state.verifyParentPin(pin)) {
                                    verified = true
                                    error = ""
                                } else {
                                    error = "密码不对，请再试一次"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("进入")
                        }
                    }
                } else {
                    val today = LocalDate.now()
                    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                    val weekCheckins = state.checkinDays.count {
                        val d = runCatching { LocalDate.parse(it) }.getOrNull()
                        d != null && !d.isBefore(monday) && !d.isAfter(today)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CapRow("连续打卡", "${state.streak} 天")
                        CapRow("本周打卡", "$weekCheckins 天")
                        CapRow("累计打卡", "${state.checkinDays.size} 天")
                        CapRow("小测正确率", state.accuracyText())
                        CapRow("错题本", "${state.wrongCount} 道")
                        CapRow("星星积分", "${state.stars} 颗")
                        CapRow("已解锁徽章", "${state.badges().count { it.unlocked }}/${state.badges().size}")
                    }
                    Text("各科已学进度（当前 ${state.currentGrade().name}）", style = MaterialTheme.typography.titleSmall)
                    AppData.SUBJECT_NAMES.forEachIndexed { idx, name ->
                        val subj = state.subject(idx)
                        val done = subj.units.indices.count { state.isLearned(idx, it) }
                        CapRow(name, "$done / ${subj.units.size} 单元")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { state.clearWrong() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("清空错题本")
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("关闭")
                        }
                    }
                    Text("修改家长密码（4 位数字）", style = MaterialTheme.typography.titleSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { v -> newPin = v.filter { it.isDigit() }.take(4) },
                            label = { Text("新密码") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            pinMsg = if (state.updateParentPin(newPin)) {
                                newPin = ""
                                "家长密码已修改"
                            } else {
                                "请输入 4 位数字"
                            }
                        }) {
                            Text("保存")
                        }
                    }
                    if (pinMsg.isNotBlank()) {
                        Text(
                            pinMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleOptionCard(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
        contentColor = if (selected) cs.onPrimaryContainer else cs.onSurface,
        modifier = modifier.border(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant,
            shape = MaterialTheme.shapes.extraLarge
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = (if (selected) cs.onPrimaryContainer else cs.onSurface).copy(alpha = 0.8f)
            )
            Text(
                if (selected) "✓ 当前使用" else "点击切换",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) cs.primary else cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChangelogRow(version: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            version,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CapRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun FeatureRow(name: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall)
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
