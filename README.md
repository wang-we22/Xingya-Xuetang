# 星芽学堂（Xingya Xuetang）

> 原 English Star · 面向 1–6 年级小学生的语数英自主学习安卓应用

一款为孩子和家长设计的「全科学习 + 复习 + 随堂小测 + 错题本 + 打卡」安卓 App，用 **Kotlin + Jetpack Compose** 编写，支持两种界面风格一键切换：**谷歌 Material 3 Expressive** 与 **苹果液态玻璃（Liquid Glass）**。

## ✨ 核心功能

- **语数英全科**：覆盖 1–6 年级语文、数学、英语的单元要点、课文、字词/单词卡、竖式计算演示。
- **教材与年级**：数学支持冀教版 / 人教版切换，年级 1–6 自由切换。
- **复习 + 随堂小测**：小豆 AI 根据答题、错题、打卡情况给出下一步复习建议；分科/全科小测单独成页，答错自动收进错题本。
- **错题本**：按科目筛选、重做错题。
- **今日任务 + 连续打卡**：每天可勾选任务、打卡，热力图与积分激励。
- **家长中心**：查看学习进度，支持单词朗读等辅助。
- **系统级体验**：动态取色（Material You）、Live Updates 通知、小米超级岛适配、按压触感反馈。

## 🎨 两种界面风格

| 风格 | 说明 |
|---|---|
| 谷歌 Material 3 Expressive | 大色块、形变动效、原生 M3 组件 |
| 苹果液态玻璃 | 基于开源项目 Qyin Liquid Glass 2.0（MIT），玻璃底栏 / 按钮 / 卡片 / 开关，真实背景折射 |

## 📸 界面预览（宣传效果图）

> 说明：以下为 AI 生成的宣传效果图，非真机截图；实际界面以安装包为准。

![宣传主图](screenshots/banner.png)

| 首页 | 复习小测 |
|---|---|
| ![首页](screenshots/home.png) | ![复习小测](screenshots/review.png) |

## 📥 下载安装

最新版：**v1.8.6**（versionCode 23）

- 在右侧 **Releases** 页面下载最新 APK。
- 手机直接安装；已装旧版的可覆盖安装，学习进度、错题本都会保留。
- 最低系统要求：Android 8.0（API 26）。部分特性（如 AGSL 玻璃折射）需 Android 13+，低版本自动回退。

## 🛠 技术栈

- Kotlin + Jetpack Compose
- Material 3 1.5.0（Expressive）
- Qyin Liquid Glass 2.0（MIT）
- minSdk 26 / targetSdk 37 / compileSdk 37

## 📄 许可

本项目采用 MIT 许可；所集成的 Qyin Liquid Glass 为 MIT 许可（详见其 LICENSE）。

## 🧭 更新日志（节选）

- **v1.8.6**：全 App 开关统一为液态玻璃开关；设置页分区；随堂小测独立成页。
- **v1.8.5**：修复深色模式文字发黑；界面风格开关接入青音 GlassSwitch。
- **v1.8.2**：首页整体玻璃化。
- **v1.8.0**：接入 Qyin Liquid Glass 2.0，支持谷歌 / 苹果风切换。
