package com.local.profilelens

import android.content.Context
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LicenseManager {
    private const val LEDGER_URL = "https://api.restful-api.dev/objects/ff808181a2289a8e01a25b56ba4a2567"
    private const val WRAP_DATA = true
    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

    fun getDeviceId(ctx: Context): String =
        (Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "UNKNOWN_DEVICE").trim().uppercase()

    fun getDeviceName(): String {
        val mfg = Build.MANUFACTURER.trim().uppercase()
        val mod = Build.MODEL.trim()
        return if (mod.uppercase().startsWith(mfg)) mod else "$mfg $mod"
    }

    fun getRemainingDays(ctx: Context): Int {
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val exp = prefs.getLong("pro_expiry", 0L)
        val now = System.currentTimeMillis()
        if (exp <= now) {
            if (exp != 0L) prefs.edit().putLong("pro_expiry", 0L).apply()
            return 0
        }
        return (((exp - now) / (1000L * 60L * 60L * 24L)) + 1L).toInt()
    }

    fun formatExpiryDate(expiryMs: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(expiryMs))

    private fun parseLedger(raw: String): JSONObject {
        val top = JSONObject(raw)
        return if (WRAP_DATA && top.has("data")) top.getJSONObject("data") else top
    }

    private fun encodeLedger(root: JSONObject): String {
        return if (WRAP_DATA) JSONObject().apply { put("name", "roghub"); put("data", root) }.toString() else root.toString()
    }

    fun syncAndRestore(ctx: Context, onStateChanged: (String?) -> Unit) {
        val myId = getDeviceId(ctx)
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        Thread {
            val (status, raw) = httpGet(LEDGER_URL)
            if (status == 200 && !raw.isNullOrBlank()) {
                try {
                    val root = parseLedger(raw)
                    val devices = root.optJSONObject("devices")
                    if (devices != null && devices.has(myId)) {
                        val obj = devices.getJSONObject(myId)
                        val exp = obj.optLong("expiry", 0L)
                        if (exp > System.currentTimeMillis()) {
                            prefs.edit().putLong("pro_expiry", exp).apply()
                            onStateChanged("VIP PRO Restored! (${getRemainingDays(ctx)} days left)")
                        } else {
                            prefs.edit().putLong("pro_expiry", 0L).apply()
                            onStateChanged("VIP PRO 30-day plan expire ho chuka hai.")
                        }
                    } else {
                        onStateChanged("Is Device ID ($myId) par koi active plan nahi mila—pehle VIP Code redeem karein.")
                    }
                } catch (e: Exception) {
                    onStateChanged("Sync parse note: ${e.message}")
                }
            } else {
                onStateChanged("Cloud check status: HTTP $status")
            }
        }.start()
    }

    fun redeemCodeForDevice(ctx: Context, rawCode: String, callback: (Boolean, String) -> Unit) {
        val code = rawCode.trim().uppercase()
        val vipDays = GamingEngine.extractVipDays(code)
        if (vipDays <= 0) {
            callback(false, "Invalid VIP Code! Sahi token format check karein.")
            return
        }
        val myId = getDeviceId(ctx)
        val myName = getDeviceName()
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        Thread {
            val (status, raw) = httpGet(LEDGER_URL)
            if (status != 200 || raw.isNullOrBlank()) {
                callback(false, "Cloud connect error (HTTP $status) — dobara try karein.")
                return@Thread
            }
            try {
                val root = parseLedger(raw)
                val codes = root.optJSONObject("codes") ?: JSONObject()
                val devices = root.optJSONObject("devices") ?: JSONObject()

                if (codes.has(code)) {
                    val obj = codes.getJSONObject(code)
                    val claimedId = obj.optString("deviceId")
                    val claimedName = obj.optString("deviceName", "Another Phone")
                    val exp = obj.optLong("expiry", 0L)
                    if (claimedId.isNotEmpty() && claimedId != myId) {
                        callback(false, "BLOCKED: Yeh code pehle hi [$claimedName • ID: ${claimedId.take(8)}...] par redeem ho chuka hai.")
                        return@Thread
                    }
                    if (claimedId == myId) {
                        if (exp > System.currentTimeMillis()) {
                            prefs.edit().putLong("pro_expiry", exp).apply()
                            callback(true, "VIP PRO Restored on $myName! (${getRemainingDays(ctx)} days left)")
                        } else {
                            callback(false, "Yeh code is device par 30 din baad expire ho chuka hai!")
                        }
                        return@Thread
                    }
                }

                val expiry = System.currentTimeMillis() + (vipDays * 24L * 60L * 60L * 1000L)
                val record = JSONObject().apply {
                    put("deviceId", myId); put("deviceName", myName); put("expiry", expiry); put("code", code); put("source", "VIP_CODE")
                }
                codes.put(code, record)
                devices.put(myId, record)
                root.put("codes", codes)
                root.put("devices", devices)

                var putCode = httpPut(LEDGER_URL, encodeLedger(root))
                if (putCode !in 200..299) {
                    Thread.sleep(600)
                    putCode = httpPut(LEDGER_URL, encodeLedger(root))
                }
                val usedLocal = prefs.getStringSet("used_local_codes", emptySet())?.toMutableSet() ?: mutableSetOf()
                if (putCode !in 200..299 && usedLocal.contains(code)) {
                    callback(false, "BLOCKED: Yeh code is device par pehle hi redeem ho chuka hai.")
                    return@Thread
                }
                usedLocal.add(code)
                prefs.edit().putStringSet("used_local_codes", usedLocal).apply()
                prefs.edit().putLong("pro_expiry", expiry).apply()
                callback(true, "VIP PRO UNLOCKED FOR $vipDays ${if (vipDays == 1) "DAY" else "DAYS"}!\nLocked to: $myName ($myId)\nValid till: ${formatExpiryDate(expiry)}")
            } catch (e: Exception) {
                callback(false, "Error: ${e.message}")
            }
        }.start()
    }

    fun activatePaidProForDevice(ctx: Context, utr: String, onDone: () -> Unit) {
        val myId = getDeviceId(ctx)
        val myName = getDeviceName()
        val expiry = System.currentTimeMillis() + THIRTY_DAYS_MS
        ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE).edit().putLong("pro_expiry", expiry).apply()
        Thread {
            try {
                val (status, raw) = httpGet(LEDGER_URL)
                val root = if (status == 200 && !raw.isNullOrBlank()) parseLedger(raw) else JSONObject()
                val devices = root.optJSONObject("devices") ?: JSONObject()
                val record = JSONObject().apply {
                    put("deviceId", myId); put("deviceName", myName); put("expiry", expiry); put("code", "UPI_$utr"); put("source", "UPI_150")
                }
                devices.put(myId, record)
                root.put("devices", devices)
                httpPut(LEDGER_URL, encodeLedger(root))
            } catch (_: Exception) {}
            onDone()
        }.start()
    }

    fun inspectLicense(queryRaw: String, callback: (String) -> Unit) {
        val q = queryRaw.trim().uppercase()
        if (q.isEmpty()) { callback("Device ID ya VIP Code daalein"); return }
        Thread {
            val (status, raw) = httpGet(LEDGER_URL)
            if (status != 200 || raw.isNullOrBlank()) { callback("Cloud error: HTTP $status"); return@Thread }
            try {
                val root = parseLedger(raw)
                val map = if (q.startsWith("ROG-VIP-")) root.optJSONObject("codes") else root.optJSONObject("devices")
                if (map == null || !map.has(q)) {
                    callback("No active record found for: $q")
                } else {
                    val o = map.getJSONObject(q)
                    val exp = o.optLong("expiry", 0L)
                    callback("Status: ${if (exp > System.currentTimeMillis()) "ACTIVE" else "EXPIRED"}\nDevice: ${o.optString("deviceName")}\nDevice ID: ${o.optString("deviceId")}\nPlan: ${o.optString("source")}\nValid Till: ${formatExpiryDate(exp)}")
                }
            } catch (e: Exception) { callback("Error: ${e.message}") }
        }.start()
    }

    private fun httpGet(urlStr: String): Pair<Int, String?> = try {
        val c = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 10000; readTimeout = 10000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Origin", "https://jsonblob.com")
            setRequestProperty("Referer", "https://jsonblob.com/")
            setRequestProperty("Security-key", "roghub2026")
        }
        val code = c.responseCode
        val body = if (code in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
        code to body
    } catch (_: Exception) { -1 to null }

    private fun httpPut(urlStr: String, body: String): Int = try {
        val c = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"; doOutput = true; connectTimeout = 10000; readTimeout = 10000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Origin", "https://jsonblob.com")
            setRequestProperty("Referer", "https://jsonblob.com/")
            setRequestProperty("Security-key", "roghub2026")
        }
        c.outputStream.use { it.write(body.toByteArray()) }
        c.responseCode
    } catch (_: Exception) { -1 }
}
