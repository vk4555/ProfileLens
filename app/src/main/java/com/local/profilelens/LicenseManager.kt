package com.local.profilelens

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LicenseManager {
    private const val CLOUD_BASE = "https://kvdb.io/RogHubLicenseVault2026X9"
    private const val VAULT_SECRET = "RIYAL_DEVICE_BIND_2026_SECURE"
    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L

    fun getDeviceId(ctx: Context): String {
        val id = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "UNKNOWN_DEVICE"
        return id.trim().uppercase()
    }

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

    fun formatExpiryDate(expiryMs: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(expiryMs))
    }

    fun syncAndRestore(ctx: Context, onStateChanged: (String?) -> Unit) {
        val myId = getDeviceId(ctx)
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val localVault = readLocalVault(ctx)
        if (localVault != null && localVault.first == myId && localVault.second > System.currentTimeMillis()) {
            if (localVault.second > prefs.getLong("pro_expiry", 0L)) {
                prefs.edit().putLong("pro_expiry", localVault.second).apply()
            }
        }
        Thread {
            try {
                val raw = httpGet("$CLOUD_BASE/dev_$myId") ?: return@Thread
                val obj = JSONObject(raw)
                val cloudDev = obj.optString("deviceId")
                val exp = obj.optLong("expiry", 0L)
                if (cloudDev == myId) {
                    if (exp > System.currentTimeMillis()) {
                        prefs.edit().putLong("pro_expiry", exp).apply()
                        writeLocalVault(ctx, myId, exp)
                        onStateChanged("VIP PRO Restored (${getRemainingDays(ctx)} days left)")
                    } else {
                        prefs.edit().putLong("pro_expiry", 0L).apply()
                        writeLocalVault(ctx, myId, 0L)
                        onStateChanged("VIP PRO 30-day plan expired")
                    }
                }
            } catch (_: Exception) {}
        }.start()
    }

    fun redeemCodeForDevice(ctx: Context, rawCode: String, callback: (Boolean, String) -> Unit) {
        val code = rawCode.trim().uppercase()
        if (!GamingEngine.verifyVipCode(code)) {
            callback(false, "Invalid VIP Code! Sahi token format check karein.")
            return
        }
        val myId = getDeviceId(ctx)
        val myName = getDeviceName()
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        Thread {
            try {
                val existingRaw = httpGet("$CLOUD_BASE/code_$code")
                if (!existingRaw.isNullOrBlank()) {
                    val obj = JSONObject(existingRaw)
                    val claimedId = obj.optString("deviceId")
                    val claimedName = obj.optString("deviceName", "Another Phone")
                    val exp = obj.optLong("expiry", 0L)
                    if (claimedId.isNotEmpty() && claimedId != myId) {
                        callback(false, "BLOCKED: Yeh code pehle hi [$claimedName • ID: ${claimedId.take(8)}...] par use ho chuka hai.")
                        return@Thread
                    }
                    if (claimedId == myId) {
                        if (exp > System.currentTimeMillis()) {
                            prefs.edit().putLong("pro_expiry", exp).apply()
                            writeLocalVault(ctx, myId, exp)
                            callback(true, "VIP PRO Restored on $myName! (${getRemainingDays(ctx)} days left)")
                        } else {
                            callback(false, "Yeh code is device par 30 din baad expire ho chuka hai!")
                        }
                        return@Thread
                    }
                }
                val expiry = System.currentTimeMillis() + THIRTY_DAYS_MS
                val payload = JSONObject().apply {
                    put("deviceId", myId); put("deviceName", myName); put("expiry", expiry); put("code", code); put("source", "VIP_CODE")
                }.toString()
                val okCode = httpPost("$CLOUD_BASE/code_$code?ttl=2592000", payload)
                val okDev = httpPost("$CLOUD_BASE/dev_$myId?ttl=2592000", payload)
                if (!okCode && !okDev) {
                    callback(false, "Internet slow hai—net on karke dobara Redeem dabayein.")
                    return@Thread
                }
                prefs.edit().putLong("pro_expiry", expiry).apply()
                writeLocalVault(ctx, myId, expiry)
                callback(true, "VIP PRO UNLOCKED FOR 30 DAYS!\nLocked to: $myName ($myId)\nValid till: ${formatExpiryDate(expiry)}")
            } catch (e: Exception) {
                callback(false, "Network error: ${e.message}")
            }
        }.start()
    }

    fun activatePaidProForDevice(ctx: Context, utr: String, onDone: () -> Unit) {
        val myId = getDeviceId(ctx)
        val myName = getDeviceName()
        val expiry = System.currentTimeMillis() + THIRTY_DAYS_MS
        val prefs = ctx.getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("pro_expiry", expiry).apply()
        writeLocalVault(ctx, myId, expiry)
        Thread {
            try {
                val payload = JSONObject().apply {
                    put("deviceId", myId); put("deviceName", myName); put("expiry", expiry); put("code", "UPI_$utr"); put("source", "UPI_150")
                }.toString()
                httpPost("$CLOUD_BASE/dev_$myId?ttl=2592000", payload)
            } catch (_: Exception) {}
            onDone()
        }.start()
    }

    fun inspectLicense(queryRaw: String, callback: (String) -> Unit) {
        val q = queryRaw.trim().uppercase()
        if (q.isEmpty()) { callback("Device ID ya VIP Code daalein"); return }
        val key = if (q.startsWith("ROG-VIP-")) "code_$q" else "dev_$q"
        Thread {
            val raw = httpGet("$CLOUD_BASE/$key")
            if (raw.isNullOrBlank()) callback("No active record found for: $q")
            else {
                try {
                    val o = JSONObject(raw)
                    val exp = o.optLong("expiry", 0L)
                    callback("Status: ${if (exp > System.currentTimeMillis()) "ACTIVE" else "EXPIRED"}\nDevice: ${o.optString("deviceName")}\nDevice ID: ${o.optString("deviceId")}\nPlan: ${o.optString("source")}\nValid Till: ${formatExpiryDate(exp)}")
                } catch (_: Exception) { callback(raw) }
            }
        }.start()
    }

    private fun writeLocalVault(ctx: Context, deviceId: String, expiry: Long) {
        val line = "$deviceId|$expiry|${signVault(deviceId, expiry)}"
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "ROGHUB")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, ".device_lic")).use { it.write(line.toByteArray()) }
        } catch (_: Exception) {}
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                val r = ctx.contentResolver
                r.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "${MediaStore.MediaColumns.DISPLAY_NAME}=?", arrayOf("roghub_device_lic.txt"))
                val cv = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "roghub_device_lic.txt")
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)?.let { uri -> r.openOutputStream(uri)?.use { it.write(line.toByteArray()) } }
            } catch (_: Exception) {}
        }
    }

    private fun readLocalVault(ctx: Context): Pair<String, Long>? {
        val list = mutableListOf<String>()
        try { val f = File(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "ROGHUB"), ".device_lic"); if (f.exists()) list.add(f.readText().trim()) } catch (_: Exception) {}
        try { val f2 = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "roghub_device_lic.txt"); if (f2.exists()) list.add(f2.readText().trim()) } catch (_: Exception) {}
        for (raw in list) {
            val p = raw.split("|")
            if (p.size == 3) {
                val exp = p[1].toLongOrNull() ?: 0L
                if (signVault(p[0], exp) == p[2]) return p[0] to exp
            }
        }
        return null
    }

    private fun signVault(deviceId: String, expiry: Long): String {
        val d = MessageDigest.getInstance("SHA-256").digest("$VAULT_SECRET:$deviceId:$expiry".toByteArray())
        return d.joinToString("") { "%02X".format(it) }.take(12)
    }

    private fun httpGet(urlStr: String): String? {
        return try {
            val c = (URL(urlStr).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000 }
            if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
        } catch (_: Exception) { null }
    }

    private fun httpPost(urlStr: String, body: String): Boolean {
        return try {
            val c = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 6000; readTimeout = 6000; setRequestProperty("Content-Type", "application/json")
            }
            c.outputStream.use { it.write(body.toByteArray()) }
            c.responseCode in 200..299
        } catch (_: Exception) { false }
    }
}
