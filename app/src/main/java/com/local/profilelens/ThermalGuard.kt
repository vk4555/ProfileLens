package com.local.profilelens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import rikka.shizuku.Shizuku

object ThermalGuard {
    private const val PREF = "rog_thermal_prefs"
    private const val KEY_TARGET_120 = "target_120hz_active"
    private var lastWarnMs = 0L
    private var isThrottledTo90 = false
    private var appCtx: Context? = null
    private val handler = Handler(Looper.getMainLooper())

    private val monitorTask = object : Runnable {
        override fun run() {
            val ctx = appCtx ?: return
            if (isTarget120Hz(ctx)) {
                evaluateThermalRule(ctx)
                handler.postDelayed(this, 15_000L)
            }
        }
    }

    fun getBatteryTempC(ctx: Context): Float {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    }

    fun isLowRamDevice(ctx: Context): Boolean {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return info.totalMem <= 4_800_000_000L
    }

    fun isTarget120Hz(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(KEY_TARGET_120, false)

    fun set120HzTarget(ctx: Context, enabled: Boolean) {
        val app = ctx.applicationContext
        appCtx = app
        app.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(KEY_TARGET_120, enabled).apply()
        isThrottledTo90 = false
        handler.removeCallbacks(monitorTask)
        if (enabled) {
            handler.postDelayed(monitorTask, 15_000L)
            evaluateThermalRule(app)
        }
    }

    fun checkAndCool(ctx: Context) {
        appCtx = ctx.applicationContext
        if (isLowRamDevice(ctx)) System.gc()
        if (isTarget120Hz(ctx)) {
            handler.removeCallbacks(monitorTask)
            handler.post(monitorTask)
        }
        val temp = getBatteryTempC(ctx)
        if (temp >= 40.0f && System.currentTimeMillis() - lastWarnMs > 120_000L) {
            lastWarnMs = System.currentTimeMillis()
            Toast.makeText(ctx, "Auto-Cool (${temp}°C): 90Hz Thermal Guard Active", Toast.LENGTH_LONG).show()
        }
    }

    fun evaluateThermalRule(ctx: Context) {
        if (!isTarget120Hz(ctx)) return
        val temp = getBatteryTempC(ctx)
        if (temp >= 40.0f && !isThrottledTo90) {
            isThrottledTo90 = true
            applyHz(ctx, 90)
            Toast.makeText(ctx, "Auto-Cool (${temp}°C): 120Hz → 90Hz to prevent lag", Toast.LENGTH_LONG).show()
        } else if (temp <= 37.5f && isThrottledTo90) {
            isThrottledTo90 = false
            applyHz(ctx, 120)
            Toast.makeText(ctx, "Cooled (${temp}°C): 120Hz restored", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyHz(ctx: Context, hz: Int) {
        try {
            if (Settings.System.canWrite(ctx)) {
                Settings.System.putFloat(ctx.contentResolver, "peak_refresh_rate", hz.toFloat())
                Settings.System.putFloat(ctx.contentResolver, "min_refresh_rate", hz.toFloat())
            }
        } catch (_: Throwable) {}
        val cmd = "settings put system peak_refresh_rate $hz.0; settings put system min_refresh_rate $hz.0; settings put secure user_refresh_rate $hz"
        try {
            if (Shizuku.pingBinder()) {
                val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
                m.isAccessible = true
                (m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process).waitFor()
                return
            }
        } catch (_: Throwable) {}
        try { Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)).waitFor() } catch (_: Throwable) {}
    }
}
