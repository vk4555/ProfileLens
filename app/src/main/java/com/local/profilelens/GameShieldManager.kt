package com.local.profilelens

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import android.widget.Toast
import rikka.shizuku.Shizuku

object GameShieldManager {
    private const val PREF = "rog_shield_prefs"
    private const val KEY_MODE = "power_mode"
    private const val KEY_NOTIF_BLOCK = "notif_block"
    private const val KEY_CALL_BLOCK = "call_block"

    fun getMode(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_MODE, "NORMAL") ?: "NORMAL"

    fun isNotifBlocked(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_NOTIF_BLOCK, false)

    fun isCallBlocked(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_CALL_BLOCK, false)

    fun setNotifBlock(ctx: Context, block: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_NOTIF_BLOCK, block).apply()
        applyDndState(ctx)
    }

    fun setCallBlock(ctx: Context, block: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_CALL_BLOCK, block).apply()
        applyDndState(ctx)
    }

    fun applyDndState(ctx: Context) {
        val blockNotif = isNotifBlocked(ctx)
        val blockCall = isCallBlocked(ctx)
        val headsUp = if (blockNotif) 0 else 1
        val dndCmd = when {
            blockCall -> "cmd notification set_dnd alarms"
            blockNotif -> "cmd notification set_dnd priority"
            else -> "cmd notification set_dnd off"
        }
        runPrivileged("settings put global heads_up_notifications_enabled $headsUp; $dndCmd")

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            if (blockNotif || blockCall) {
                Toast.makeText(ctx, "Allow Do Not Disturb access for ROG HUB", Toast.LENGTH_LONG).show()
                try {
                    ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Throwable) {}
            }
            return
        }
        try {
            val filter = when {
                blockCall -> NotificationManager.INTERRUPTION_FILTER_ALARMS
                blockNotif -> NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else -> NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
        } catch (_: Throwable) {}
    }
    fun killBackgroundApps(ctx: Context, silent: Boolean = false): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val beforeMem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }.availMem
        val pm = ctx.packageManager
        val safePkgs = setOf(
            ctx.packageName,
            "moe.shizuku.privileged.api",
            "com.termux",
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.pubg.imobile",
            "com.tencent.ig",
            "com.android.systemui"
        )
        var killed = 0
        val forceCmds = StringBuilder("am kill-all; pm trim-caches 512M; ")
        for (app in pm.getInstalledApplications(0)) {
            val pkg = app.packageName
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (!isSystem && pkg !in safePkgs) {
                try {
                    am?.killBackgroundProcesses(pkg)
                    killed++
                    if (killed <= 25) forceCmds.append("am force-stop ").append(pkg).append("; ")
                } catch (_: Throwable) {}
            }
        }
        runPrivileged(forceCmds.toString())
        System.gc()
        val afterMem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }.availMem
        val freedMb = ((afterMem - beforeMem) / (1024L * 1024L)).coerceAtLeast(0L)
        val summary = "Killed $killed bg apps • Free RAM: ${afterMem / (1024L * 1024L)}MB (+${freedMb}MB)"
        if (!silent) Toast.makeText(ctx, summary, Toast.LENGTH_LONG).show()
        return summary
    }

    fun applyPowerMode(ctx: Context, mode: String): String {
        val m = mode.uppercase()
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_MODE, m).apply()
        return when (m) {
            "PRO" -> {
                ThermalGuard.set120HzTarget(ctx, false)
                runPrivileged(
                    "settings put system peak_refresh_rate 90.0; " +
                    "settings put system min_refresh_rate 90.0; " +
                    "settings put global window_animation_scale 0.5; " +
                    "settings put global transition_animation_scale 0.5; " +
                    "settings put global animator_duration_scale 0.5; " +
                    "cmd power set-fixed-performance-mode-enabled false"
                )
                setNotifBlock(ctx, true)
                val ramInfo = killBackgroundApps(ctx, silent = true)
                "PRO MODE: 90Hz Smooth + Notif Block • $ramInfo"
            }
            "MONSTER" -> {
                ThermalGuard.set120HzTarget(ctx, true)
                runPrivileged(
                    "settings put system peak_refresh_rate 120.0; " +
                    "settings put system min_refresh_rate 120.0; " +
                    "settings put global window_animation_scale 0.0; " +
                    "settings put global transition_animation_scale 0.0; " +
                    "settings put global animator_duration_scale 0.0; " +
                    "cmd power set-fixed-performance-mode-enabled true"
                )
                setNotifBlock(ctx, true)
                setCallBlock(ctx, true)
                val ramInfo = killBackgroundApps(ctx, silent = true)
                "MONSTER MODE: 120Hz + Auto-Cool + DND • $ramInfo"
            }
            else -> {
                ThermalGuard.set120HzTarget(ctx, false)
                runPrivileged(
                    "settings put system peak_refresh_rate 90.0; " +
                    "settings put system min_refresh_rate 60.0; " +
                    "settings put global window_animation_scale 1.0; " +
                    "settings put global transition_animation_scale 1.0; " +
                    "settings put global animator_duration_scale 1.0; " +
                    "cmd power set-fixed-performance-mode-enabled false"
                )
                setNotifBlock(ctx, false)
                setCallBlock(ctx, false)
                "NORMAL MODE: Balanced Battery & Thermals"
            }
        }
    }

    private fun runPrivileged(cmd: String) {
        try {
            if (Shizuku.pingBinder()) {
                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
                )
                method.isAccessible = true
                (method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process).waitFor()
                return
            }
        } catch (_: Throwable) {}
        try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)).waitFor()
        } catch (_: Throwable) {}
    }
}
