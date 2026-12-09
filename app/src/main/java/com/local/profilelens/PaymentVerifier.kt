package com.local.profilelens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class VerificationResult(
    val isAuthentic: Boolean,
    val score: Int,
    val title: String,
    val report: String
)

object PaymentVerifier {
    private val FAKE_EDITORS = listOf(
        "photoshop", "picsart", "pixellab", "snapseed", "canva",
        "gimp", "remini", "lightroom", "editor", "sketch", "ibis"
    )

    fun verifyScreenshot(ctx: Context, uri: Uri, utrRaw: String): VerificationResult {
        val utr = utrRaw.trim().filter { it.isDigit() }
        if (utr.length != 12) {
            return VerificationResult(false, 15, "INVALID UTR NUMBER", "Genuine UPI payment mein 12-digit UTR / Ref ID hota hai. Sahi 12-digit UTR daalein.")
        }

        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return VerificationResult(false, 0, "FILE READ ERROR", "Screenshot file open nahi ho payi.")

        // 1. SHA-256 Duplicate Screenshot Check
        val hash = sha256(bytes)
        val prefs = ctx.getSharedPreferences("rog_hub_security", Context.MODE_PRIVATE)
        val usedHashes = prefs.getStringSet("used_hashes", emptySet()) ?: emptySet()
        val usedUtrs = prefs.getStringSet("used_utrs", emptySet()) ?: emptySet()
        if (hash in usedHashes || utr in usedUtrs) {
            return VerificationResult(false, 10, "DUPLICATE PROOF BLOCKED", "Yeh screenshot ya UTR number pehle use ho chuka hai. Naya payment screenshot upload karein.")
        }

        // 2. EXIF & Editing Software Forensics
        var score = 100
        val notes = mutableListOf<String>()
        try {
            val tmp = File(ctx.cacheDir, "verify_tmp.jpg")
            FileOutputStream(tmp).use { it.write(bytes) }
            val exif = ExifInterface(tmp.absolutePath)
            val sw = (exif.getAttribute(ExifInterface.TAG_SOFTWARE) ?: "").lowercase()
            val make = (exif.getAttribute(ExifInterface.TAG_MAKE) ?: "").lowercase()
            if (FAKE_EDITORS.any { sw.contains(it) }) {
                return VerificationResult(false, 5, "EDITED / FAKE SCREENSHOT", "Metadata mein photo editor ($sw) detect hua hai. Edited screenshot accept nahi hoga.")
            }
            if (make.isNotEmpty() && sw.isEmpty()) {
                score -= 20
                notes.add("Camera EXIF detected instead of system screenshot")
            }
            tmp.delete()
        } catch (_: Exception) {}

        // 3. Resolution & Aspect Ratio Forensics
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return VerificationResult(false, 0, "CORRUPT IMAGE", "Valid screenshot image select karein.")
        val w = bmp.width
        val h = bmp.height
        val ratio = h.toFloat() / maxOf(1, w).toFloat()
        if (w < 480 || h < 800 || ratio < 1.55f || ratio > 2.45f) {
            score -= 35
            notes.add("Abnormal crop/aspect ratio (${w}x${h})")
        } else {
            notes.add("Resolution verified (${w}x${h} portrait screen)")
        }

        // 4. Error Level Analysis (ELA) Tamper Check
        val elaAnomaly = computeElaPatchVariance(bmp)
        if (elaAnomaly > 34.0) {
            score -= 40
            notes.add("High localized compression spike (possible digit tampering)")
        } else {
            notes.add("Pixel compression uniformity clean (${String.format("%.1f", elaAnomaly)})")
        }

        val passed = score >= 75
        if (passed) {
            prefs.edit()
                .putStringSet("used_hashes", usedHashes + hash)
                .putStringSet("used_utrs", usedUtrs + utr)
                .apply()
        }
        return VerificationResult(
            isAuthentic = passed,
            score = score.coerceIn(0, 100),
            title = if (passed) "PAYMENT VERIFIED • PRO UNLOCKED" else "FAKE / SUSPICIOUS SCREENSHOT",
            report = "Trust Score: ${score.coerceIn(0, 100)}\%\nUTR:$utr\n• " + notes.joinToString("\n• ")
        )
    }

    private fun computeElaPatchVariance(src: Bitmap): Double {
        val scaled = Bitmap.createScaledBitmap(src, 180, 320, true)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, baos)
        val re = BitmapFactory.decodeByteArray(baos.toByteArray(), 0, baos.size()) ?: return 0.0

        val blockDiffs = mutableListOf<Double>()
        for (by in 0 until 8) {
            for (bx in 0 until 6) {
                var sum = 0.0
                var count = 0
                for (y in (by * 40) until ((by + 1) * 40)) {
                    for (x in (bx * 30) until ((bx + 1) * 30)) {
                        val p1 = scaled.getPixel(x, y)
                        val p2 = re.getPixel(x, y)
                        val diff = (kotlin.math.abs(Color.red(p1) - Color.red(p2)) +
                            kotlin.math.abs(Color.green(p1) - Color.green(p2)) +
                            kotlin.math.abs(Color.blue(p1) - Color.blue(p2))) / 3.0
                        sum += diff
                        count++
                    }
                }
                blockDiffs.add(sum / maxOf(1, count))
            }
        }
        val avg = blockDiffs.average()
        val maxSpike = blockDiffs.maxOrNull() ?: avg
        return (maxSpike - avg) * 4.5
    }

    private fun sha256(data: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }
    }
}
