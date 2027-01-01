package com.englishstar.android

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import org.json.JSONObject

object NotificationHelper {
    const val CHANNEL_ID = "study_live"
    const val NOTIF_ID = 1001

    data class IslandStatus(
        val supported: Boolean,
        val protocolVersion: Int,
        val focusPermission: Boolean
    ) {
        fun describe(): String = when {
            !supported -> "当前系统不是澎湃 OS 3 / 不支持超级岛"
            focusPermission -> "已支持：超级岛协议 v$protocolVersion，焦点通知权限已开启"
            else -> "系统支持（协议 v$protocolVersion），但焦点通知权限未开启"
        }
    }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "学习进度（Live Updates）",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        channel.description = "打卡与今日学习进度的实时更新"
        nm.createNotificationChannel(channel)
    }

    fun hasPermission(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun queryIslandStatus(ctx: Context): IslandStatus {
        val proto = try {
            Settings.System.getInt(ctx.contentResolver, "notification_focus_protocol", 0)
        } catch (_: Throwable) {
            0
        }
        val supported = try {
            val c = Class.forName("android.os.SystemProperties")
            val m = c.getDeclaredMethod("getBoolean", String::class.java, Boolean::class.javaPrimitiveType)
            (m.invoke(null, "persist.sys.feature.island", false) as? Boolean) ?: false
        } catch (_: Throwable) {
            false
        }
        val focus = try {
            val uri = Uri.parse("content://miui.statusbar.notification.public")
            val extras = Bundle().apply { putString("package", ctx.packageName) }
            val b = ctx.contentResolver.call(uri, "canShowFocus", null, extras)
            b?.getBoolean("canShowFocus", false) ?: false
        } catch (_: Throwable) {
            false
        }
        return IslandStatus(supported || proto >= 3, proto, focus)
    }

    private fun buildIslandParam(streak: Int, done: Int, total: Int): String {
        val pic = JSONObject().put("type", 1).put("pic", "miui.focus.pic_star")
        val textInfo = JSONObject()
            .put("frontTitle", "今日学习")
            .put("title", "$done/$total")
            .put("content", "连续打卡 $streak 天")
            .put("useHighLight", false)
        val big = JSONObject()
            .put("imageTextInfoLeft", JSONObject().put("type", 1).put("picInfo", pic).put("textInfo", textInfo))
            .put("picInfo", pic)
        val island = JSONObject()
            .put("islandProperty", 1)
            .put("bigIslandArea", big)
            .put("smallIslandArea", JSONObject().put("picInfo", pic))
            .put("shareData", JSONObject().put("title", "星芽学堂 学习进度"))
        val v2 = JSONObject()
            .put("protocol", 1)
            .put("business", "study")
            .put("enableFloat", true)
            .put("updatable", true)
            .put("ticker", "今日任务 $done/$total")
            .put("tickerPic", "miui.focus.pic_star")
            .put("aodTitle", "今日任务 $done/$total")
            .put("aodPic", "miui.focus.pic_star")
            .put("param_island", island)
            .put(
                "baseInfo",
                JSONObject()
                    .put("title", "今日打卡")
                    .put("content", "今日任务 $done/$total · 连续打卡 $streak 天")
                    .put("colorTitle", "#006EFF")
                    .put("type", 2)
            )
            .put("extraInfo", JSONObject())
        return JSONObject().put("param_v2", v2).toString()
    }

    private fun attachIsland(ctx: Context, notification: Notification, streak: Int, done: Int, total: Int) {
        try {
            notification.extras.putString("miui.focus.param", buildIslandParam(streak, done, total))
            val pics = Bundle()
            pics.putParcelable("miui.focus.pic_star", Icon.createWithResource(ctx, R.drawable.ic_stat_star))
            notification.extras.putBundle("miui.focus.pics", pics)
        } catch (_: Throwable) {
            // 参数拼装失败不影响普通通知
        }
    }

    fun postStudyUpdate(ctx: Context, streak: Int, done: Int, total: Int) {
        if (!hasPermission(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val notification: Notification = if (Build.VERSION.SDK_INT >= 36) {
            val segments = (0 until total).map { i ->
                val seg = Notification.ProgressStyle.Segment(10)
                seg.setColor(if (i < done) 0xFF2E7D32.toInt() else 0xFF9E9E9E.toInt())
                if (Build.VERSION.SDK_INT >= 37) {
                    seg.setSemanticStyle(
                        if (i < done) Notification.SEMANTIC_STYLE_SAFE
                        else Notification.SEMANTIC_STYLE_UNSPECIFIED
                    )
                }
                seg
            }
            val points = listOf(
                Notification.ProgressStyle.Point(0).setColor(0xFF2E7D32.toInt()),
                Notification.ProgressStyle.Point(done).setColor(0xFFE65100.toInt())
            )
            val style = Notification.ProgressStyle()
                .setProgressSegments(segments)
                .setProgressPoints(points)
                .setProgress(done)
                .setStyledByProgress(true)

            val builder = Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_star)
                .setContentTitle("今日打卡 · 连续 $streak 天")
                .setContentText("今日任务 $done/$total")
                .setStyle(style)
                .setOngoing(true)
            if (Build.VERSION.SDK_INT >= 36) {
                builder.setRequestPromotedOngoing(true)
            }
            builder.build()
        } else {
            Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_star)
                .setContentTitle("今日打卡 · 连续 $streak 天")
                .setContentText("今日任务 $done/$total")
                .setProgress(total, done, false)
                .setOngoing(true)
                .build()
        }
        attachIsland(ctx, notification, streak, done, total)
        try {
            nm.notify(NOTIF_ID, notification)
        } catch (_: SecurityException) {
            // 权限被收回时忽略
        }
    }
}
