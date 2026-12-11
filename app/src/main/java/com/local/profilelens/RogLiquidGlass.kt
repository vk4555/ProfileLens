package com.local.profilelens

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.*
import android.widget.*
import java.net.*

object RogLiquidGlass {
    private const val PREF = "rog_liquid_theme"
    private var xView: View? = null
    private var xStyle = 0

    fun isLight(c: Context) = c.getSharedPreferences(PREF, 0).getBoolean("light", false)
    fun toggleTheme(c: Context) = c.getSharedPreferences(PREF, 0).edit().putBoolean("light", !isLight(c)).apply()
    fun getNotice(c: Context) = c.getSharedPreferences(PREF, 0).getString("notice", "") ?: ""
    fun setNotice(c: Context, m: String) = c.getSharedPreferences(PREF, 0).edit().putString("notice", m.trim()).apply()

    fun enableHighRefreshRate(a: Activity): Int {
        return try {
        val d = if (Build.VERSION.SDK_INT >= 30) a.display else @Suppress("DEPRECATION") a.windowManager.defaultDisplay
        val best = d?.supportedModes?.maxByOrNull { it.refreshRate } ?: return 60
        a.window.attributes = a.window.attributes.apply { preferredDisplayModeId = best.modeId }
        best.refreshRate.toInt()
    } catch (_: Exception) { 60 }
    }

    fun screenBg(light: Boolean) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (light) intArrayOf(Color.parseColor("#E3ECF8"), Color.parseColor("#D6E2F5"), Color.parseColor("#E9E2F7"))
        else intArrayOf(Color.parseColor("#05060E"), Color.parseColor("#0E0922"), Color.parseColor("#061424"))
    )

    fun glassCard(c: Context, light: Boolean, accent: Int = Color.parseColor("#00E5FF"), rDp: Float = 18f): LayerDrawable {
        val d = c.resources.displayMetrics.density; val r = rDp * d
        val base = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if (light) intArrayOf(Color.parseColor("#EBFFFFFF"), Color.parseColor("#D4F2F7FF"))
            else intArrayOf(Color.parseColor("#CC141A33"), Color.parseColor("#B50B0F21"))
        ).apply { cornerRadius = r; setStroke((1.3f * d).toInt().coerceAtLeast(1), if (light) Color.WHITE else Color.parseColor("#55FFFFFF")) }
        val sheen = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(if (light) 85 else 44, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT, Color.argb(if (light) 50 else 26, 255, 255, 255))
        ).apply { cornerRadius = r }
        return LayerDrawable(arrayOf(base, sheen))
    }

    fun glassPill(c: Context, light: Boolean, accent: Int = Color.parseColor("#00E5FF")): GradientDrawable {
        val d = c.resources.displayMetrics.density
        return GradientDrawable().apply {
            setColor(if (light) Color.parseColor("#E6FFFFFF") else Color.parseColor("#B8161D38"))
            cornerRadius = 14f * d
            setStroke((1.1f * d).toInt().coerceAtLeast(1), if (light) Color.parseColor("#990284C7") else accent)
        }
    }

    fun applyLiquidGlassPass(root: ViewGroup, light: Boolean) {
        root.background = screenBg(light)
        fun walk(v: View) {
            if (v is LinearLayout && v.background is GradientDrawable && v.childCount >= 2)
                v.background = glassCard(v.context, light, if (light) Color.parseColor("#0284C7") else Color.parseColor("#00E5FF"))
            else if (v is TextView && v.background == null) {
                val col = v.currentTextColor
                val lum = 0.299 * Color.red(col) + 0.587 * Color.green(col) + 0.114 * Color.blue(col)
                if (light && lum > 185) v.setTextColor(Color.parseColor("#0F172A"))
                else if (!light && lum < 70) v.setTextColor(Color.parseColor("#F8FAFC"))
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
    }

    fun showAboutDialog(a: Activity, ver: String, devId: String, isVip: Boolean, hz: Int) {
        val light = isLight(a); val d = a.resources.displayMetrics.density; val p = (20 * d).toInt()
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p); background = glassCard(a, light, Color.parseColor("#FF1744"), 22f) }
        box.addView(ImageView(a).apply { setImageResource(R.drawable.ic_rog_gaming_logo); layoutParams = LinearLayout.LayoutParams((70 * d).toInt(), (70 * d).toInt()).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = (10 * d).toInt() } })
        box.addView(TextView(a).apply { text = "ROG HUB • $ver"; textSize = 19f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD; setTextColor(if (light) Color.parseColor("#0F172A") else Color.WHITE) })
        box.addView(TextView(a).apply {
            text = "\n• UI Engine: Liquid Glass (${if (light) "Crystal Light" else "Obsidian Dark"})\n• Display Refresh: ${hz}Hz Smooth UI\n• Modes: Auto / Root / Shizuku / Non-Root\n• Status: ${if (isVip) "VIP PRO ACTIVE" else "FREE TIER"}\n• Hardware ID: $devId\n• Portal: https://vk4555.github.io/ProfileLens/"
            textSize = 13f; setTextColor(if (light) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")); setLineSpacing(6f, 1.15f)
        })
        AlertDialog.Builder(a).setView(box).setPositiveButton("WEBSITE") { _, _ -> a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vk4555.github.io/ProfileLens/"))) }.setNegativeButton("CLOSE", null).show()
    }

    fun showPingTester(a: Activity) {
        Toast.makeText(a, "Testing live gaming server latency...", Toast.LENGTH_SHORT).show()
        Thread {
            fun ping(h: String) = try { val t = System.currentTimeMillis(); Socket().use { it.connect(InetSocketAddress(h, 53), 1500) }; "${System.currentTimeMillis() - t} ms" } catch (_: Exception) { "Timeout" }
            val msg = "• Edge DNS 1 (1.1.1.1): ${ping("1.1.1.1")}\n• Edge DNS 2 (8.8.8.8): ${ping("8.8.8.8")}\n• Low-Jitter DNS (9.9.9.9): ${ping("9.9.9.9")}"
            a.runOnUiThread { AlertDialog.Builder(a).setTitle("Live Gaming Server Ping").setMessage(msg).setPositiveButton("OK", null).show() }
        }.start()
    }
}
