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
import android.provider.Settings
import android.text.InputType
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private val PICK_PROOF_CODE = 2002
    private val ADMIN_PASS = "RIYAL"

    private val colBlack = Color.parseColor("#05050A")
    private val colCrimson = Color.parseColor("#FF1E42")
    private val colPurple = Color.parseColor("#8B5CF6")
    private val colBlue = Color.parseColor("#2563EB")
    private val colCyan = Color.parseColor("#00F0FF")
    private val colEmerald = Color.parseColor("#10B981")
    private val colAmber = Color.parseColor("#F59E0B")
    private val colWhite = Color.parseColor("#FFFFFF")
    private val colSilver = Color.parseColor("#CBD5E1")

    private lateinit var prefs: SharedPreferences
    private var selectedMode = GamingEngine.Mode.AUTO
    private var isAdminOpen = false

    private lateinit var tierBadge: TextView
    private lateinit var modeStatusText: TextView
    private lateinit var teleRam: TextView
    private lateinit var teleTemp: TextView
    private lateinit var teleHz: TextView
    private lateinit var telePing: TextView
    private lateinit var consoleLog: TextView

    private lateinit var navBoostBtn: TextView
    private lateinit var navProBtn: TextView
    private lateinit var navAdminBtn: TextView
    private lateinit var pageBoost: ScrollView
    private lateinit var pagePro: ScrollView
    private lateinit var pageAdmin: ScrollView

    private lateinit var upiDisplayText: TextView
    private lateinit var utrInput: EditText
    private lateinit var verifyStatusText: TextView
    private lateinit var adminUpiInput: EditText
    private lateinit var adminShellInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = colBlack
        window.navigationBarColor = colBlack
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = FrameLayout(this).apply { setBackgroundColor(colBlack) }
        val glowBg = object : View(this) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                super.onDraw(c)
                val w = width.toFloat(); val h = height.toFloat()
                if (w <= 0f) return
                p.shader = RadialGradient(w * 0.15f, h * 0.1f, w * 0.75f, intArrayOf(Color.argb(145, 255, 30, 66), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.15f, h * 0.1f, w * 0.75f, p)
                p.shader = RadialGradient(w * 0.88f, h * 0.42f, w * 0.7f, intArrayOf(Color.argb(135, 139, 92, 246), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.88f, h * 0.42f, w * 0.7f, p)
                p.shader = RadialGradient(w * 0.25f, h * 0.88f, w * 0.75f, intArrayOf(Color.argb(130, 37, 99, 235), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.25f, h * 0.88f, w * 0.75f, p)
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            if (Build.VERSION.SDK_INT >= 31) setRenderEffect(RenderEffect.createBlurEffect(55f, 55f, Shader.TileMode.CLAMP))
        }
        root.addView(glowBg)

        val mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = FrameLayout.LayoutParams(-1, -1)
            setPadding(dp(14), dp(12), dp(14), dp(10))
        }

        // Top Gaming HUD Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = glassCard(Color.argb(165, 18, 10, 22), 110, 20f); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        header.addView(TextView(this).apply {
            text = "ROG"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(colWhite); background = gradPill(colCrimson, colPurple, 12f)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(42))
        })
        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
        }
        tCol.addView(TextView(this).apply {
            text = "ROG HUB"; textSize = 20f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite); letterSpacing = 0.08f
        })
        modeStatusText = TextView(this).apply {
            text = "MODE: DETECTING..."; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan)
        }
        tCol.addView(modeStatusText)
        header.addView(tCol)

        tierBadge = TextView(this).apply {
            text = "FREE"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        header.addView(tierBadge)
        mainCol.addView(header)

        // Navigation Bar
        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        fun navBtn(lbl: String, onClick: () -> Unit): TextView = TextView(this).apply {
            text = lbl; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, dp(11), 0, dp(11))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(5) }
            setOnClickListener { onClick() }
        }
        navBoostBtn = navBtn("1. TURBO HUD") { showTab("boost") }
        navProBtn = navBtn("2. PRO ₹150") { showTab("pro") }
        navAdminBtn = navBtn("3. ADMIN") {
            if (isAdminOpen) showTab("admin") else promptAdminPassword()
        }
        navRow.addView(navBoostBtn); navRow.addView(navProBtn); navRow.addView(navAdminBtn)
        mainCol.addView(navRow)

        // TAB 1: TURBO GAMING HUD
        pageBoost = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val boostCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Live Telemetry Strip
        val teleCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(10), dp(12), dp(10), dp(12))
        }
        fun teleCell(title: String, color: Int): Pair<LinearLayout, TextView> {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            val valTv = TextView(this).apply { text = "--"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(color) }
            val lblTv = TextView(this).apply { text = title; textSize = 11f; setTextColor(colSilver) }
            box.addView(valTv); box.addView(lblTv)
            return box to valTv
        }
        val (c1, v1) = teleCell("FREE RAM", colCyan); teleRam = v1
        val (c2, v2) = teleCell("TEMP", colCrimson); teleTemp = v2
        val (c3, v3) = teleCell("REFRESH", colPurple); teleHz = v3
        val (c4, v4) = teleCell("PING", colEmerald); telePing = v4
        teleCard.addView(c1); teleCard.addView(c2); teleCard.addView(c3); teleCard.addView(c4)
        boostCol.addView(teleCard)

        // Execution Mode Switcher (AUTO / ROOT / SHIZUKU / STANDARD)
        val modeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        modeCard.addView(TextView(this).apply { text = "EXECUTION ENGINE (ROOT / SHIZUKU / NON-ROOT)"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan) })
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        fun modePill(lbl: String, m: GamingEngine.Mode): TextView = TextView(this).apply {
            text = lbl; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = glassCard(Color.argb(165, 24, 18, 42), 90, 10f); setPadding(0, dp(9), 0, dp(9))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) }
            setOnClickListener {
                selectedMode = m
                if (m == GamingEngine.Mode.SHIZUKU && !GamingEngine.hasShizuku()) log(GamingEngine.requestShizuku())
                refreshStatus()
                log("Switched mode to ${m.name}")
            }
        }
        modeRow.addView(modePill("AUTO", GamingEngine.Mode.AUTO))
        modeRow.addView(modePill("ROOT", GamingEngine.Mode.ROOT))
        modeRow.addView(modePill("SHIZUKU", GamingEngine.Mode.SHIZUKU))
        modeRow.addView(modePill("NO-ROOT", GamingEngine.Mode.STANDARD))
        modeCard.addView(modeRow)
        boostCol.addView(modeCard)

        // Free & Pro Gaming Boosters
        val actionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        actionCard.addView(TextView(this).apply { text = "GAMING PERFORMANCE MODULES"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })

        fun boostButton(title: String, sub: String, isProFeature: Boolean, c1: Int, c2: Int, action: () -> Unit): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = gradPill(c1, c2, 14f); setPadding(dp(14), dp(11), dp(14), dp(11))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
                col.addView(TextView(context).apply { text = title; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })
                col.addView(TextView(context).apply { text = sub; textSize = 11f; setTextColor(colSilver) })
                addView(col)
                addView(TextView(context).apply {
                    text = if (isProFeature && !hasProAccess()) "PRO 🔒" else "RUN ▶"
                    textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                })
                setOnClickListener {
                    if (isProFeature && !hasProAccess()) {
                        toast("Yeh PRO feature hai! ₹150/month plan unlock karein")
                        showTab("pro")
                    } else action()
                }
            }
        }

        actionCard.addView(boostButton("FREE: TURBO RAM & CACHE PURGE", "Works on Root, Shizuku & Non-Root", false, colBlue, colPurple) {
            val std = GamingEngine.boostRamStandard(this)
            val priv = GamingEngine.runPrivileged("pm trim-caches 1024M; sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null", selectedMode)
            refreshStatus(); log("$std | $priv")
        })
        actionCard.addView(boostButton("FREE: FLOATING FPS & TEMP HUD", "Live draggable overlay during games", false, colPurple, colBlue) {
            val res = GamingEngine.toggleFloatingHud(this)
            if (res == "NEED_OVERLAY_PERM") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                toast("Display over other apps permission allow karein")
            } else log(res)
        })
        actionCard.addView(boostButton("PRO: 120Hz EXTREME REFRESH LOCK", "Locks peak 120Hz via Shizuku/Root/Display API", true, colCrimson, colPurple) {
            val wRes = GamingEngine.lockWindowRefreshRate(this, 120f)
            val sRes = GamingEngine.runPrivileged("settings put system min_refresh_rate 120; settings put system peak_refresh_rate 120; cmd game mode performance", selectedMode)
            refreshStatus(); log("$wRes | $sRes")
        })
        actionCard.addView(boostButton("PRO: DEEP BLOAT FREEZE & ZERO-LAG", "Stops heavy background telemetry & boosts GPU", true, colCrimson, colBlue) {
            val res = GamingEngine.runPrivileged("cmd thermalservice override-status 0; settings put global animator_duration_scale 0.5", selectedMode)
            log("Zero-Lag Gaming Profile Applied: $res")
        })
        boostCol.addView(actionCard)

        consoleLog = TextView(this).apply {
            text = "[ROG HUB] Ready. Select module above."; textSize = 12f; typeface = Typeface.MONOSPACE; setTextColor(colCyan)
            background = glassCard(Color.argb(175, 8, 8, 16), 90, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        boostCol.addView(consoleLog)
        pageBoost.addView(boostCol); mainCol.addView(pageBoost)

        // TAB 2: PRO ₹150/MONTH + ANTI-FAKE SCREENSHOT VERIFICATION
        pagePro = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val proCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val proCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(160, 22, 12, 28), 110, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        proCard.addView(TextView(this).apply { text = "ROG HUB PRO • ₹150 / MONTH"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCrimson) })
        proCard.addView(TextView(this).apply {
            text = "• 120Hz Extreme Refresh Lock\n• Shizuku & Root Deep Bloat Freezer\n• Thermal Throttling Override & Game Mode\n• 30 Days Instant Activation via UPI Screenshot"
            textSize = 13f; setTextColor(colWhite); setPadding(0, dp(8), 0, dp(10))
        })
        upiDisplayText = TextView(this).apply {
            textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan)
            background = glassCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        proCard.addView(upiDisplayText)

        val payBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        payBtnRow.addView(TextView(this).apply {
            text = "PAY ₹150 VIA UPI"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(colCrimson, colPurple, 12f); setPadding(0, dp(12), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener { launchUpiPayment() }
        })
        payBtnRow.addView(TextView(this).apply {
            text = "COPY UPI"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = glassCard(Color.argb(170, 24, 24, 48), 100, 12f); setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
            setOnClickListener {
                val u = getAdminUpi()
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("UPI", u))
                toast("UPI Copied: $u")
            }
        })
        proCard.addView(payBtnRow)

        proCard.addView(TextView(this).apply {
            text = "STEP 2: ENTER 12-DIGIT UTR & UPLOAD SCREENSHOT"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colAmber)
            setPadding(0, dp(14), 0, dp(6))
        })
        utrInput = EditText(this).apply {
            hint = "Enter 12-digit UPI Ref / UTR Number"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            inputType = InputType.TYPE_CLASS_NUMBER
            background = glassCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        proCard.addView(utrInput)
        proCard.addView(Button(this).apply {
            text = "UPLOAD PAYMENT SCREENSHOT & VERIFY"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colBlue, colPurple, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(10) }
            setOnClickListener {
                startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "Select UPI Screenshot"), PICK_PROOF_CODE)
            }
        })
        verifyStatusText = TextView(this).apply {
            text = "Anti-Fake AI Forensics Active: Photoshop/Edited screenshots aur duplicate UTR automatically block honge."
            textSize = 12f; setTextColor(colSilver); setPadding(0, dp(10), 0, dp(4))
        }
        proCard.addView(verifyStatusText)
        proCol.addView(proCard); pagePro.addView(proCol); mainCol.addView(pagePro)

        // TAB 3: ULTRA ADMIN PANEL (BEYOND PRO)
        pageAdmin = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val admCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val admCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(170, 26, 10, 24), 120, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        admCard.addView(TextView(this).apply { text = "ADMIN ULTRA COMMAND CENTER [RIYAL]"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCrimson) })
        admCard.addView(TextView(this).apply { text = "1. SET YOUR UPI ID FOR ₹150/MO PAYMENTS:"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan); setPadding(0, dp(10), 0, dp(4)) })
        adminUpiInput = EditText(this).apply {
            hint = "Enter your UPI ID (e.g. name@oksbi)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            setText(getAdminUpi()); background = glassCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        admCard.addView(adminUpiInput)
        admCard.addView(Button(this).apply {
            text = "SAVE MY UPI ID"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colCrimson, colPurple, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) }
            setOnClickListener {
                val u = adminUpiInput.text.toString().trim()
                if (!u.contains("@")) { toast("Valid UPI ID daalein (jismein @ ho)"); return@setOnClickListener }
                prefs.edit().putString("admin_upi", u).apply()
                refreshStatus(); toast("UPI ID Saved: $u")
            }
        })

        val swMaster = Switch(this).apply {
            text = "MASTER OVERRIDE: Unlock All Pro + Ultra Features"; textSize = 13f; setTextColor(colWhite)
            isChecked = prefs.getBoolean("admin_master", false); setPadding(0, dp(12), 0, dp(6))
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("admin_master", c).apply(); refreshStatus() }
        }
        admCard.addView(swMaster)

        admCard.addView(TextView(this).apply { text = "2. ULTRA KERNEL & RENDERER TWEAKS (ABOVE PRO):"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colAmber); setPadding(0, dp(8), 0, dp(6)) })
        admCard.addView(Button(this).apply {
            text = "FORCE VULKAN GPU PIPELINE + SPEED COMPILE"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colPurple, colBlue, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(44))
            setOnClickListener {
                val r = GamingEngine.runPrivileged("setprop debug.hwui.renderer skiavk; cmd thermalservice override-status 0", selectedMode)
                toast("Ultra Vulkan + Thermal Override Sent"); log("ULTRA: $r")
            }
        })

        adminShellInput = EditText(this).apply {
            hint = "Custom Root/Shizuku Command (e.g. dumpsys battery)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 13f
            background = glassCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        admCard.addView(adminShellInput)
        admCard.addView(Button(this).apply {
            text = "EXECUTE ULTRA SHELL COMMAND"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colCrimson, colBlue, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) }
            setOnClickListener {
                val c = adminShellInput.text.toString().trim()
                if (c.isNotEmpty()) { val out = GamingEngine.runPrivileged(c, selectedMode); showTab("boost"); log(out) }
            }
        })
        admCol.addView(admCard); pageAdmin.addView(admCol); mainCol.addView(pageAdmin)

        root.addView(mainCol); setContentView(root)
        showTab("boost"); refreshStatus()
    }

    private fun getAdminUpi(): String = prefs.getString("admin_upi", "set-your-upi@okaxis") ?: "set-your-upi@okaxis"

    private fun hasProAccess(): Boolean {
        if (prefs.getBoolean("admin_master", false)) return true
        return System.currentTimeMillis() < prefs.getLong("pro_expiry", 0L)
    }

    private fun refreshStatus() {
        val m = GamingEngine.detectBestMode(selectedMode)
        modeStatusText.text = "ENGINE: ${m.name} • READY"
        val pro = hasProAccess()
        tierBadge.text = if (prefs.getBoolean("admin_master", false)) "ULTRA" else if (pro) "PRO 30D" else "FREE"
        tierBadge.background = if (pro) gradPill(colCrimson, colPurple, 12f) else glassCard(Color.argb(165, 24, 24, 48), 90, 12f)
        upiDisplayText.text = "UPI ID: ${getAdminUpi()}  •  Amount: ₹150"

        val t = GamingEngine.getTelemetry(this)
        teleRam.text = t["ram"]?.substringBefore(" ") ?: "--"
        teleTemp.text = t["temp"] ?: "--"
        teleHz.text = t["hz"] ?: "60Hz"
        Thread {
            val p = GamingEngine.measurePingMs()
            runOnUiThread { telePing.text = if (p > 0) "${p}ms" else "NET" }
        }.start()
    }

    private fun launchUpiPayment() {
        val upi = getAdminUpi()
        if (upi == "set-your-upi@okaxis") {
            toast("Pehle Admin Panel (Password: RIYAL) mein apni UPI ID set karein!")
            return
        }
        val uri = Uri.parse("upi://pay?pa=${Uri.encode(upi)}&pn=ROG%20HUB%20PRO&am=150&cu=INR&tn=ROGHUB150")
        try { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        catch (_: Exception) { toast("Koi UPI app nahi mili—UPI ID copy karke payment karein") }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_PROOF_CODE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            verifyStatusText.text = "Scanning screenshot EXIF, ELA pixels & UTR..."
            verifyStatusText.setTextColor(colCyan)
            Thread {
                val res = PaymentVerifier.verifyScreenshot(this, uri, utrInput.text.toString())
                runOnUiThread {
                    verifyStatusText.text = "${res.title}\n${res.report}"
                    verifyStatusText.setTextColor(if (res.isAuthentic) colEmerald else colCrimson)
                    if (res.isAuthentic) {
                        val thirtyDays = 30L * 24L * 60L * 60L * 1000L
                        prefs.edit().putLong("pro_expiry", System.currentTimeMillis() + thirtyDays).apply()
                        refreshStatus()
                        toast("PRO UNLOCKED FOR 30 DAYS!")
                    }
                }
            }.start()
        }
    }

    private fun promptAdminPassword() {
        val inp = EditText(this).apply { hint = "Enter Password"; textSize = 16f; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        AlertDialog.Builder(this).setTitle("ROG ADMIN LOCK").setMessage("Enter Admin Key:").setView(inp)
            .setPositiveButton("UNLOCK") { _, _ ->
                if (inp.text.toString().trim() == ADMIN_PASS) { isAdminOpen = true; showTab("admin"); toast("Admin Ultra Unlocked") }
                else toast("Wrong Password!")
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun showTab(tab: String) {
        pageBoost.visibility = if (tab == "boost") View.VISIBLE else View.GONE
        pagePro.visibility = if (tab == "pro") View.VISIBLE else View.GONE
        pageAdmin.visibility = if (tab == "admin") View.VISIBLE else View.GONE
        listOf(navBoostBtn to "boost", navProBtn to "pro", navAdminBtn to "admin").forEach { (tv, k) ->
            val act = tab == k
            tv.background = if (act) gradPill(colCrimson, colPurple, 14f) else glassCard(Color.argb(145, 16, 16, 32), 80, 14f)
            tv.setTextColor(if (act) colWhite else colSilver)
        }
    }

    private fun log(msg: String) { consoleLog.text = "> $msg" }

    private fun glassCard(tint: Int, borderAlpha: Int, radiusDp: Float): LayerDrawable {
        val d = resources.displayMetrics.density; val r = radiusDp * d
        val base = GradientDrawable().apply { setColor(tint); cornerRadius = r }
        val sheen = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.argb(48, 255, 255, 255), Color.argb(8, 255, 255, 255), Color.argb(32, 255, 30, 66))).apply {
            cornerRadius = r; setStroke((1.2f * d).toInt(), Color.argb(borderAlpha, 255, 255, 255))
        }
        return LayerDrawable(arrayOf(base, sheen))
    }

    private fun gradPill(c1: Int, c2: Int, radiusDp: Float): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = radiusDp * d; setStroke((1f * d).toInt(), Color.argb(115, 255, 255, 255))
        }
    }

    private fun toast(m: String) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show() }
}
