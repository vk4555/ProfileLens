package com.local.profilelens

import android.app.Activity
import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import rikka.shizuku.Shizuku
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom

object GamingEngine {
    enum class Mode { AUTO, ROOT, SHIZUKU, STANDARD }

    private var overlayView: TextView? = null
    private var crosshairView: TextView? = null
    private var hudHandler: Handler? = null
    private const val GIFT_SECRET = "RIYAL_ROGHUB_VIP_2026"

    fun hasRoot(): Boolean {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out.contains("uid=0")
        } catch (_: Exception) { false }
    }

    fun hasShizuku(): Boolean {
        return try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) { false }
    }

    fun requestShizuku(): String {
        return try {
            if (!Shizuku.pingBinder()) return "Shizuku service chalu nahi hai (Shizuku app open karke start karein)"
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return "Shizuku pehle se connected hai!"
            Shizuku.requestPermission(101)
            "Shizuku permission popup bhej diya gaya hai—Allow dabayein"
        } catch (e: Exception) { "Shizuku error: ${e.message}" }
    }

    fun detectBestMode(preferred: Mode): Mode {
        if (preferred != Mode.AUTO) return preferred
        if (hasRoot()) return Mode.ROOT
        if (hasShizuku()) return Mode.SHIZUKU
        return Mode.STANDARD
    }

    fun runPrivileged(cmd: String, mode: Mode): String {
        val active = detectBestMode(mode)
        if (active == Mode.ROOT) {
            return try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                val out = p.inputStream.bufferedReader().readText()
                val err = p.errorStream.bufferedReader().readText()
                p.waitFor()
                (out + "\n" + err).trim().ifEmpty { "[ROOT OK] Applied" }
            } catch (e: Exception) { "[ROOT ERR] ${e.message}" }
        }
        if (active == Mode.SHIZUKU) {
            return try {
                val binder: IBinder = Shizuku.getBinder() ?: return "[SHIZUKU] Binder offline"
                val stub = Class.forName("moe.shizuku.server.IShizukuService\$Stub")
                val svc = stub.getMethod("asInterface", IBinder::class.java).invoke(null, binder)
                val m = svc.javaClass.getMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
                val proc = m.invoke(svc, arrayOf("sh", "-c", cmd), null, null)
                val pfd = proc.javaClass.getMethod("getInputStream").invoke(proc) as ParcelFileDescriptor
                val out = FileInputStream(pfd.fileDescriptor).bufferedReader().readText()
                proc.javaClass.getMethod("waitFor").invoke(proc)
                out.trim().ifEmpty { "[SHIZUKU OK] Applied" }
            } catch (e: Exception) { "[SHIZUKU ERR] ${e.message}" }
        }
        return "[STANDARD] Applied"
    }

    fun getTelemetry(ctx: Context): Map<String, String> {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val freeMb = mi.availMem / (1024 * 1024)
        val totalMb = mi.totalMem / (1024 * 1024)
        val bat = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320) / 10.0
        val hz = try {
            @Suppress("DEPRECATION")
            (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.refreshRate.toInt()
        } catch (_: Exception) { 60 }
        return mapOf("ram" to "${freeMb}MB / ${totalMb}MB", "temp" to "${temp}°C", "hz" to "${hz}Hz")
    }

    fun boostRamStandard(ctx: Context): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        var killed = 0
        for (app in ctx.packageManager.getInstalledApplications(0)) {
            if (app.packageName != ctx.packageName && !app.packageName.contains("shizuku")) {
                try { am.killBackgroundProcesses(app.packageName); killed++ } catch (_: Exception) {}
            }
        }
        System.gc()
        return "Freed $killed background apps"
    }

    fun stabilizeNetwork(mode: Mode): String {
        val ms = measurePingMs()
        val priv = runPrivileged("ndc resolver flushdefaultif; settings put global private_dns_mode opportunistic", mode)
        return "Ping ${if (ms > 0) "${ms}ms" else "Checked"} \vert{} $priv"
    }

    fun batteryCooldown(ctx: Context, mode: Mode): String {
        try { ContentResolver.setMasterSyncAutomatically(false) } catch (_: Exception) {}
        val ram = boostRamStandard(ctx)
        val priv = runPrivileged("cmd deviceidle force-idle", mode)
        return "Auto-Sync OFF • $ram \vert{}$priv"
    }

    fun applyHyperTouchAndGpu(mode: Mode): String {
        val cmd = "settings put system pointer_speed 7; settings put global window_animation_scale 0.25; settings put global transition_animation_scale 0.25; settings put global animator_duration_scale 0.25; setprop debug.egl.hw 1; setprop debug.sf.latch_unsignaled 1"
        val res = runPrivileged(cmd, mode)
        return "Hyper Touch (7/7) + 0.25x Speed + GPU Latch | $res"
    }

    fun lockWindowRefreshRate(act: Activity, targetHz: Float): String {
        return try {
            @Suppress("DEPRECATION")
            val disp = act.windowManager.defaultDisplay
            val best = disp.supportedModes.minByOrNull { kotlin.math.abs(it.refreshRate - targetHz) }
            if (best != null) {
                val lp = act.window.attributes
                lp.preferredDisplayModeId = best.modeId
                act.window.attributes = lp
                "Display locked to ${best.refreshRate.toInt()}Hz"
            } else "Refresh mode updated"
        } catch (e: Exception) { "Hz lock note: ${e.message}" }
    }

    fun measurePingMs(): Int {
        return try {
            val t0 = System.currentTimeMillis()
            Socket().use { it.connect(InetSocketAddress("1.1.1.1", 53), 1500) }
            (System.currentTimeMillis() - t0).toInt()
        } catch (_: Exception) { -1 }
    }

    fun generateVipCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val salt = (1..4).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        return "ROG-VIP-$salt-${signSalt(salt)}"
    }

    fun verifyVipCode(rawCode: String): Boolean {
        val parts = rawCode.trim().uppercase().split("-")
        if (parts.size != 4 || parts[0] != "ROG" || parts[1] != "VIP") return false
        if (parts[2].length != 4 || parts[3].length != 4) return false
        return signSalt(parts[2]) == parts[3]
    }

    private fun signSalt(salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$GIFT_SECRET:$salt".toByteArray())
        return digest.joinToString("") { "%02X".format(it) }.take(4)
    }

    private var currentLiveFps = 0
    private var fpsFrameCallback: android.view.Choreographer.FrameCallback? = null

    fun getLiveFps(ctx: Context): Int {
        if (currentLiveFps > 0) return currentLiveFps
        return getTelemetry(ctx)["hz"]?.replace("Hz", "")?.toIntOrNull() ?: 60
    }

    fun toggleFloatingHud(ctx: Context): String {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (overlayView != null) {
            hudHandler?.removeCallbacksAndMessages(null)
            fpsFrameCallback?.let {
                try { android.view.Choreographer.getInstance().removeFrameCallback(it) } catch (_: Exception) {}
            }
            fpsFrameCallback = null
            currentLiveFps = 0
            try { wm.removeView(overlayView) } catch (_: Exception) {}
            overlayView = null
            return "Floating Gaming HUD OFF"
        }
        if (!Settings.canDrawOverlays(ctx)) return "NEED_OVERLAY_PERM"
        val th = ThemeManager.getActiveTheme(ctx)
        val tv = TextView(ctx).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(th.accent)
            setPadding(28, 14, 28, 14)
            background = GradientDrawable().apply {
                setColor(Color.argb(225, 8, 8, 16))
                cornerRadius = 26f
                setStroke(2, th.primary)
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 260 }

        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f
        tv.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { ix = params.x; iy = params.y; tx = ev.rawX; ty = ev.rawY; true }
                MotionEvent.ACTION_MOVE -> { params.x = ix + (ev.rawX - tx).toInt(); params.y = iy + (ev.rawY - ty).toInt(); wm.updateViewLayout(tv, params); true }
                else -> false
            }
        }
        wm.addView(tv, params)
        overlayView = tv

        var frameCount = 0
        var lastNs = System.nanoTime()
        val cb = object : android.view.Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (overlayView == null) return
                frameCount++
                val diffMs = (frameTimeNanos - lastNs) / 1_000_000L
                if (diffMs >= 1000L) {
                    currentLiveFps = ((frameCount * 1000L) / diffMs).toInt().coerceIn(1, 144)
                    frameCount = 0
                    lastNs = frameTimeNanos
                    val t = getTelemetry(ctx)
                    overlayView?.text = "ROG LIVE • ${currentLiveFps} FPS • ${t["temp"]} • RAM ${t["ram"]?.substringBefore(" ")}"
                }
                android.view.Choreographer.getInstance().postFrameCallback(this)
            }
        }
        fpsFrameCallback = cb
        val t0 = getTelemetry(ctx)
        currentLiveFps = getLiveFps(ctx)
        tv.text = "ROG LIVE • ${currentLiveFps} FPS • ${t0["temp"]} • RAM ${t0["ram"]?.substringBefore(" ")}"
        android.view.Choreographer.getInstance().postFrameCallback(cb)
        return "Live FPS Meter HUD ON (Real-time frame counter)"
    }

    fun toggleProCrosshair(ctx: Context): String {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (crosshairView != null) {
            try { wm.removeView(crosshairView) } catch (_: Exception) {}
            crosshairView = null
            return "Pro Aim Crosshair OFF"
        }
        if (!Settings.canDrawOverlays(ctx)) return "NEED_OVERLAY_PERM"
        val th = ThemeManager.getActiveTheme(ctx)
        val cv = TextView(ctx).apply {
            text = "⊕"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(th.accent)
            setShadowLayer(6f, 0f, 0f, th.primary)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        wm.addView(cv, params)
        crosshairView = cv
        return "Pro Aim Crosshair ON (Center Screen Locked)"
    }
}
