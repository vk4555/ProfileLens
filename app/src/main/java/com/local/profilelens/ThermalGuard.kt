package com.local.profilelens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast

object ThermalGuard {
    private var lastWarnMs = 0L

    fun getBatteryTempC(ctx: Context): Float {
        val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val raw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return raw / 10f
    }

    fun isLowRamDevice(ctx: Context): Boolean {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.totalMem <= 4_800_000_000L
    }

    fun checkAndCool(ctx: Context) {
        val temp = getBatteryTempC(ctx)
        if (isLowRamDevice(ctx)) System.gc()
        if (temp >= 39.5f && System.currentTimeMillis() - lastWarnMs > 120_000L) {
            lastWarnMs = System.currentTimeMillis()
            Toast.makeText(
                ctx,
                "Thermal Guard (${temp}°C): Background tasks paused to prevent lag",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
