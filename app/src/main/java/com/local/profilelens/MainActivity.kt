package com.local.profilelens

import android.app.Activity
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.view.*
import android.webkit.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.LinkedHashMap

data class FoundProfile(val platform: String, val handle: String, val url: String, val source: String)

class MainActivity : Activity() {
    private val PICK_IMAGE_CODE = 1001
    private val colBg = Color.parseColor("#080A0F")
    private val colCard = Color.parseColor("#111622")
    private val colCardAlt = Color.parseColor("#161D2C")
    private val colBorder = Color.parseColor("#232E42")
    private val colAccent = Color.parseColor("#38BDF8")
    private val colInsta = Color.parseColor("#E1306C")
    private val colGreen = Color.parseColor("#10B981")
    private val colText = Color.parseColor("#F1F5F9")
    private val colMuted = Color.parseColor("#94A3B8")

    private lateinit var previewImage: ImageView
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var resultsContainer: LinearLayout
    private lateinit var emptyResultsText: TextView
    private lateinit var apiPanel: LinearLayout
    private lateinit var apiKeyInput: EditText
    private lateinit var webView: WebView
    private lateinit var tabYandex: TextView
    private lateinit var tabGoogle: TextView
    private lateinit var tabBing: TextView
    private lateinit var filterAllBtn: TextView
    private lateinit var filterInstaBtn: TextView

    private val foundMap = LinkedHashMap<String, FoundProfile>()
    private var onlyInstagram = false
    private var currentUploadedUrl: String? = null
    private var activeEngine = "yandex"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = colBg
        window.navigationBarColor = colBg
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(colBg)
            setPadding(dp(14), dp(12), dp(14), dp(10))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg(colCard, colBorder, 16f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "COMATOZZ FINDER"
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(colText)
            letterSpacing = 0.08f
        })
        titleCol.addView(TextView(this).apply {
            text = "Multi-App & Instagram Reverse Finder"
            textSize = 11f
            setTextColor(colAccent)
        })
        header.addView(titleCol)
        header.addView(TextView(this).apply {
            text = "API / SETTINGS"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colText)
            background = cardBg(colCardAlt, colBorder, 10f)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnClickListener { apiPanel.visibility = if (apiPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        })
        root.addView(header)

        val prefs = getSharedPreferences("profile_lens", Context.MODE_PRIVATE)
        apiPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = cardBg(colCard, colAccent, 14f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        apiPanel.addView(TextView(this).apply {
            text = "OPTIONAL PRO ENGINE (SERPAPI KEY)"
            textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colAccent)
        })
        apiKeyInput = EditText(this).apply {
            hint = "Paste SerpApi key (optional)"
            setHintTextColor(colMuted); setTextColor(colText); textSize = 13f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("serpapi_key", ""))
            background = cardBg(colBg, colBorder, 10f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        apiPanel.addView(apiKeyInput)
        apiPanel.addView(Button(this).apply {
            text = "SAVE API CONFIG"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
            background = cardBg(colAccent, colAccent, 10f)
            layoutParams = LinearLayout.LayoutParams(-1, dp(38)).apply { topMargin = dp(8) }
            setOnClickListener {
                prefs.edit().putString("serpapi_key", apiKeyInput.text.toString().trim()).apply()
                apiPanel.visibility = View.GONE; toast("API config saved")
            }
        })
        root.addView(apiPanel)

        val actionCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = cardBg(colCard, colBorder, 16f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        previewImage = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = cardBg(colCardAlt, colBorder, 12f)
            setImageResource(android.R.drawable.ic_menu_gallery)
        }
        actionCard.addView(previewImage)
        val statusCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(8) }
        }
        statusText = TextView(this).apply {
            text = "Friend ki photo select karein"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText)
        }
        statusCol.addView(statusText)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(6) }
        }
        statusCol.addView(progressBar)
        actionCard.addView(statusCol)
        actionCard.addView(TextView(this).apply {
            text = "SELECT PHOTO"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
            background = cardBg(colAccent, colAccent, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { openGallery() }
        })
        root.addView(actionCard)

        val profileBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = cardBg(colCard, colBorder, 16f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        val filterBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        filterBar.addView(TextView(this).apply {
            text = "DETECTED PROFILES"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colGreen)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        filterAllBtn = TextView(this).apply {
            text = "ALL APPS"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(9), dp(5), dp(9), dp(5))
            setOnClickListener { onlyInstagram = false; updateFilterUI(); renderResults() }
        }
        filterInstaBtn = TextView(this).apply {
            text = "ONLY INSTA"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(9), dp(5), dp(9), dp(5))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
            setOnClickListener { onlyInstagram = true; updateFilterUI(); renderResults() }
        }
        filterBar.addView(filterAllBtn); filterBar.addView(filterInstaBtn)
        profileBox.addView(filterBar)

        emptyResultsText = TextView(this).apply {
            text = "Photo upload hone ke baad mile hue Instagram aur baaki social profiles yahan dikhenge."
            textSize = 11f; setTextColor(colMuted); setPadding(0, dp(6), 0, dp(2))
        }
        profileBox.addView(emptyResultsText)
        val scroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, -2) }
        resultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(resultsContainer); profileBox.addView(scroll)
        root.addView(profileBox)

        val engineRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        tabYandex = createTab("1. YANDEX (FACE)", "yandex")
        tabGoogle = createTab("2. GOOGLE LENS", "google")
        tabBing = createTab("3. BING VISUAL", "bing")
        engineRow.addView(tabYandex); engineRow.addView(tabGoogle); engineRow.addView(tabBing)
        root.addView(engineRow)

        val webWrap = FrameLayout(this).apply {
            background = cardBg(colCard, colBorder, 14f); setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) }
        }
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1); setBackgroundColor(colBg)
            settings.apply {
                javaScriptEnabled = true; domStorageEnabled = true; loadWithOverviewMode = true
                useWideViewPort = true; builtInZoomControls = true; displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "AndroidBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectExtractor()
                    view?.postDelayed({ injectExtractor() }, 2500L)
                    view?.postDelayed({ injectExtractor() }, 5500L)
                }
            }
        }
        webWrap.addView(webView); root.addView(webWrap)
        setContentView(root); updateFilterUI(); updateTabUI()

        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val sharedUri: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (sharedUri != null) processPhotoUri(sharedUri)
        }
    }

    private fun createTab(label: String, engine: String): TextView {
        val d = resources.displayMetrics.density
        return TextView(this).apply {
            text = label; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, (8 * d).toInt(), 0, (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (engine != "yandex") leftMargin = (6 * d).toInt() }
            setOnClickListener { activeEngine = engine; updateTabUI(); currentUploadedUrl?.let { loadEngine(engine, it) } }
        }
    }

    private fun updateFilterUI() {
        filterAllBtn.background = cardBg(if (!onlyInstagram) colAccent else colCardAlt, colBorder, 8f)
        filterAllBtn.setTextColor(if (!onlyInstagram) Color.BLACK else colMuted)
        filterInstaBtn.background = cardBg(if (onlyInstagram) colInsta else colCardAlt, colBorder, 8f)
        filterInstaBtn.setTextColor(if (onlyInstagram) Color.WHITE else colMuted)
    }

    private fun updateTabUI() {
        listOf(tabYandex to "yandex", tabGoogle to "google", tabBing to "bing").forEach { (tv, key) ->
            val active = activeEngine == key
            tv.background = cardBg(if (active) colCardAlt else colCard, if (active) colAccent else colBorder, 10f)
            tv.setTextColor(if (active) colAccent else colMuted)
        }
    }

    private fun openGallery() {
        startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "Select Friend Photo"), PICK_IMAGE_CODE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_CODE && resultCode == RESULT_OK) data?.data?.let { processPhotoUri(it) }
    }

    private fun processPhotoUri(uri: Uri) {
        foundMap.clear(); renderResults()
        statusText.text = "Photo compress aur upload ho rahi hai..."; progressBar.visibility = View.VISIBLE
        Thread {
            try {
                val bmp = decodeScaledBitmap(uri, 1024) ?: throw Exception("Photo read nahi ho payi")
                runOnUiThread { previewImage.setImageBitmap(bmp) }
                val baos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                val imgUrl = uploadTempImage(baos.toByteArray()) ?: throw Exception("Image upload failed - Internet check karein")
                currentUploadedUrl = imgUrl
                val serpKey = getSharedPreferences("profile_lens", Context.MODE_PRIVATE).getString("serpapi_key", "")?.trim().orEmpty()
                if (serpKey.isNotEmpty()) querySerpApi(imgUrl, serpKey)
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    statusText.text = "Scan chalu hai! Tabs badal kar teeno engines check karein"
                    activeEngine = "yandex"; updateTabUI(); loadEngine("yandex", imgUrl)
                }
            } catch (e: Exception) {
                runOnUiThread { progressBar.visibility = View.GONE; statusText.text = "Error: ${e.message}" }
            }
        }.start()
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val raw = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        if (raw.width <= maxDim && raw.height <= maxDim) return raw
        val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
        return Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
    }

    private fun uploadTempImage(bytes: ByteArray): String? {
        try {
            val res = multipartPost("https://tmpfiles.org/api/v1/upload", "file", "photo.jpg", bytes, emptyMap())
            return JSONObject(res).getJSONObject("data").getString("url").replace("https://tmpfiles.org/", "https://tmpfiles.org/dl/")
        } catch (_: Exception) {}
        try {
            val res = multipartPost("https://catbox.moe/user/api.php", "fileToUpload", "photo.jpg", bytes, mapOf("reqtype" to "fileupload"))
            if (res.startsWith("http")) return res.trim()
        } catch (_: Exception) {}
        try {
            val res = multipartPost("https://0x0.st", "file", "photo.jpg", bytes, emptyMap())
            if (res.startsWith("http")) return res.trim()
        } catch (_: Exception) {}
        return null
    }

    private fun multipartPost(endpoint: String, fileField: String, fileName: String, fileBytes: ByteArray, fields: Map<String, String>): String {
        val boundary = "----ProfileLensBoundary" + System.currentTimeMillis()
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 20000
            setRequestProperty("User-Agent", "ProfileLens/1.0")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        DataOutputStream(conn.outputStream).use { out ->
            for ((k, v) in fields) { out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n") }
            out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"$fileField\"; filename=\"$fileName\"\r\nContent-Type: image/jpeg\r\n\r\n")
            out.write(fileBytes)
            out.writeBytes("\r\n--$boundary--\r\n")
        }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return stream.bufferedReader().use { it.readText() }
    }

    private fun querySerpApi(imgUrl: String, apiKey: String) {
        try {
            val api = "https://serpapi.com/search.json?engine=google_lens&url=${URLEncoder.encode(imgUrl, "UTF-8")}&api_key=$apiKey"
            val matches = JSONObject(URL(api).readText()).optJSONArray("visual_matches") ?: return
            for (i in 0 until matches.length()) {
                val item = matches.getJSONObject(i)
                extractFromText("${item.optString("link")} ${item.optString("title")}", "SerpApi")
            }
            runOnUiThread { renderResults() }
        } catch (_: Exception) {}
    }

    private fun loadEngine(engine: String, imgUrl: String) {
        val enc = URLEncoder.encode(imgUrl, "UTF-8")
        val target = when (engine) {
            "google" -> "https://lens.google.com/uploadbyurl?url=$enc"
            "bing" -> "https://www.bing.com/images/search?view=detailv2&iss=sbi&q=imgurl:$enc"
            else -> "https://yandex.com/images/search?rpt=imageview&url=$enc"
        }
        webView.loadUrl(target)
    }

    private fun injectExtractor() {
        val js = "(function(){try{var f=[];var l=document.querySelectorAll('a[href]');for(var i=0;i<l.length;i++){f.push((l[i].href||'')+' '+(l[i].innerText||''));}f.push(document.body?document.body.innerText.slice(0,15000):'');AndroidBridge.onRawDump(JSON.stringify(f));}catch(e){}})();"
        webView.evaluateJavascript(js, null)
    }

    inner class JsBridge {
        @JavascriptInterface
        fun onRawDump(jsonStr: String) {
            try {
                val arr = JSONArray(jsonStr)
                var added = false
                for (i in 0 until arr.length()) if (extractFromText(arr.getString(i), activeEngine.uppercase())) added = true
                if (added) runOnUiThread { renderResults() }
            } catch (_: Exception) {}
        }
    }

    private fun extractFromText(blob: String, source: String): Boolean {
        var changed = false
        val igReserved = setOf("p", "reel", "reels", "explore", "accounts", "stories", "tv", "about", "legal", "developer", "directory", "web")
        Regex("""https?://(?:www\.)?instagram\.com/([a-zA-Z0-9._]{2,30})/?""").findAll(blob).forEach { m ->
            val user = m.groupValues[1].trimEnd('.')
            if (user.lowercase() !in igReserved) {
                val cleanUrl = "https://www.instagram.com/$user/"
                if (!foundMap.containsKey(cleanUrl)) { foundMap[cleanUrl] = FoundProfile("IG", "@$user", cleanUrl, source); changed = true }
            }
        }
        val otherRules = listOf(
            Triple("TH", Regex("""https?://(?:www\.)?threads\.net/@?([a-zA-Z0-9._]{2,30})"""), "https://www.threads.net/@"),
            Triple("FB", Regex("""https?://(?:www\.|m\.)?facebook\.com/([a-zA-Z0-9.]{3,50})"""), "https://www.facebook.com/"),
            Triple("X", Regex("""https?://(?:www\.)?(?:twitter\.com|x\.com)/([a-zA-Z0-9_]{2,20})"""), "https://x.com/"),
            Triple("YT", Regex("""https?://(?:www\.)?youtube\.com/(@[a-zA-Z0-9._-]{2,30})"""), "https://www.youtube.com/"),
            Triple("LI", Regex("""https?://(?:[a-z]{2,3}\.)?linkedin\.com/in/([a-zA-Z0-9_-]{2,60})"""), "https://www.linkedin.com/in/"),
            Triple("PI", Regex("""https?://(?:[a-z]{2,3}\.)?pinterest\.(?:com|in)/([a-zA-Z0-9_]{2,30})/?"""), "https://www.pinterest.com/"),
            Triple("SC", Regex("""https?://(?:www\.)?snapchat\.com/add/([a-zA-Z0-9._-]{2,30})"""), "https://www.snapchat.com/add/"),
            Triple("TG", Regex("""https?://(?:t\.me|telegram\.me)/([a-zA-Z0-9_]{4,32})"""), "https://t.me/")
        )
        val skip = setOf("sharer", "share", "login", "help", "watch", "groups", "events", "marketplace", "photo", "photos", "home", "explore", "search", "intent", "settings", "pin", "ideas", "today", "joinchat")
        for ((tag, regex, prefix) in otherRules) {
            regex.findAll(blob).forEach { m ->
                val id = m.groupValues[1]
                if (id.lowercase() !in skip) {
                    val cleanUrl = "$prefix$id"
                    if (!foundMap.containsKey(cleanUrl)) { foundMap[cleanUrl] = FoundProfile(tag, if (id.startsWith("@")) id else "@$id", cleanUrl, source); changed = true }
                }
            }
        }
        return changed
    }

    private fun renderResults() {
        resultsContainer.removeAllViews()
        val list = foundMap.values.filter { !onlyInstagram || it.platform == "IG" }.take(6)
        if (list.isEmpty()) { emptyResultsText.visibility = View.VISIBLE; return }
        emptyResultsText.visibility = View.GONE
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        for (item in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = cardBg(colCardAlt, colBorder, 10f); setPadding(dp(8), dp(6), dp(8), dp(6))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
            }
            val badgeColor = if (item.platform == "IG") colInsta else colAccent
            row.addView(TextView(this).apply {
                text = item.platform; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                setTextColor(if (item.platform == "IG") Color.WHITE else Color.BLACK)
                background = cardBg(badgeColor, badgeColor, 7f); layoutParams = LinearLayout.LayoutParams(dp(28), dp(24))
            })
            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8); rightMargin = dp(6) }
            }
            infoCol.addView(TextView(this).apply { text = item.handle; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            infoCol.addView(TextView(this).apply { text = "${item.source} • ${item.url}"; textSize = 9f; setTextColor(colMuted); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            row.addView(infoCol)
            row.addView(TextView(this).apply {
                text = "COPY"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText)
                background = cardBg(colBg, colBorder, 7f); setPadding(dp(8), dp(5), dp(8), dp(5))
                setOnClickListener {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Profile", item.handle))
                    toast("Copied: ${item.handle}")
                }
            })
            row.addView(TextView(this).apply {
                text = "OPEN"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
                background = cardBg(colGreen, colGreen, 7f); setPadding(dp(8), dp(5), dp(8), dp(5))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(5) }
                setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) }
            })
            resultsContainer.addView(row)
        }
    }

    private fun cardBg(fill: Int, stroke: Int, radiusDp: Float): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable().apply { setColor(fill); cornerRadius = radiusDp * d; setStroke((1f * d).toInt(), stroke) }
    }

    private fun toast(msg: String) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
}
