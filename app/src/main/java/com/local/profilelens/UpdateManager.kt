package com.local.profilelens

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import org.json.JSONObject
import java.net.URL

object UpdateManager {
    const val CURRENT_VERSION_CODE = 9
    const val CURRENT_VERSION_NAME = "4.6-ROG"
    private const val VERSION_JSON_URL = "https://raw.githubusercontent.com/vk4555/ProfileLens/main/version.json?t=" + System.currentTimeMillis()

    fun checkForUpdates(act: Activity, silent: Boolean = true) {
        Thread {
            try {
                val urls = listOf(
                    "https://cdn.jsdelivr.net/gh/vk4555/ProfileLens@main/version.json?t=${System.currentTimeMillis()}",
                    "$VERSION_JSON_URL?t=${System.currentTimeMillis()}"
                )
                var raw = ""
                for (u in urls) {
                    try { raw = URL(u).readText(); if (raw.contains("versionCode")) break } catch (_: Exception) {}
                }
                if (raw.isEmpty()) throw Exception("Unreachable")
                val obj = JSONObject(raw)
                val remoteCode = obj.optInt("versionCode", CURRENT_VERSION_CODE)
                val remoteName = obj.optString("versionName", CURRENT_VERSION_NAME)
                val apkUrl = obj.optString("apkUrl", "https://github.com/vk4555/ProfileLens/releases/latest/download/ROG-HUB.apk")
                val notes = obj.optString("notes", "Performance & security improvements.")

                act.runOnUiThread {
                    if (remoteCode > CURRENT_VERSION_CODE) {
                        AlertDialog.Builder(act)
                            .setTitle("ONLINE UPDATE AVAILABLE • v$remoteName")
                            .setMessage("New ROG HUB update ready!\n\n$notes")
                            .setPositiveButton("UPDATE NOW") { _, _ -> downloadAndInstall(act, apkUrl, remoteName) }
                            .setNegativeButton("LATER", null)
                            .show()
                    } else if (!silent) {
                        Toast.makeText(act, "ROG HUB is up to date (v$CURRENT_VERSION_NAME)", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                if (!silent) {
                    act.runOnUiThread { Toast.makeText(act, "Update check failed - Net check karein", Toast.LENGTH_SHORT).show() }
                }
            }
        }.start()
    }

    private fun downloadAndInstall(act: Activity, apkUrl: String, verName: String) {
        try {
            val dm = act.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(apkUrl)).apply {
                setTitle("ROG HUB v$verName")
                setDescription("Downloading official online update...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "ROG-HUB-$verName.apk")
            }
            val downloadId = dm.enqueue(req)
            Toast.makeText(act, "Downloading ROG HUB v$verName... Notification bar dekhein", Toast.LENGTH_LONG).show()

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                    if (id == downloadId) {
                        try { act.unregisterReceiver(this) } catch (_: Exception) {}
                        val apkUri = dm.getUriForDownloadedFile(downloadId) ?: return
                        val install = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(apkUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        act.startActivity(install)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 33) {
                act.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)
            } else {
                act.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
            }
        } catch (e: Exception) {
            Toast.makeText(act, "Download error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
