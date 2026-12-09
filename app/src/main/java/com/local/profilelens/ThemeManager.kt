package com.local.profilelens

import android.content.Context
import android.graphics.Color
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppTheme(
    val id: String,
    val label: String,
    val bg: Int,
    val primary: Int,
    val secondary: Int,
    val accent: Int,
    val cardTint: Int
)

object ThemeManager {
    private const val CLOUD_THEME_URL = "https://api.restful-api.dev/objects/ff808181a2289a8e01a25b56e5cd256b"
    private const val WRAP_DATA = true

    val THEMES = listOf(
        AppTheme("CRIMSON", "ROG CRIMSON", Color.parseColor("#05050A"), Color.parseColor("#FF1E42"), Color.parseColor("#8B5CF6"), Color.parseColor("#00F0FF"), Color.argb(160, 20, 12, 26)),
        AppTheme("EMERALD", "CYBER EMERALD", Color.parseColor("#040908"), Color.parseColor("#10B981"), Color.parseColor("#0284C7"), Color.parseColor("#A3E635"), Color.argb(160, 10, 24, 20)),
        AppTheme("GOLD", "GOLD PHANTOM", Color.parseColor("#090705"), Color.parseColor("#F59E0B"), Color.parseColor("#DC2626"), Color.parseColor("#38BDF8"), Color.argb(165, 26, 18, 10)),
        AppTheme("ARCTIC", "ICE ARCTIC", Color.parseColor("#040812"), Color.parseColor("#0284C7"), Color.parseColor("#4F46E5"), Color.parseColor("#00F0FF"), Color.argb(160, 10, 18, 34)),
        AppTheme("VIOLET", "PLASMA VIOLET", Color.parseColor("#08040D"), Color.parseColor("#EC4899"), Color.parseColor("#7C3AED"), Color.parseColor("#22D3EE"), Color.argb(160, 24, 10, 32))
    )

    val UI_STYLES = listOf("GLASS", "SHARP", "OLED")

    fun getActiveTheme(ctx: Context): AppTheme {
        val p = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val localId = p.getString("admin_only_theme", "") ?: ""
        val globalId = p.getString("global_theme", "CRIMSON") ?: "CRIMSON"
        val chosen = if (localId.isNotEmpty()) localId else globalId
        return THEMES.find { it.id == chosen } ?: THEMES[0]
    }

    fun getActiveUiStyle(ctx: Context): String {
        val p = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val localUi = p.getString("admin_only_ui", "") ?: ""
        val globalUi = p.getString("global_ui", "GLASS") ?: "GLASS"
        val chosen = if (localUi.isNotEmpty()) localUi else globalUi
        return if (chosen in UI_STYLES) chosen else "GLASS"
    }

    fun applyAdminOnly(ctx: Context, themeId: String, uiStyle: String) {
        ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE).edit()
            .putString("admin_only_theme", themeId)
            .putString("admin_only_ui", uiStyle)
            .apply()
    }

    fun applyAllUsers(ctx: Context, themeId: String, uiStyle: String, onDone: (Boolean) -> Unit) {
        val ts = System.currentTimeMillis()
        ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE).edit()
            .remove("admin_only_theme")
            .remove("admin_only_ui")
            .putString("global_theme", themeId)
            .putString("global_ui", uiStyle)
            .putLong("global_theme_ts", ts)
            .apply()

        Thread {
            val ok = try {
                val inner = JSONObject().apply { put("theme", themeId); put("ui", uiStyle); put("ts", ts) }
                val body = if (WRAP_DATA) JSONObject().apply { put("name", "roghub"); put("data", inner) }.toString() else inner.toString()
                val c = (URL(CLOUD_THEME_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"; doOutput = true; connectTimeout = 8000; readTimeout = 8000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Origin", "https://jsonblob.com")
                    setRequestProperty("Referer", "https://jsonblob.com/")
                    setRequestProperty("Security-key", "roghub2026")
                }
                c.outputStream.use { it.write(body.toByteArray()) }
                c.responseCode in 200..299
            } catch (_: Exception) { false }
            onDone(ok)
        }.start()
    }

    fun syncGlobalTheme(ctx: Context, onChanged: () -> Unit) {
        val p = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        if (!p.getString("admin_only_theme", "").isNullOrEmpty()) return
        Thread {
            try {
                val c = (URL(CLOUD_THEME_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"; connectTimeout = 8000; readTimeout = 8000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Origin", "https://jsonblob.com")
                    setRequestProperty("Referer", "https://jsonblob.com/")
                    setRequestProperty("Security-key", "roghub2026")
                }
                if (c.responseCode in 200..299) {
                    val raw = c.inputStream.bufferedReader().use { it.readText() }
                    val parsed = JSONObject(raw)
                    val o = if (WRAP_DATA && parsed.has("data")) parsed.getJSONObject("data") else parsed
                    val t = o.optString("theme", "CRIMSON")
                    val u = o.optString("ui", "GLASS")
                    val oldT = p.getString("global_theme", "CRIMSON")
                    val oldU = p.getString("global_ui", "GLASS")
                    if (t != oldT || u != oldU) {
                        p.edit().putString("global_theme", t).putString("global_ui", u).apply()
                        onChanged()
                    }
                }
            } catch (_: Exception) {}
        }.start()
    }
}
