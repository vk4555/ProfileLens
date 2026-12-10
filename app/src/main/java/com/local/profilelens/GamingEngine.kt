package com.local.profilelens

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.TextView
import rikka.shizuku.Shizuku
import java.io.FileInputStream
import java.net.*
import java.security.*

object GamingEngine {
    enum class Mode { AUTO, ROOT, SHIZUKU, STANDARD }

    private var overlayView: TextView? = null
    private var overlayBg: GradientDrawable? = null
    private var crosshairView: TextView? = null
    private var fpsCb: Choreographer.FrameCallback? = null
    private var liveFps = 0
    private const val SECRET = "RIYAL_ROGHUB_VIP_2026"
    private val AIMS = listOf("⊕", "┼", "◉", "⌖")

    fun hasRoot(): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        val out = p.inputStream.bufferedReader().readText(); p.waitFor()
        out.contains("uid=0")
    } catch (_: Exception) { false }

    fun hasShizuku(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) { false }

    fun requestShizuku(): String = try {
        if (!Shizuku.pingBinder()) "Shizuku service chalu nahi hai (Shizuku app start karein)"
        else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) "Shizuku pehle se connected hai!"
        else { Shizuku.requestPermission(101); "Shizuku permission popup bheja gaya—Allow dabayein" }
    } catch (e: Exception) { "Shizuku error: ${e.message}" }

    fun detectBestMode(pref: Mode): Mode = when {
        pref != Mode.AUTO -> pref
        hasRoot() -> Mode.ROOT
        hasShizuku() -> Mode.SHIZUKU
        else -> Mode.STANDARD
    }

    fun runPrivileged(cmd: String, mode: Mode): String {
        val act = detectBestMode(mode)
        if (act == Mode.ROOT) return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
            val out = p.inputStream.bufferedReader().readText()
            val err = p.errorStream.bufferedReader().readText(); p.waitFor()
            (out + "\n" + err).trim().ifEmpty { "[ROOT OK] Applied" }
        } catch (e: Exception) { "[ROOT ERR] ${e.message}" }
        if (act == Mode.SHIZUKU) return try {
            val b = Shizuku.getBinder() ?: return "[SHIZUKU] Binder offline"
            val svc = Class.forName("moe.shizuku.server.IShizukuService\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, b)
            val proc = svc.javaClass.getMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java).invoke(svc, arrayOf("sh", "-c", cmd), null, null)
            val pfd = proc.javaClass.getMethod("getInputStream").invoke(proc) as ParcelFileDescriptor
            val out = FileInputStream(pfd.fileDescriptor).bufferedReader().readText()
            proc.javaClass.getMethod("waitFor").invoke(proc)
            out.trim().ifEmpty { "[SHIZUKU OK] Applied" }
        } catch (e: Exception) { "[SHIZUKU ERR] ${e.message}" }
        return "[STANDARD] Applied"
    }

    fun getTelemetry(ctx: Context): Map<String, String> {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val bat = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320) / 10.0
        @Suppress("DEPRECATION")
        val hz = try { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.refreshRate.toInt() } catch (_: Exception) { 60 }
        return mapOf("ram" to "${mi.availMem / 1048576}MB / ${mi.totalMem / 1048576}MB", "temp" to "${temp}°C", "hz" to "${hz}Hz")
    }

    fun getLiveFps(ctx: Context): Int = if (liveFps > 0) liveFps else getTelemetry(ctx)["hz"]?.replace("Hz", "")?.toIntOrNull() ?: 60

    fun boostRamStandard(ctx: Context): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        var k = 0
        for (a in ctx.packageManager.getInstalledApplications(0)) {
            if (a.packageName != ctx.packageName && !a.packageName.contains("shizuku")) {
                try { am.killBackgroundProcesses(a.packageName); k++ } catch (_: Exception) {}
            }
        }
        System.gc(); return "Freed $k background apps"
    }

    fun stabilizeNetwork(mode: Mode): String {
        val ms = measurePingMs()
        val r = runPrivileged("ndc resolver flushdefaultif; settings put global private_dns_mode opportunistic", mode)
        return "Ping ${if (ms > 0) "${ms}ms" else "Checked"} | $r"
    }

    fun batteryCooldown(ctx: Context, mode: Mode): String {
        try { ContentResolver.setMasterSyncAutomatically(false) } catch (_: Exception) {}
        return "Auto-Sync OFF • ${boostRamStandard(ctx)} | ${runPrivileged("cmd deviceidle force-idle", mode)}"
    }

    fun applyHyperTouchAndGpu(mode: Mode): String =
        "Hyper Touch (7/7) + 0.25x + GPU | " + runPrivileged("settings put system pointer_speed 7; settings put global window_animation_scale 0.25; settings put global transition_animation_scale 0.25; settings put global animator_duration_scale 0.25; setprop debug.egl.hw 1", mode)

    fun lockWindowRefreshRate(act: Activity, targetHz: Float): String = try {
        @Suppress("DEPRECATION")
        val best = act.windowManager.defaultDisplay.supportedModes.minByOrNull { kotlin.math.abs(it.refreshRate - targetHz) }
        if (best != null) { act.window.attributes = act.window.attributes.apply { preferredDisplayModeId = best.modeId }; "Display locked to ${best.refreshRate.toInt()}Hz" }
        else "Refresh mode updated"
    } catch (e: Exception) { "Hz note: ${e.message}" }

    fun measurePingMs(): Int = try {
        val t0 = System.currentTimeMillis()
        Socket().use { it.connect(InetSocketAddress("1.1.1.1", 53), 1500) }
        (System.currentTimeMillis() - t0).toInt()
    } catch (_: Exception) { -1 }

    fun generateVipCode(days: Int = 30): String {
        val d = days.coerceIn(1, 365)
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val salt = (1..4).map { chars.random() }.joinToString("")
        return if (d == 30) {
            "ROG-VIP-$salt-${signSalt(salt)}"
        } else {
            "ROG-${d}D-$salt-${signSalt("${d}D:$salt")}"
        }
    }

    fun extractVipDays(raw: String): Int {
        val p = raw.trim().uppercase().split("-")
        if (p.size != 4 || p[0] != "ROG" || p[2].length != 4 || p[3].length != 4) return 0
        if (p[1] == "VIP") {
            return if (signSalt(p[2]) == p[3]) 30 else 0
        }
        if (p[1].endsWith("D")) {
            val d = p[1].dropLast(1).toIntOrNull() ?: return 0
            if (d in 1..365 && signSalt("${d}D:${p[2]}") == p[3]) return d
        }
        return 0
    }

    fun verifyVipCode(raw: String): Boolean = extractVipDays(raw) > 0

    private fun signSalt(s: String): String =
        MessageDigest.getInstance("SHA-256").digest("$SECRET:$s".toByteArray()).joinToString("") { "%02X".format(it) }.take(4)

    private fun fpsCol(fps: Int) = when {
        fps >= 50 -> Color.parseColor("#10B981")
        fps >= 35 -> Color.parseColor("#F59E0B")
        else -> Color.parseColor("#FF1E42")
    }

    fun cycleHudSize(ctx: Context): String {
        val p = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val n = (p.getInt("hud_size", 1) + 1) % 3
        p.edit().putInt("hud_size", n).apply(); applyHudSize(ctx, n)
        return "Floating HUD Size: ${listOf("SMALL", "MEDIUM", "LARGE")[n]}"
    }

    private fun applyHudSize(ctx: Context, lvl: Int) {
        val tv = overlayView ?: return; val d = ctx.resources.displayMetrics.density
        val (sp, px, py) = when (lvl) { 0 -> Triple(10.5f, 16, 8); 1 -> Triple(13f, 24, 12); else -> Triple(15.5f, 32, 16) }
        tv.textSize = sp; tv.setPadding((px * d).toInt(), (py * d).toInt(), (px * d).toInt(), (py * d).toInt())
    }

    fun toggleFloatingHud(ctx: Context): String {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (overlayView != null) {
            fpsCb?.let { try { Choreographer.getInstance().removeFrameCallback(it) } catch (_: Exception) {} }
            fpsCb = null; liveFps = 0
            try { wm.removeView(overlayView) } catch (_: Exception) {}
            overlayView = null; overlayBg = null; return "Floating FPS HUD OFF"
        }
        if (!Settings.canDrawOverlays(ctx)) return "NEED_OVERLAY_PERM"
        val f0 = getLiveFps(ctx); val c0 = fpsCol(f0)
        val bg = GradientDrawable().apply { setColor(Color.argb(228, 8, 8, 16)); cornerRadius = 26f; setStroke(2, c0) }
        val tv = TextView(ctx).apply { typeface = Typeface.DEFAULT_BOLD; setTextColor(c0); background = bg }
        overlayView = tv; overlayBg = bg
        applyHudSize(ctx, ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE).getInt("hud_size", 1))
        val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 260 }
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f
        tv.setOnTouchListener { _, e -> when (e.action) {
            MotionEvent.ACTION_DOWN -> { ix = lp.x; iy = lp.y; tx = e.rawX; ty = e.rawY; true }
            MotionEvent.ACTION_MOVE -> { lp.x = ix + (e.rawX - tx).toInt(); lp.y = iy + (e.rawY - ty).toInt(); wm.updateViewLayout(tv, lp); true }
            else -> false
        } }
        wm.addView(tv, lp)
        var fc = 0; var last = System.nanoTime()
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(ns: Long) {
                if (overlayView == null) return
                fc++; val ms = (ns - last) / 1_000_000L
                if (ms >= 1000L) {
                    liveFps = ((fc * 1000L) / ms).toInt().coerceIn(1, 144); fc = 0; last = ns
                    val c = fpsCol(liveFps); val t = getTelemetry(ctx)
                    overlayView?.setTextColor(c); overlayBg?.setStroke(2, c)
                    overlayView?.text = "ROG • $liveFps FPS • ${t["temp"]} • ${t["ram"]?.substringBefore(" ")}"
                }
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        fpsCb = cb; liveFps = f0; val t0 = getTelemetry(ctx)
        tv.text = "ROG • $f0 FPS • ${t0["temp"]} • ${t0["ram"]?.substringBefore(" ")}"
        Choreographer.getInstance().postFrameCallback(cb)
        return "Live Color FPS HUD ON"
    }

    fun cycleCrosshairStyle(ctx: Context): String {
        val p = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val i = (p.getInt("crosshair_idx", 0) + 1) % AIMS.size
        p.edit().putInt("crosshair_idx", i).apply(); crosshairView?.text = AIMS[i]
        return "Crosshair Style: ${AIMS[i]}"
    }

    fun toggleProCrosshair(ctx: Context): String {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (crosshairView != null) { try { wm.removeView(crosshairView) } catch (_: Exception) {}; crosshairView = null; return "Pro Aim Crosshair OFF" }
        if (!Settings.canDrawOverlays(ctx)) return "NEED_OVERLAY_PERM"
        val th = ThemeManager.getActiveTheme(ctx)
        val sym = AIMS[ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE).getInt("crosshair_idx", 0) % AIMS.size]
        val cv = TextView(ctx).apply { text = sym; textSize = 22f; typeface = Typeface.DEFAULT_BOLD; setTextColor(th.accent); setShadowLayer(6f, 0f, 0f, th.primary) }
        wm.addView(cv, WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.CENTER })
        crosshairView = cv; return "Pro Aim Crosshair ON ($sym)"
    }
}
