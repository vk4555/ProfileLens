package com.local.profilelens

import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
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

    private val colBlack = Color.parseColor("#040409")
    private val colPurple = Color.parseColor("#8B5CF6")
    private val colBlue = Color.parseColor("#2563EB")
    private val colSkyBlue = Color.parseColor("#38BDF8")
    private val colRed = Color.parseColor("#EF4444")
    private val colCrimson = Color.parseColor("#DC2626")
    private val colWhite = Color.parseColor("#FFFFFF")
    private val colSilver = Color.parseColor("#CBD5E1")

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = colBlack
        window.navigationBarColor = colBlack
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("comatozz_finder", Context.MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = FrameLayout(this).apply { setBackgroundColor(colBlack) }

        val glowBg = object : View(this) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat(); val h = height.toFloat()
                if (w <= 0f || h <= 0f) return
                p.shader = RadialGradient(w * 0.15f, h * 0.12f, w * 0.72f, intArrayOf(Color.argb(135, 139, 92, 246), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(w * 0.15f, h * 0.12f, w * 0.72f, p)
                p.shader = RadialGradient(w * 0.88f, h * 0.45f, w * 0.68f, intArrayOf(Color.argb(125, 37, 99, 235), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(w * 0.88f, h * 0.45f, w * 0.68f, p)
                p.shader = RadialGradient(w * 0.25f, h * 0.86f, w * 0.72f, intArrayOf(Color.argb(120, 239, 68, 68), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(w * 0.25f, h * 0.86f, w * 0.72f, p)
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            if (Build.VERSION.SDK_INT >= 31) {
                setRenderEffect(RenderEffect.createBlurEffect(55f, 55f, Shader.TileMode.CLAMP))
            }
        }
        root.addView(glowBg)

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            setPadding(dp(14), dp(12), dp(14), dp(10))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = glassCard(Color.argb(145, 16, 14, 30), 95, 22f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        header.addView(TextView(this).apply {
            text = "CF"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(colWhite); background = gradPill(colPurple, colBlue, 13f)
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        })
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
        }
        titleCol.addView(TextView(this).apply {
            text = "COMATOZZ FINDER"; textSize = 19f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(colWhite); letterSpacing = 0.05f
        })
        titleCol.addView(TextView(this).apply {
            text = "iOS Liquid Glass • OSINT Engine"; textSize = 12f; setTextColor(colSkyBlue)
        })
        header.addView(titleCol)
        adminBtn = TextView(this).apply {
            text = "ADMIN"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colRed, colPurple, 14f); setPadding(dp(14), dp(9), dp(14), dp(9))
            setOnClickListener { if (isAdminUnlocked) toggleAdminPanel() else promptAdminLock() }
        }
        header.addView(adminBtn)
        mainCol.addView(header)

        adminPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            background = glassCard(Color.argb(175, 24, 12, 32), 115, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        adminPanel.addView(TextView(this).apply {
            text = "ADMIN GLASS PANEL [UNLOCKED]"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colRed)
        })
        fun makeSwitch(label: String, key: String, def: Boolean): Switch = Switch(this).apply {
            text = label; textSize = 14f; setTextColor(colWhite); isChecked = prefs.getBoolean(key, def)
            setPadding(0, dp(6), 0, dp(6))
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean(key, c).apply() }
        }
        swDeepDom = makeSwitch("Deep DOM & Meta Handle Scraper", "deep_dom", true)
        swAutoCycle = makeSwitch("Auto-Cycle Yandex + Google + Bing", "auto_cycle", true)
        swDesktopUa = makeSwitch("Desktop Stealth User-Agent Mode", "desktop_ua", true)
        swStripMeta = makeSwitch("Strip Photo EXIF & Auto-Optimize", "strip_meta", true)
        adminPanel.addView(swDeepDom); adminPanel.addView(swAutoCycle); adminPanel.addView(swDesktopUa); adminPanel.addView(swStripMeta)

        apiKeyInput = EditText(this).apply {
            hint = "Optional SerpApi Key (JSON Lens)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("serpapi_key", ""))
            background = glassCard(Color.argb(150, 8, 10, 20), 75, 13f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        adminPanel.addView(apiKeyInput)

        val adminBtns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        fun adminAction(txt: String, c1: Int, c2: Int, onClick: () -> Unit): TextView = TextView(this).apply {
            text = txt; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(c1, c2, 12f); setPadding(0, dp(10), 0, dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(5) }
            setOnClickListener { onClick() }
        }
        adminBtns.addView(adminAction("EXPORT IDs", colBlue, colPurple) {
            val dump = foundMap.values.joinToString("\n") { "${it.platform}: ${it.handle} -> ${it.url}" }
            if (dump.isEmpty()) toast("Abhi koi ID list mein nahi hai")
            else { (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("OSINT", dump)); toast("All IDs copied!") }
        })
        adminBtns.addView(adminAction("CLEAR", colPurple, colBlue) {
            foundMap.clear(); renderResults(); webView.clearCache(true); CookieManager.getInstance().removeAllCookies(null); toast("Cache & results cleared")
        })
        adminBtns.addView(adminAction("LOCK", colRed, colCrimson) {
            prefs.edit().putString("serpapi_key", apiKeyInput.text.toString().trim()).apply()
            isAdminUnlocked = false; adminPanel.visibility = View.GONE; adminBtn.text = "ADMIN"; toast("Admin locked")
        })
        adminPanel.addView(adminBtns)
        mainCol.addView(adminPanel)

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        fun navTab(label: String, key: String): TextView = TextView(this).apply {
            text = label; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, dp(11), 0, dp(11))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (key != "photo") leftMargin = dp(7) }
            setOnClickListener { switchPage(key) }
        }
        navPhotoBtn = navTab("1. PHOTO", "photo")
        navOsintBtn = navTab("2. OSINT ID", "osint")
        navWebBtn = navTab("3. SCANNER", "web")
        navRow.addView(navPhotoBtn); navRow.addView(navOsintBtn); navRow.addView(navWebBtn)
        mainCol.addView(navRow)

        pagePhoto = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) }
        }
        val uploadCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = glassCard(Color.argb(145, 16, 18, 36), 95, 22f); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        previewImage = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(66), dp(66)); scaleType = ImageView.ScaleType.CENTER_CROP
            background = glassCard(Color.argb(170, 10, 12, 24), 110, 16f); setImageResource(android.R.drawable.ic_menu_gallery)
        }
        uploadCard.addView(previewImage)
        val stCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12); rightMargin = dp(10) }
        }
        statusText = TextView(this).apply { text = "Friend ki photo select karein"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) }
        stCol.addView(statusText)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true; visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, dp(7)).apply { topMargin = dp(8) }
        }
        stCol.addView(progressBar)
        uploadCard.addView(stCol)
        uploadCard.addView(TextView(this).apply {
            text = "UPLOAD"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colBlue, colPurple, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
            setOnClickListener { openGallery() }
        })
        pagePhoto.addView(uploadCard)

        val resCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(138, 12, 14, 28), 90, 22f)
            setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) }
        }
        val resHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        resHead.addView(TextView(this).apply { text = "FOUND PROFILES"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })
        countBadge = TextView(this).apply {
            text = "0"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colPurple, colBlue, 10f); setPadding(dp(9), dp(3), dp(9), dp(3))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
        }
        resHead.addView(countBadge)
        resHead.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        filterAllBtn = TextView(this).apply {
            text = "ALL"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(11), dp(6), dp(11), dp(6))
            setOnClickListener { onlyInstagram = false; updateFilterUI(); renderResults() }
        }
        filterInstaBtn = TextView(this).apply {
            text = "INSTA"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(11), dp(6), dp(11), dp(6))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
            setOnClickListener { onlyInstagram = true; updateFilterUI(); renderResults() }
        }
        resHead.addView(filterAllBtn); resHead.addView(filterInstaBtn)
        resCard.addView(resHead)
        emptyResultsText = TextView(this).apply {
            text = "Photo upload karein ya Tab 2 (OSINT ID) mein friend ka naam/handle daal kar search karein."
            textSize = 14f; setTextColor(colSilver); setPadding(0, dp(14), 0, dp(6))
        }
        resCard.addView(emptyResultsText)
        val sc = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) } }
        resultsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sc.addView(resultsContainer); resCard.addView(sc)
        pagePhoto.addView(resCard)
        mainCol.addView(pagePhoto)

        pageOsint = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) }
        }
        val osintCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(145, 16, 16, 34), 95, 22f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        osintCard.addView(TextView(this).apply {
            text = "INSTAGRAM & SOCIAL OSINT"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
        })
        nameQueryInput = EditText(this).apply {
            hint = "Friend Name / Nickname"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            background = glassCard(Color.argb(155, 8, 10, 20), 80, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        osintCard.addView(nameQueryInput)
        cityQueryInput = EditText(this).apply {
            hint = "City / School (optional)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            background = glassCard(Color.argb(155, 8, 10, 20), 80, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        osintCard.addView(cityQueryInput)
        osintCard.addView(Button(this).apply {
            text = "SEARCH BY NAME"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colBlue, colPurple, 14f); layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(10) }
            setOnClickListener { runNameOsint() }
        })
        handleGuessInput = EditText(this).apply {
            hint = "Guess Username (e.g. rohan_verma)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            background = glassCard(Color.argb(155, 8, 10, 20), 80, 14f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        osintCard.addView(handleGuessInput)
        osintCard.addView(Button(this).apply {
            text = "GENERATE INSTA HANDLES"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colRed, colPurple, 14f); layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(10) }
            setOnClickListener { runHandleVariations() }
        })
        pageOsint.addView(osintCard); mainCol.addView(pageOsint)

        pageWeb = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) }
        }
        val engRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun engTab(lbl: String, key: String): TextView = TextView(this).apply {
            text = lbl; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (key != "yandex") leftMargin = dp(6) }
            setOnClickListener { activeEngine = key; updateTabUI(); currentUploadedUrl?.let { loadEngine(key, it) } }
        }
        tabYandex = engTab("YANDEX", "yandex"); tabGoogle = engTab("GOOGLE", "google"); tabBing = engTab("BING", "bing")
        engRow.addView(tabYandex); engRow.addView(tabGoogle); engRow.addView(tabBing)
        pageWeb.addView(engRow)

        val webWrap = FrameLayout(this).apply {
            background = glassCard(Color.argb(150, 12, 14, 28), 95, 18f); setPadding(dp(3), dp(3), dp(3), dp(3))
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) }
        }
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1); setBackgroundColor(colBlack)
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
        webWrap.addView(webView); pageWeb.addView(webWrap); mainCol.addView(pageWeb)
        root.addView(mainCol)
        setContentView(root); switchPage("photo"); updateFilterUI(); updateTabUI()

        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val u: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (u != null) processPhotoUri(u)
        }
    }

    private fun promptAdminLock() {
        val input = EditText(this).apply {
            hint = "Enter Admin Password"; textSize = 16f; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this).setTitle("ADMIN GLASS LOCK").setMessage("Enter password to unlock Admin Panel:")
            .setView(input).setPositiveButton("UNLOCK") { _, _ ->
                if (input.text.toString().trim() == ADMIN_PASS) {
                    isAdminUnlocked = true; adminPanel.visibility = View.VISIBLE; adminBtn.text = "OPEN"
                    toast("Admin Unlocked")
                } else toast("Wrong Password!")
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun toggleAdminPanel() {
        adminPanel.visibility = if (adminPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun switchPage(page: String) {
        pagePhoto.visibility = if (page == "photo") View.VISIBLE else View.GONE
        pageOsint.visibility = if (page == "osint") View.VISIBLE else View.GONE
        pageWeb.visibility = if (page == "web") View.VISIBLE else View.GONE
        listOf(navPhotoBtn to "photo", navOsintBtn to "osint", navWebBtn to "web").forEach { (tv, k) ->
            val act = page == k
            tv.background = if (act) gradPill(colPurple, colBlue, 14f) else glassCard(Color.argb(135, 16, 18, 34), 75, 14f)
            tv.setTextColor(if (act) colWhite else colSilver)
        }
    }

    private fun updateFilterUI() {
        filterAllBtn.background = if (!onlyInstagram) gradPill(colBlue, colPurple, 10f) else glassCard(Color.argb(140, 16, 18, 34), 70, 10f)
        filterAllBtn.setTextColor(if (!onlyInstagram) colWhite else colSilver)
        filterInstaBtn.background = if (onlyInstagram) gradPill(colRed, colPurple, 10f) else glassCard(Color.argb(140, 16, 18, 34), 70, 10f)
        filterInstaBtn.setTextColor(if (onlyInstagram) colWhite else colSilver)
    }

    private fun updateTabUI() {
        listOf(tabYandex to "yandex", tabGoogle to "google", tabBing to "bing").forEach { (tv, k) ->
            val act = activeEngine == k
            tv.background = if (act) gradPill(colBlue, colPurple, 12f) else glassCard(Color.argb(135, 16, 18, 34), 75, 12f)
            tv.setTextColor(if (act) colWhite else colSilver)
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
        switchPage("photo"); statusText.text = "Photo upload ho rahi hai..."; progressBar.visibility = View.VISIBLE
        Thread {
            try {
                val decoded = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("Photo read failed")
                val raw = cropFaceOnly(decoded)
                val maxD = if (swStripMeta.isChecked) 900 else 1280
                val bmp = if (raw.width <= maxD && raw.height <= maxD) raw else {
                    val sc = maxD.toFloat() / maxOf(raw.width, raw.height).toFloat()
                    Bitmap.createScaledBitmap(raw, (raw.width * sc).toInt(), (raw.height * sc).toInt(), true)
                }
                runOnUiThread { previewImage.setImageBitmap(bmp) }
                val baos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                val imgUrl = uploadTempImage(baos.toByteArray()) ?: throw Exception("Upload failed - Net check karein")
                currentUploadedUrl = imgUrl
                val key = apiKeyInput.text.toString().trim()
                if (key.isNotEmpty()) querySerpApi(imgUrl, key)
                runOnUiThread {
                    progressBar.visibility = View.GONE; statusText.text = "Scanning Yandex, Google & Bing..."
                    applyUserAgent(); activeEngine = "yandex"; updateTabUI(); loadEngine("yandex", imgUrl)
                    if (swAutoCycle.isChecked) {
                        webView.postDelayed({ if (currentUploadedUrl == imgUrl) { activeEngine = "google"; updateTabUI(); loadEngine("google", imgUrl) } }, 7500L)
                        webView.postDelayed({ if (currentUploadedUrl == imgUrl) { activeEngine = "bing"; updateTabUI(); loadEngine("bing", imgUrl); statusText.text = "Scan complete! Results dekhein" } }, 15000L)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { progressBar.visibility = View.GONE; statusText.text = "Error: ${e.message}" }
            }
        }.start()
    }

    private fun cropFaceOnly(src: Bitmap): Bitmap {
        try {
            val evenW = if (src.width % 2 == 0) src.width else src.width - 1
            if (evenW < 20 || src.height < 20) return src
            val rgb = Bitmap.createBitmap(evenW, src.height, Bitmap.Config.RGB_565)
            Canvas(rgb).drawBitmap(src, 0f, 0f, null)
            val faces = arrayOfNulls<android.media.FaceDetector.Face>(1)
            val found = android.media.FaceDetector(evenW, src.height, 1).findFaces(rgb, faces)
            if (found > 0 && faces[0] != null) {
                val mid = PointF()
                faces[0]!!.getMidPoint(mid)
                val pad = faces[0]!!.eyesDistance() * 2.1f
                val l = maxOf(0, (mid.x - pad).toInt())
                val t = maxOf(0, (mid.y - pad * 1.15f).toInt())
                val r = minOf(src.width, (mid.x + pad).toInt())
                val b = minOf(src.height, (mid.y + pad * 1.25f).toInt())
                if (r - l > 40 && b - t > 40) return Bitmap.createBitmap(src, l, t, r - l, b - t)
            }
        } catch (_: Exception) {}
        return src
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
        toast("7 Instagram handles generated!")
    }

    private fun applyUserAgent() {
        webView.settings.userAgentString = if (swDesktopUa.isChecked)
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        else "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    private fun uploadTempImage(bytes: ByteArray): String? {
        try { val r = multipartPost("https://tmpfiles.org/api/v1/upload", "file", "p.jpg", bytes, emptyMap()); return JSONObject(r).getJSONObject("data").getString("url").replace("https://tmpfiles.org/", "https://tmpfiles.org/dl/") } catch (_: Exception) {}
        try { val r = multipartPost("https://uguu.se/upload", "files[]", "p.jpg", bytes, emptyMap()); return JSONObject(r).getJSONArray("files").getJSONObject(0).getString("url") } catch (_: Exception) {}
        try { val r = multipartPost("https://catbox.moe/user/api.php", "fileToUpload", "p.jpg", bytes, mapOf("reqtype" to "fileupload")); if (r.startsWith("http")) return r.trim() } catch (_: Exception) {}
        try { val r = multipartPost("https://0x0.st", "file", "p.jpg", bytes, emptyMap()); if (r.startsWith("http")) return r.trim() } catch (_: Exception) {}
        return null
    }

    private fun multipartPost(ep: String, field: String, fn: String, bytes: ByteArray, fields: Map<String, String>): String {
        val b = "----Comatozz" + System.currentTimeMillis()
        val c = (URL(ep).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 9000; readTimeout = 12000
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
                background = glassCard(Color.argb(155, 18, 20, 40), 95, 16f); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            }
            val badgeBg = if (item.platform == "IG") gradPill(colRed, colPurple, 10f) else gradPill(colBlue, colPurple, 10f)
            row.addView(TextView(this).apply {
                text = item.platform; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                setTextColor(colWhite); background = badgeBg; layoutParams = LinearLayout.LayoutParams(dp(36), dp(32))
            })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(8) } }
            col.addView(TextView(this).apply { text = item.handle; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            col.addView(TextView(this).apply { text = "${item.source} • ${item.url}"; textSize = 11f; setTextColor(colSilver); maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
            row.addView(col)
            row.addView(TextView(this).apply {
                text = "COPY"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                background = glassCard(Color.argb(165, 28, 30, 56), 100, 10f); setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener { (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ID", item.handle)); toast("Copied ${item.handle}") }
            })
            row.addView(TextView(this).apply {
                text = "OPEN"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                background = gradPill(colBlue, colPurple, 10f); setPadding(dp(11), dp(8), dp(11), dp(8))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
                setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) }
            })
            resultsContainer.addView(row)
        }
    }

    private fun glassCard(tint: Int, borderAlpha: Int, radiusDp: Float): LayerDrawable {
        val d = resources.displayMetrics.density
        val r = radiusDp * d
        val base = GradientDrawable().apply { setColor(tint); cornerRadius = r }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(46, 255, 255, 255), Color.argb(6, 255, 255, 255), Color.argb(26, 139, 92, 246))
        ).apply {
            cornerRadius = r
            setStroke((1.2f * d).toInt(), Color.argb(borderAlpha, 255, 255, 255))
        }
        return LayerDrawable(arrayOf(base, sheen))
    }

    private fun gradPill(c1: Int, c2: Int, radiusDp: Float): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = radiusDp * d
            setStroke((1f * d).toInt(), Color.argb(105, 255, 255, 255))
        }
    }

    private fun toast(msg: String) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
}
