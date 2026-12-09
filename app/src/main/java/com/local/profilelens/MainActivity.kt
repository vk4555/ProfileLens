package com.local.profilelens

import android.app.Activity
import android.app.AlertDialog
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
    private val ADMIN_PASS = "RIYAL"
    private val colBg = Color.parseColor("#07090E")
    private val colSurface = Color.parseColor("#0E131F")
    private val colCard = Color.parseColor("#131A29")
    private val colBorder = Color.parseColor("#1E293B")
    private val colCyan = Color.parseColor("#38BDF8")
    private val colPink = Color.parseColor("#F43F5E")
    private val colEmerald = Color.parseColor("#10B981")
    private val colAmber = Color.parseColor("#F59E0B")
    private val colText = Color.parseColor("#F8FAFC")
    private val colMuted = Color.parseColor("#94A3B8")

    private lateinit var prefs: SharedPreferences
    private lateinit var adminPanel: LinearLayout
    private lateinit var adminBtn: TextView
    private var isAdminUnlocked = false

    private lateinit var navPhotoBtn: TextView
    private lateinit var navOsintBtn: TextView
    private lateinit var navWebBtn: TextView
    private lateinit var pagePhoto: LinearLayout
    private lateinit var pageOsint: LinearLayout
    private lateinit var pageWeb: LinearLayout

    private lateinit var previewImage: ImageView
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var resultsContainer: LinearLayout
    private lateinit var countBadge: TextView
    private lateinit var emptyResultsText: TextView
    private lateinit var filterAllBtn: TextView
    private lateinit var filterInstaBtn: TextView

    private lateinit var nameQueryInput: EditText
    private lateinit var cityQueryInput: EditText
    private lateinit var handleGuessInput: EditText

    private lateinit var webView: WebView
    private lateinit var tabYandex: TextView
    private lateinit var tabGoogle: TextView
    private lateinit var tabBing: TextView

    private lateinit var swDeepDom: Switch
    private lateinit var swAutoCycle: Switch
    private lateinit var swDesktopUa: Switch
    private lateinit var swStripMeta: Switch
    private lateinit var apiKeyInput: EditText

    private val foundMap = LinkedHashMap<String, FoundProfile>()
    private var onlyInstagram = false
    private var currentUploadedUrl: String? = null
    private var activeEngine = "yandex"
    private var activePage = "photo"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = colBg
        window.navigationBarColor = colBg
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("comatozz_finder", Context.MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(colBg)
            setPadding(dp(12), dp(10), dp(12), dp(8))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = cardBg(colSurface, colBorder, 16f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        header.addView(TextView(this).apply {
            text = "CF"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(Color.BLACK); background = cardBg(colCyan, colCyan, 10f)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
        })
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10) }
        }
        titleCol.addView(TextView(this).apply {
            text = "COMATOZZ FINDER"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(colText); letterSpacing = 0.06f
        })
        titleCol.addView(TextView(this).apply {
            text = "OSINT • Photo & Handle Intelligence"; textSize = 10f; setTextColor(colCyan)
        })
        header.addView(titleCol)
        adminBtn = TextView(this).apply {
            text = "ADMIN"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colPink)
            background = cardBg(colCard, colPink, 10f); setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnClickListener { if (isAdminUnlocked) toggleAdminPanel() else promptAdminLock() }
        }
        header.addView(adminBtn)
        root.addView(header)

        adminPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            background = cardBg(colSurface, colPink, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        adminPanel.addView(TextView(this).apply {
            text = "ADMIN CONTROL PANEL [UNLOCKED]"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colPink)
        })
        fun makeSwitch(label: String, key: String, def: Boolean): Switch = Switch(this).apply {
            text = label; textSize = 12f; setTextColor(colText); isChecked = prefs.getBoolean(key, def)
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean(key, c).apply() }
        }
        swDeepDom = makeSwitch("Deep DOM & Meta Tag Handle Scraper", "deep_dom", true)
        swAutoCycle = makeSwitch("Auto-Cycle Yandex + Google + Bing", "auto_cycle", true)
        swDesktopUa = makeSwitch("Desktop Stealth User-Agent Mode", "desktop_ua", true)
        swStripMeta = makeSwitch("Strip Photo EXIF & Auto-Optimize", "strip_meta", true)
        adminPanel.addView(swDeepDom); adminPanel.addView(swAutoCycle); adminPanel.addView(swDesktopUa); adminPanel.addView(swStripMeta)

        apiKeyInput = EditText(this).apply {
            hint = "Optional SerpApi Key (JSON Google Lens)"; setHintTextColor(colMuted); setTextColor(colText); textSize = 12f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("serpapi_key", "")); background = cardBg(colBg, colBorder, 10f); setPadding(dp(10), dp(7), dp(10), dp(7))
        }
        adminPanel.addView(apiKeyInput)

        val adminBtns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        fun adminAction(txt: String, bg: Int, fg: Int, onClick: () -> Unit): TextView = TextView(this).apply {
            text = txt; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(fg)
            background = cardBg(bg, bg, 8f); setPadding(0, dp(7), 0, dp(7))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) }
            setOnClickListener { onClick() }
        }
        adminBtns.addView(adminAction("EXPORT IDs", colCyan, Color.BLACK) {
            val dump = foundMap.values.joinToString("\n") { "${it.platform}: ${it.handle} -> ${it.url}" }
            if (dump.isEmpty()) toast("Abhi koi ID list mein nahi hai")
            else { (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("OSINT", dump)); toast("All IDs copied!") }
        })
        adminBtns.addView(adminAction("CLEAR DATA", colCard, colAmber) {
            foundMap.clear(); renderResults(); webView.clearCache(true); CookieManager.getInstance().removeAllCookies(null); toast("Cache & results cleared")
        })
        adminBtns.addView(adminAction("SAVE & LOCK", colPink, Color.WHITE) {
            prefs.edit().putString("serpapi_key", apiKeyInput.text.toString().trim()).apply()
            isAdminUnlocked = false; adminPanel.visibility = View.GONE; adminBtn.text = "ADMIN"; toast("Admin locked")
        })
        adminPanel.addView(adminBtns)
        root.addView(adminPanel)

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        fun navTab(label: String, key: String): TextView = TextView(this).apply {
            text = label; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (key != "photo") leftMargin = dp(6) }
            setOnClickListener { switchPage(key) }
        }
        navPhotoBtn = navTab("1. PHOTO SCAN", "photo")
        navOsintBtn = navTab("2. NAME / ID OSINT", "osint")
        navWebBtn = navTab("3. LIVE SCANNER", "web")
        navRow.addView(navPhotoBtn); navRow.addView(navOsintBtn); navRow.addView(navWebBtn)
        root.addView(navRow)

        // PAGE 1: PHOTO SCAN + RESULTS
        pagePhoto = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        val uploadCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = cardBg(colSurface, colBorder, 16f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        previewImage = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)); scaleType = ImageView.ScaleType.CENTER_CROP
            background = cardBg(colCard, colCyan, 12f); setImageResource(android.R.drawable.ic_menu_gallery)
        }
        uploadCard.addView(previewImage)
        val stCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(8) }
        }
        statusText = TextView(this).apply { text = "Friend ki photo upload karein"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText) }
        stCol.addView(statusText)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true; visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(6) }
        }
        stCol.addView(progressBar)
        uploadCard.addView(stCol)
        uploadCard.addView(TextView(this).apply {
            text = "SELECT PHOTO"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
            background = cardBg(colCyan, colCyan, 10f); setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener { openGallery() }
        })
        pagePhoto.addView(uploadCard)

        val resCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = cardBg(colSurface, colBorder, 16f)
            setPadding(dp(12), dp(10), dp(12), dp(10)); layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        val resHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        resHead.addView(TextView(this).apply { text = "FOUND PROFILES"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colEmerald) })
        countBadge = TextView(this).apply {
            text = "0"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
            background = cardBg(colEmerald, colEmerald, 8f); setPadding(dp(7), dp(2), dp(7), dp(2))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
        }
        resHead.addView(countBadge)
        resHead.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        filterAllBtn = TextView(this).apply {
            text = "ALL APPS"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { onlyInstagram = false; updateFilterUI(); renderResults() }
        }
        filterInstaBtn = TextView(this).apply {
            text = "ONLY INSTA"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(5) }
            setOnClickListener { onlyInstagram = true; updateFilterUI(); renderResults() }
        }
        resHead.addView(filterAllBtn); resHead.addView(filterInstaBtn)
        resCard.addView(resHead)
        emptyResultsText = TextView(this).apply {
            text = "Abhi koi ID detect nahi hui. Photo upload karein ya Tab 2 (NAME / ID OSINT) se friend ka naam/handle search karein."
            textSize = 11f; setTextColor(colMuted); setPadding(0, dp(10), 0, dp(4))
        }
        resCard.addView(emptyResultsText)
        val sc = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(4) } }
        resultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sc.addView(resultsContainer); resCard.addView(sc)
        pagePhoto.addView(resCard)
        root.addView(pagePhoto)

        // PAGE 2: NAME & USERNAME OSINT FINDER
        pageOsint = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        val osintCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = cardBg(colSurface, colBorder, 16f); setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        osintCard.addView(TextView(this).apply {
            text = "SMART INSTAGRAM & MULTI-APP OSINT"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan)
        })
        osintCard.addView(TextView(this).apply {
            text = "Agar photo se ID na mile, toh friend ka Name + City ya koi guess Username daalein—yeh seedha Instagram aur social platforms scan karega."
            textSize = 11f; setTextColor(colMuted); setPadding(0, dp(4), 0, dp(8))
        })
        nameQueryInput = EditText(this).apply {
            hint = "Friend Name / Nickname (e.g. Rohan Verma)"; setHintTextColor(colMuted); setTextColor(colText); textSize = 13f
            background = cardBg(colBg, colBorder, 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
        }
        osintCard.addView(nameQueryInput)
        cityQueryInput = EditText(this).apply {
            hint = "City / School / Keyword (optional)"; setHintTextColor(colMuted); setTextColor(colText); textSize = 13f
            background = cardBg(colBg, colBorder, 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        osintCard.addView(cityQueryInput)
        osintCard.addView(Button(this).apply {
            text = "FIND BY NAME ON INSTA & ALL APPS"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
            background = cardBg(colCyan, colCyan, 10f); layoutParams = LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(8) }
            setOnClickListener { runNameOsint() }
        })
        handleGuessInput = EditText(this).apply {
            hint = "Guess Username (e.g. rohan_verma)"; setHintTextColor(colMuted); setTextColor(colText); textSize = 13f
            background = cardBg(colBg, colBorder, 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
        }
        osintCard.addView(handleGuessInput)
        osintCard.addView(Button(this).apply {
            text = "GENERATE & SCAN HANDLE VARIATIONS"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = cardBg(colPink, colPink, 10f); layoutParams = LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(8) }
            setOnClickListener { runHandleVariations() }
        })
        pageOsint.addView(osintCard)
        root.addView(pageOsint)

        // PAGE 3: LIVE MULTI-ENGINE WEB SCANNER
        pageWeb = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        val engRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun engTab(lbl: String, key: String): TextView = TextView(this).apply {
            text = lbl; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(8))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (key != "yandex") leftMargin = dp(6) }
            setOnClickListener { activeEngine = key; updateTabUI(); currentUploadedUrl?.let { loadEngine(key, it) } }
        }
        tabYandex = engTab("YANDEX FACE", "yandex"); tabGoogle = engTab("GOOGLE LENS", "google"); tabBing = engTab("BING VISUAL", "bing")
        engRow.addView(tabYandex); engRow.addView(tabGoogle); engRow.addView(tabBing)
        pageWeb.addView(engRow)

        val webWrap = FrameLayout(this).apply {
            background = cardBg(colSurface, colBorder, 14f); setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) }
        }
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1); setBackgroundColor(colBg)
            settings.apply {
                javaScriptEnabled = true; domStorageEnabled = true; loadWithOverviewMode = true; useWideViewPort = true
                builtInZoomControls = true; displayZoomControls = false; mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }
            CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "AndroidBridge"); webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url); injectExtractor()
                    view?.postDelayed({ injectExtractor() }, 2500L); view?.postDelayed({ injectExtractor() }, 5500L)
                }
            }
        }
        webWrap.addView(webView); pageWeb.addView(webWrap); root.addView(pageWeb)
        setContentView(root); switchPage("photo"); updateFilterUI(); updateTabUI()

        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val u: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (u != null) processPhotoUri(u)
        }
    }

    private fun promptAdminLock() {
        val input = EditText(this).apply {
            hint = "Enter Admin Password"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this).setTitle("ADMIN LOCK").setMessage("Enter password to unlock Admin Panel:")
            .setView(input).setPositiveButton("UNLOCK") { _, _ ->
                if (input.text.toString().trim() == ADMIN_PASS) {
                    isAdminUnlocked = true; adminPanel.visibility = View.VISIBLE; adminBtn.text = "ADMIN [OPEN]"
                    toast("Admin Unlocked")
                } else toast("Wrong Password!")
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun toggleAdminPanel() {
        adminPanel.visibility = if (adminPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun switchPage(page: String) {
        activePage = page
        pagePhoto.visibility = if (page == "photo") View.VISIBLE else View.GONE
        pageOsint.visibility = if (page == "osint") View.VISIBLE else View.GONE
        pageWeb.visibility = if (page == "web") View.VISIBLE else View.GONE
        listOf(navPhotoBtn to "photo", navOsintBtn to "osint", navWebBtn to "web").forEach { (tv, k) ->
            val act = page == k
            tv.background = cardBg(if (act) colCyan else colSurface, if (act) colCyan else colBorder, 10f)
            tv.setTextColor(if (act) Color.BLACK else colMuted)
        }
    }

    private fun updateFilterUI() {
        filterAllBtn.background = cardBg(if (!onlyInstagram) colCyan else colCard, colBorder, 8f)
        filterAllBtn.setTextColor(if (!onlyInstagram) Color.BLACK else colMuted)
        filterInstaBtn.background = cardBg(if (onlyInstagram) colPink else colCard, colBorder, 8f)
        filterInstaBtn.setTextColor(if (onlyInstagram) Color.WHITE else colMuted)
    }

    private fun updateTabUI() {
        listOf(tabYandex to "yandex", tabGoogle to "google", tabBing to "bing").forEach { (tv, k) ->
            val act = activeEngine == k
            tv.background = cardBg(if (act) colCard else colSurface, if (act) colCyan else colBorder, 10f)
            tv.setTextColor(if (act) colCyan else colMuted)
        }
    }

    private fun openGallery() {
        startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "Select Photo"), PICK_IMAGE_CODE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_CODE && resultCode == RESULT_OK) data?.data?.let { processPhotoUri(it) }
    }

    private fun processPhotoUri(uri: Uri) {
        switchPage("photo"); statusText.text = "Photo optimize aur upload ho rahi hai..."; progressBar.visibility = View.VISIBLE
        Thread {
            try {
                val raw = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("Photo read failed")
                val maxD = if (swStripMeta.isChecked) 960 else 1280
                val bmp = if (raw.width <= maxD && raw.height <= maxD) raw else {
                    val sc = maxD.toFloat() / maxOf(raw.width, raw.height).toFloat()
                    Bitmap.createScaledBitmap(raw, (raw.width * sc).toInt(), (raw.height * sc).toInt(), true)
                }
                runOnUiThread { previewImage.setImageBitmap(bmp) }
                val baos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                val imgUrl = uploadTempImage(baos.toByteArray()) ?: throw Exception("Upload failed - Internet check karein")
                currentUploadedUrl = imgUrl
                val key = apiKeyInput.text.toString().trim()
                if (key.isNotEmpty()) querySerpApi(imgUrl, key)
                runOnUiThread {
                    progressBar.visibility = View.GONE; statusText.text = "Scanning Yandex, Google Lens & Bing..."
                    applyUserAgent(); activeEngine = "yandex"; updateTabUI(); loadEngine("yandex", imgUrl)
                    if (swAutoCycle.isChecked) {
                        webView.postDelayed({ if (currentUploadedUrl == imgUrl) { activeEngine = "google"; updateTabUI(); loadEngine("google", imgUrl) } }, 7500L)
                        webView.postDelayed({ if (currentUploadedUrl == imgUrl) { activeEngine = "bing"; updateTabUI(); loadEngine("bing", imgUrl); statusText.text = "Scan complete! Upar results ya Tab 3 dekhein" } }, 15000L)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { progressBar.visibility = View.GONE; statusText.text = "Error: ${e.message}" }
            }
        }.start()
    }

    private fun runNameOsint() {
        val name = nameQueryInput.text.toString().trim()
        val city = cityQueryInput.text.toString().trim()
        if (name.isEmpty()) { toast("Pehle friend ka naam daalein"); return }
        val q = URLEncoder.encode("\"$name\" $city site:instagram.com", "UTF-8")
        applyUserAgent(); switchPage("web")
        webView.loadUrl("https://www.google.com/search?q=$q")
        toast("Instagram OSINT search chalu hai...")
    }

    private fun runHandleVariations() {
        val raw = handleGuessInput.text.toString().trim().removePrefix("@").lowercase().replace(" ", "_")
        if (raw.isEmpty()) { toast("Username daalein"); return }
        val variants = listOf(raw, "${raw}_", "_$raw", "${raw}.official", "its.$raw", "${raw}01", "${raw}_1")
        for (v in variants) {
            val u = "https://www.instagram.com/$v/"
            if (!foundMap.containsKey(u)) foundMap[u] = FoundProfile("IG", "@$v", u, "HandleGen")
        }
        renderResults(); switchPage("photo")
        toast("7 Instagram handle variations ready!")
    }

    private fun applyUserAgent() {
        webView.settings.userAgentString = if (swDesktopUa.isChecked)
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        else "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    private fun uploadTempImage(bytes: ByteArray): String? {
        try { val r = multipartPost("https://catbox.moe/user/api.php", "fileToUpload", "p.jpg", bytes, mapOf("reqtype" to "fileupload")); if (r.startsWith("http")) return r.trim() } catch (_: Exception) {}
        try { val r = multipartPost("https://tmpfiles.org/api/v1/upload", "file", "p.jpg", bytes, emptyMap()); return JSONObject(r).getJSONObject("data").getString("url").replace("https://tmpfiles.org/", "https://tmpfiles.org/dl/") } catch (_: Exception) {}
        try { val r = multipartPost("https://0x0.st", "file", "p.jpg", bytes, emptyMap()); if (r.startsWith("http")) return r.trim() } catch (_: Exception) {}
        return null
    }

    private fun multipartPost(ep: String, field: String, fn: String, bytes: ByteArray, fields: Map<String, String>): String {
        val b = "----Comatozz" + System.currentTimeMillis()
        val c = (URL(ep).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 20000
            setRequestProperty("User-Agent", "Mozilla/5.0"); setRequestProperty("Content-Type", "multipart/form-data; boundary=$b")
        }
        DataOutputStream(c.outputStream).use { out ->
            for ((k, v) in fields) out.writeBytes("--$b\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n")
            out.writeBytes("--$b\r\nContent-Disposition: form-data; name=\"$field\"; filename=\"$fn\"\r\nContent-Type: image/jpeg\r\n\r\n")
            out.write(bytes); out.writeBytes("\r\n--$b--\r\n")
        }
        return (if (c.responseCode in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
    }

    private fun querySerpApi(imgUrl: String, key: String) {
        try {
            val m = JSONObject(URL("https://serpapi.com/search.json?engine=google_lens&url=${URLEncoder.encode(imgUrl, "UTF-8")}&api_key=$key").readText()).optJSONArray("visual_matches") ?: return
            for (i in 0 until m.length()) extractFromText("${m.getJSONObject(i).optString("link")} ${m.getJSONObject(i).optString("title")}", "SerpApi")
            runOnUiThread { renderResults() }
        } catch (_: Exception) {}
    }

    private fun loadEngine(engine: String, imgUrl: String) {
        val enc = URLEncoder.encode(imgUrl, "UTF-8")
        webView.loadUrl(when (engine) {
            "google" -> "https://lens.google.com/uploadbyurl?url=$enc"
            "bing" -> "https://www.bing.com/images/search?view=detailv2&iss=sbi&q=imgurl:$enc"
            else -> "https://yandex.com/images/search?rpt=imageview&url=$enc"
        })
    }

    private fun injectExtractor() {
        val deep = if (swDeepDom.isChecked) "true" else "false"
        val js = "(function(){try{var f=[];var l=document.querySelectorAll('a[href]');for(var i=0;i<l.length;i++){f.push((l[i].href||'')+' '+(l[i].innerText||''));}if($deep){var m=document.querySelectorAll('meta[content]');for(var j=0;j<m.length;j++){f.push(m[j].content||'');}f.push(document.body?document.body.innerText.slice(0,20000):'');}AndroidBridge.onRawDump(JSON.stringify(f));}catch(e){}})();"
        webView.evaluateJavascript(js, null)
    }

    inner class JsBridge {
        @JavascriptInterface fun onRawDump(jsonStr: String) {
            try {
                val arr = JSONArray(jsonStr); var added = false
                for (i in 0 until arr.length()) if (extractFromText(arr.getString(i), activeEngine.uppercase())) added = true
                if (added) runOnUiThread { renderResults() }
            } catch (_: Exception) {}
        }
    }

    private fun extractFromText(blob: String, source: String): Boolean {
        var changed = false
        val igSkip = setOf("p", "reel", "reels", "explore", "accounts", "stories", "tv", "about", "legal", "developer", "directory", "web")
        Regex("""https?://(?:www\.)?instagram\.com/([a-zA-Z0-9._]{2,30})/?""").findAll(blob).forEach { m ->
            val u = m.groupValues[1].trimEnd('.')
            if (u.lowercase() !in igSkip) {
                val url = "https://www.instagram.com/$u/"
                if (!foundMap.containsKey(url)) { foundMap[url] = FoundProfile("IG", "@$u", url, source); changed = true }
            }
        }
        val rules = listOf(
            Triple("TH", Regex("""https?://(?:www\.)?threads\.net/@?([a-zA-Z0-9._]{2,30})"""), "https://www.threads.net/@"),
            Triple("FB", Regex("""https?://(?:www\.|m\.)?facebook\.com/([a-zA-Z0-9.]{3,50})"""), "https://www.facebook.com/"),
            Triple("X", Regex("""https?://(?:www\.)?(?:twitter\.com|x\.com)/([a-zA-Z0-9_]{2,20})"""), "https://x.com/"),
            Triple("YT", Regex("""https?://(?:www\.)?youtube\.com/(@[a-zA-Z0-9._-]{2,30})"""), "https://www.youtube.com/"),
            Triple("SC", Regex("""https?://(?:www\.)?snapchat\.com/add/([a-zA-Z0-9._-]{2,30})"""), "https://www.snapchat.com/add/"),
            Triple("TG", Regex("""https?://(?:t\.me|telegram\.me)/([a-zA-Z0-9_]{4,32})"""), "https://t.me/")
        )
        val skip = setOf("sharer", "share", "login", "help", "watch", "groups", "events", "marketplace", "photo", "photos", "home", "explore", "search", "intent", "settings")
        for ((tag, rx, pre) in rules) rx.findAll(blob).forEach { m ->
            val id = m.groupValues[1]
            if (id.lowercase() !in skip) {
                val url = "$pre$id"
                if (!foundMap.containsKey(url)) { foundMap[url] = FoundProfile(tag, if (id.startsWith("@")) id else "@$id", url, source); changed = true }
            }
        }
        return changed
    }

    private fun renderResults() {
        resultsContainer.removeAllViews()
        val list = foundMap.values.filter { !onlyInstagram || it.platform == "IG" }
        countBadge.text = "${list.size}"
        if (list.isEmpty()) { emptyResultsText.visibility = View.VISIBLE; return }
        emptyResultsText.visibility = View.GONE
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        for (item in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = cardBg(colCard, colBorder, 12f); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
            }
            val bc = if (item.platform == "IG") colPink else colCyan
            row.addView(TextView(this).apply {
                text = item.platform; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                setTextColor(if (item.platform == "IG") Color.WHITE else Color.BLACK)
                background = cardBg(bc, bc, 8f); layoutParams = LinearLayout.LayoutParams(dp(30), dp(26))
            })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8); rightMargin = dp(6) } }
            col.addView(TextView(this).apply { text = item.handle; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            col.addView(TextView(this).apply { text = "${item.source} • ${item.url}"; textSize = 9f; setTextColor(colMuted); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            row.addView(col)
            row.addView(TextView(this).apply {
                text = "COPY"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colText)
                background = cardBg(colBg, colBorder, 8f); setPadding(dp(8), dp(6), dp(8), dp(6))
                setOnClickListener { (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ID", item.handle)); toast("Copied ${item.handle}") }
            })
            row.addView(TextView(this).apply {
                text = "OPEN"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.BLACK)
                background = cardBg(colEmerald, colEmerald, 8f); setPadding(dp(9), dp(6), dp(9), dp(6))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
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
