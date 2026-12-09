package com.local.profilelens

import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.ApplicationInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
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
    private val colSilver = Color.parseColor("#E2E8F0")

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
    private lateinit var gamesContainer: LinearLayout
    private lateinit var emptyGamesText: TextView

    private lateinit var navBoostBtn: TextView
    private lateinit var navProBtn: TextView
    private lateinit var navAdminBtn: TextView
    private lateinit var pageBoost: ScrollView
    private lateinit var pagePro: ScrollView
    private lateinit var pageAdmin: ScrollView

    private lateinit var redeemInput: EditText
    private lateinit var upiDisplayText: TextView
    private lateinit var utrInput: EditText
    private lateinit var verifyStatusText: TextView
    private lateinit var adminUpiInput: EditText
    private lateinit var generatedCodeText: TextView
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

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = glassCard(Color.argb(165, 18, 10, 22), 110, 20f); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        header.addView(TextView(this).apply {
            text = "ROG"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(colWhite); background = gradPill(colCrimson, colPurple, 12f)
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(46))
        })
        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
        }
        tCol.addView(TextView(this).apply {
            text = "ROG HUB"; textSize = 22f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite); letterSpacing = 0.08f
        })
        modeStatusText = TextView(this).apply {
            text = "ENGINE: DETECTING..."; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan)
        }
        tCol.addView(modeStatusText)
        header.addView(tCol)

        tierBadge = TextView(this).apply {
            text = "FREE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            setPadding(dp(13), dp(9), dp(13), dp(9))
        }
        header.addView(tierBadge)
        mainCol.addView(header)

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        fun navBtn(lbl: String, onClick: () -> Unit): TextView = TextView(this).apply {
            text = lbl; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(5) }
            setOnClickListener { onClick() }
        }
        navBoostBtn = navBtn("1. GAME HUB") { showTab("boost") }
        navProBtn = navBtn("2. PRO ₹150") { showTab("pro") }
        navAdminBtn = navBtn("3. ADMIN") { if (isAdminOpen) showTab("admin") else promptAdminPassword() }
        navRow.addView(navBoostBtn); navRow.addView(navProBtn); navRow.addView(navAdminBtn)
        mainCol.addView(navRow)

        pageBoost = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val boostCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Telemetry Strip
        val teleCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(10), dp(12), dp(10), dp(12))
        }
        fun teleCell(title: String, color: Int): Pair<LinearLayout, TextView> {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            val valTv = TextView(this).apply { text = "--"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(color) }
            val lblTv = TextView(this).apply { text = title; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colSilver) }
            box.addView(valTv); box.addView(lblTv)
            return box to valTv
        }
        val (c1, v1) = teleCell("FREE RAM", colCyan); teleRam = v1
        val (c2, v2) = teleCell("TEMP", colCrimson); teleTemp = v2
        val (c3, v3) = teleCell("REFRESH", colPurple); teleHz = v3
        val (c4, v4) = teleCell("PING", colEmerald); telePing = v4
        teleCard.addView(c1); teleCard.addView(c2); teleCard.addView(c3); teleCard.addView(c4)
        boostCol.addView(teleCard)

        // MY GAME SPACE (ADD GAME + BOOST LAUNCH)
        val gameSpaceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(155, 16, 14, 32), 100, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        val gsHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        gsHead.addView(TextView(this).apply {
            text = "MY GAME SPACE"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        gsHead.addView(TextView(this).apply {
            text = "+ ADD GAME"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colEmerald, colBlue, 12f); setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { openAddGameDialog() }
        })
        gameSpaceCard.addView(gsHead)
        emptyGamesText = TextView(this).apply {
            text = "Koi game add nahi hai. '+ ADD GAME' par tap karke Free Fire, BGMI ya koi bhi game jodein."
            textSize = 13f; setTextColor(colSilver); setPadding(0, dp(8), 0, dp(2))
        }
        gameSpaceCard.addView(emptyGamesText)
        gamesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        gameSpaceCard.addView(gamesContainer)
        boostCol.addView(gameSpaceCard)

        // Execution Mode Switcher
        val modeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        modeCard.addView(TextView(this).apply { text = "EXECUTION ENGINE (ROOT / SHIZUKU / NON-ROOT)"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan) })
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        fun modePill(lbl: String, m: GamingEngine.Mode): TextView = TextView(this).apply {
            text = lbl; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = glassCard(Color.argb(165, 24, 18, 42), 90, 10f); setPadding(0, dp(10), 0, dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) }
            setOnClickListener {
                selectedMode = m
                if (m == GamingEngine.Mode.SHIZUKU && !GamingEngine.hasShizuku()) log(GamingEngine.requestShizuku())
                refreshStatus(); log("Engine set to ${m.name}")
            }
        }
        modeRow.addView(modePill("AUTO", GamingEngine.Mode.AUTO))
        modeRow.addView(modePill("ROOT", GamingEngine.Mode.ROOT))
        modeRow.addView(modePill("SHIZUKU", GamingEngine.Mode.SHIZUKU))
        modeRow.addView(modePill("NO-ROOT", GamingEngine.Mode.STANDARD))
        modeCard.addView(modeRow)
        boostCol.addView(modeCard)

        // Free & Pro Performance Modules
        val actionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(150, 14, 14, 28), 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        actionCard.addView(TextView(this).apply { text = "GAMING BOOSTERS & TWEAKS"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })

        fun boostButton(title: String, sub: String, isProFeature: Boolean, c1: Int, c2: Int, action: () -> Unit): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = gradPill(c1, c2, 14f); setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) }
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) } }
                col.addView(TextView(context).apply { text = title; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })
                col.addView(TextView(context).apply { text = sub; textSize = 13f; setTextColor(colSilver) })
                addView(col)
                addView(TextView(context).apply {
                    text = if (isProFeature && !hasProAccess()) "PRO 🔒" else "RUN ▶"
                    textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                })
                setOnClickListener {
                    if (isProFeature && !hasProAccess()) {
                        toast("Yeh VIP PRO feature hai! ₹150/month ya Gift Code se unlock karein")
                        showTab("pro")
                    } else action()
                }
            }
        }

        // 5 SOLID FREE OPTIONS
        actionCard.addView(boostButton("FREE: TURBO RAM & CACHE CLEANER", "Background apps & junk cache flush", false, colBlue, colPurple) {
            val std = GamingEngine.boostRamStandard(this)
            val priv = GamingEngine.runPrivileged("pm trim-caches 1024M; sync; echo 3 > /proc/sys/vm/drop_caches ", selectedMode)
            refreshStatus(); log("$std | $priv")
        })
        actionCard.addView(boostButton("FREE: FLOATING FPS & TEMP HUD", "Live draggable overlay during games", false, colPurple, colBlue) {
            val res = GamingEngine.toggleFloatingHud(this)
            if (res == "NEED_OVERLAY_PERM") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                toast("Display over other apps permission allow karein")
            } else log(res)
        })
        actionCard.addView(boostButton("FREE: DNS PING & LAG STABILIZER", "Lowers network jitter & checks latency", false, colBlue, colPurple) {
            Thread {
                val res = GamingEngine.stabilizeNetwork(selectedMode)
                runOnUiThread { refreshStatus(); log(res) }
            }.start()
        })
        actionCard.addView(boostButton("FREE: TOUCH & UI SPEED BOOST (2X)", "Faster response & 0.5x window transitions", false, colPurple, colBlue) {
            log(GamingEngine.boostTouchAndAnimations(selectedMode))
        })
        actionCard.addView(boostButton("FREE: BATTERY COOL-DOWN & SYNC OFF", "Stops background sync & heating", false, colBlue, colPurple) {
            val res = GamingEngine.batteryCooldown(this, selectedMode)
            refreshStatus(); log(res)
        })

        // 3 HEAVY PRO OPTIONS
        actionCard.addView(boostButton("PRO: 120Hz EXTREME REFRESH LOCK", "Locks peak 120Hz via Shizuku/Root/Display API", true, colCrimson, colPurple) {
            val wRes = GamingEngine.lockWindowRefreshRate(this, 120f)
            val sRes = GamingEngine.runPrivileged("settings put system min_refresh_rate 120; settings put system peak_refresh_rate 120", selectedMode)
            refreshStatus(); log("$wRes | $sRes")
        })
        actionCard.addView(boostButton("PRO: THERMAL BYPASS & GAME MODE", "Prevents FPS drop when phone heats up", true, colCrimson, colBlue) {
            val saved = prefs.getStringSet("saved_games", emptySet()).orEmpty().toMutableSet()
            if (saved.isEmpty()) {
                listOf("com.dts.freefireth", "com.dts.freefiremax", "com.pubg.imobile", "com.tencent.ig").forEach { pkg ->
                    if (packageManager.getLaunchIntentForPackage(pkg) != null) saved.add(pkg)
                }
            }
            val cmds = mutableListOf("cmd thermalservice override-status 0")
            for (pkg in saved) {
                cmds.add("cmd game mode performance $pkg")
            }
            val res = GamingEngine.runPrivileged(cmds.joinToString("; "), selectedMode)
            val info = if (saved.isEmpty()) "Thermal Override ON (Add games in Game Space for Game Mode)" else "${saved.size} game(s) set to Performance"
            log("$info | $res")
        })
        actionCard.addView(boostButton("PRO: DEEP BLOAT FREEZER & GPU BOOST", "Forces hardware GPU priority for games", true, colCrimson, colPurple) {
            val res = GamingEngine.runPrivileged("setprop debug.egl.hw 1; setprop debug.sf.hw 1", selectedMode)
            log("Deep GPU Priority Applied: $res")
        })
        boostCol.addView(actionCard)

        consoleLog = TextView(this).apply {
            text = "> ROG HUB Ready. Add games or run boost."; textSize = 13f; typeface = Typeface.MONOSPACE; setTextColor(colCyan)
            background = glassCard(Color.argb(175, 8, 8, 16), 90, 14f); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        boostCol.addView(consoleLog)
        pageBoost.addView(boostCol); mainCol.addView(pageBoost)

        // TAB 2: PRO ₹150 + VIP GIFT CODE REDEEM
        pagePro = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val proCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Gift Code Redeem Card
        val giftCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(165, 18, 14, 36), 110, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        giftCard.addView(TextView(this).apply { text = "REDEEM VIP GIFT CODE"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan) })
        giftCard.addView(TextView(this).apply {
            text = "Agar Admin ne aapko VIP Gift Token diya hai, toh neeche daal kar 30 din ke liye VIP PRO unlock karein:"; textSize = 13f; setTextColor(colSilver); setPadding(0, dp(4), 0, dp(8))
        })
        redeemInput = EditText(this).apply {
            hint = "Enter Code (e.g. ROG-VIP-XXXX-YYYY)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            background = glassCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        giftCard.addView(redeemInput)
        giftCard.addView(Button(this).apply {
            text = "REDEEM VIP PRO TOKEN"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colPurple, colBlue, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(9) }
            setOnClickListener { redeemGiftToken() }
        })
        proCol.addView(giftCard)

        // UPI ₹150 Subscription Card
        val proCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(160, 22, 12, 28), 110, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(14)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        proCard.addView(TextView(this).apply { text = "BUY VIP PRO • ₹150 / MONTH"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCrimson) })
        proCard.addView(TextView(this).apply {
            text = "• 120Hz Extreme Refresh Rate Lock\n• Thermal Throttling Bypass & Game Mode\n• Deep Bloat Freezer & GPU Priority\n• 30 Days Instant Activation via UPI Screenshot"
            textSize = 14f; setTextColor(colWhite); setPadding(0, dp(8), 0, dp(10))
        })
        upiDisplayText = TextView(this).apply {
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan)
            background = glassCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        proCard.addView(upiDisplayText)

        val payBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        payBtnRow.addView(TextView(this).apply {
            text = "PAY ₹150 VIA UPI"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(colCrimson, colPurple, 12f); setPadding(0, dp(13), 0, dp(13))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener { launchUpiPayment() }
        })
        payBtnRow.addView(TextView(this).apply {
            text = "COPY UPI"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = glassCard(Color.argb(170, 24, 24, 48), 100, 12f); setPadding(dp(15), dp(13), dp(15), dp(13))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
            setOnClickListener {
                val u = getAdminUpi()
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("UPI", u))
                toast("UPI Copied: $u")
            }
        })
        proCard.addView(payBtnRow)

        proCard.addView(TextView(this).apply {
            text = "ENTER 12-DIGIT UTR & UPLOAD SCREENSHOT:"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colAmber)
            setPadding(0, dp(14), 0, dp(6))
        })
        utrInput = EditText(this).apply {
            hint = "12-digit UPI Ref / UTR Number"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            inputType = InputType.TYPE_CLASS_NUMBER
            background = glassCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        proCard.addView(utrInput)
        proCard.addView(Button(this).apply {
            text = "UPLOAD SCREENSHOT & VERIFY"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colBlue, colPurple, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) }
            setOnClickListener {
                startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "Select UPI Screenshot"), PICK_PROOF_CODE)
            }
        })
        verifyStatusText = TextView(this).apply {
            text = "Anti-Fake AI Forensics Active: Edited screenshots & duplicate UTR automatically block honge."
            textSize = 13f; setTextColor(colSilver); setPadding(0, dp(10), 0, dp(4))
        }
        proCard.addView(verifyStatusText)
        proCol.addView(proCard); pagePro.addView(proCol); mainCol.addView(pagePro)

        // TAB 3: ULTRA ADMIN PANEL (ONLY FOR YOU - PASSWORD: RIYAL)
        pageAdmin = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val admCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val admCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = glassCard(Color.argb(170, 26, 10, 24), 120, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        admCard.addView(TextView(this).apply { text = "ADMIN ULTRA PANEL [OWNER ONLY]"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCrimson) })

        // VIP Gift Code Generator
        admCard.addView(TextView(this).apply { text = "1. GENERATE VIP GIFT TOKEN (30 DAYS PRO):"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colEmerald); setPadding(0, dp(12), 0, dp(6)) })
        generatedCodeText = TextView(this).apply {
            text = prefs.getString("last_gift_code", "Tap Generate to create VIP token")
            textSize = 16f; typeface = Typeface.MONOSPACE; setTextColor(colCyan)
            background = glassCard(Color.argb(185, 8, 10, 20), 100, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        admCard.addView(generatedCodeText)
        val genRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        genRow.addView(TextView(this).apply {
            text = "GENERATE VIP CODE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(colEmerald, colBlue, 12f); setPadding(0, dp(12), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener {
                val code = GamingEngine.generateVipCode()
                prefs.edit().putString("last_gift_code", code).apply()
                generatedCodeText.text = code
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("VIP", code))
                toast("Generated & Copied: $code")
            }
        })
        genRow.addView(TextView(this).apply {
            text = "COPY"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = glassCard(Color.argb(170, 24, 24, 48), 100, 12f); setPadding(dp(15), dp(12), dp(15), dp(12))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
            setOnClickListener {
                val c = generatedCodeText.text.toString()
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("VIP", c))
                toast("Copied: $c")
            }
        })
        admCard.addView(genRow)

        // Custom UPI ID Setter
        admCard.addView(TextView(this).apply { text = "2. SET YOUR UPI ID FOR ₹150/MO PAYMENTS:"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCyan); setPadding(0, dp(14), 0, dp(6)) })
        adminUpiInput = EditText(this).apply {
            hint = "Enter your UPI ID (e.g. name@oksbi)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            setText(getAdminUpi()); background = glassCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        admCard.addView(adminUpiInput)
        admCard.addView(Button(this).apply {
            text = "SAVE MY UPI ID"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colCrimson, colPurple, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) }
            setOnClickListener {
                val u = adminUpiInput.text.toString().trim()
                if (!u.contains("@")) { toast("Valid UPI ID daalein (jismein @ ho)"); return@setOnClickListener }
                prefs.edit().putString("admin_upi", u).apply(); refreshStatus(); toast("UPI ID Saved: $u")
            }
        })

        val swMaster = Switch(this).apply {
            text = "MASTER OVERRIDE: Unlock All Pro + Ultra Features"; textSize = 14f; setTextColor(colWhite)
            isChecked = prefs.getBoolean("admin_master", false); setPadding(0, dp(12), 0, dp(6))
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("admin_master", c).apply(); refreshStatus() }
        }
        admCard.addView(swMaster)

        admCard.addView(Button(this).apply {
            text = "FORCE VULKAN GPU PIPELINE + SPEED COMPILE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colPurple, colBlue, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(6) }
            setOnClickListener {
                val r = GamingEngine.runPrivileged("setprop debug.hwui.renderer skiavk; cmd thermalservice override-status 0", selectedMode)
                toast("Ultra Vulkan Override Sent"); log("ULTRA: $r")
            }
        })

        adminShellInput = EditText(this).apply {
            hint = "Custom Root/Shizuku Command"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            background = glassCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        admCard.addView(adminShellInput)
        admCard.addView(Button(this).apply {
            text = "EXECUTE ULTRA SHELL COMMAND"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(colCrimson, colBlue, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) }
            setOnClickListener {
                val c = adminShellInput.text.toString().trim()
                if (c.isNotEmpty()) { val out = GamingEngine.runPrivileged(c, selectedMode); showTab("boost"); log(out) }
            }
        })
        admCol.addView(admCard); pageAdmin.addView(admCol); mainCol.addView(pageAdmin)

        root.addView(mainCol); setContentView(root)
        renderSavedGames(); showTab("boost"); refreshStatus()
        UpdateManager.checkForUpdates(this, silent = true)
    }

    private fun openAddGameDialog() {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pkgSet = linkedSetOf<String>()
        pm.queryIntentActivities(mainIntent, 0).forEach { ri ->
            val p = ri.activityInfo?.packageName
            if (!p.isNullOrEmpty() && p != packageName) pkgSet.add(p)
        }
        pm.getInstalledApplications(0).forEach { ai ->
            if (ai.packageName != packageName && pm.getLaunchIntentForPackage(ai.packageName) != null) pkgSet.add(ai.packageName)
        }
        val gameHints = listOf("freefire", "garena", "pubg", "imobile", "krafton", "cod", "roblox", "minecraft", "clash", "game")
        val installed = pkgSet.mapNotNull { try { pm.getApplicationInfo(it, 0) } catch (_: Exception) { null } }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || gameHints.any { h -> it.packageName.lowercase().contains(h) } }
            .sortedWith(compareBy({ ai -> !gameHints.any { h -> ai.packageName.lowercase().contains(h) } }, { ai -> pm.getApplicationLabel(ai).toString().lowercase() }))

        if (installed.isEmpty()) { toast("Koi launchable app nahi mila"); return }
        val names = installed.map { pm.getApplicationLabel(it).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("ADD GAME TO ROG HUB")
            .setItems(names) { _, idx ->
                val pkg = installed[idx].packageName
                val current = prefs.getStringSet("saved_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                current.add(pkg)
                prefs.edit().putStringSet("saved_games", current).apply()
                renderSavedGames()
                toast("${names[idx]} added to Game Space!")
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun renderSavedGames() {
        gamesContainer.removeAllViews()
        val saved = prefs.getStringSet("saved_games", emptySet())?.toList().orEmpty()
        if (saved.isEmpty()) { emptyGamesText.visibility = View.VISIBLE; return }
        emptyGamesText.visibility = View.GONE
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        val pm = packageManager

        for (pkg in saved) {
            val appInfo = try { pm.getApplicationInfo(pkg, 0) } catch (_: Exception) { continue }
            val label = pm.getApplicationLabel(appInfo).toString()
            val icon = pm.getApplicationIcon(appInfo)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = glassCard(Color.argb(170, 22, 18, 42), 95, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            }
            row.addView(ImageView(this).apply {
                setImageDrawable(icon); layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
            })
            row.addView(TextView(this).apply {
                text = label; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(8) }
            })
            row.addView(TextView(this).apply {
                text = "✕"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colCrimson)
                background = glassCard(Color.argb(175, 12, 12, 24), 90, 10f); setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    val cur = prefs.getStringSet("saved_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                    cur.remove(pkg); prefs.edit().putStringSet("saved_games", cur).apply(); renderSavedGames()
                }
            })
            row.addView(TextView(this).apply {
                text = "LAUNCH ▶"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                background = gradPill(colCrimson, colPurple, 10f); setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
                setOnClickListener {
                    GamingEngine.boostRamStandard(this@MainActivity)
                    GamingEngine.runPrivileged("pm trim-caches 512M", selectedMode)
                    toast("Turbo Boost Applied! Launching $label...")
                    val launch = pm.getLaunchIntentForPackage(pkg)
                    if (launch != null) startActivity(launch)
                }
            })
            gamesContainer.addView(row)
        }
    }

    private fun redeemGiftToken() {
        val code = redeemInput.text.toString().trim().uppercase()
        if (code.isEmpty()) { toast("Gift code daalein"); return }
        val used = prefs.getStringSet("redeemed_gift_codes", emptySet()) ?: emptySet()
        if (code in used) {
            toast("Yeh gift code is phone par pehle redeem ho chuka hai!")
            return
        }
        if (GamingEngine.verifyVipCode(code)) {
            val thirtyDays = 30L * 24L * 60L * 60L * 1000L
            prefs.edit()
                .putLong("pro_expiry", System.currentTimeMillis() + thirtyDays)
                .putStringSet("redeemed_gift_codes", used + code)
                .apply()
            redeemInput.setText("")
            refreshStatus()
            toast("VIP PRO UNLOCKED FOR 30 DAYS!")
        } else {
            toast("Invalid VIP Gift Code! Sahi token check karein.")
        }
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
        tierBadge.text = if (prefs.getBoolean("admin_master", false)) "ULTRA" else if (pro) "VIP PRO" else "FREE"
        tierBadge.background = if (pro) gradPill(colCrimson, colPurple, 12f) else glassCard(Color.argb(165, 24, 24, 48), 90, 12f)
        upiDisplayText.text = "UPI ID: ${getAdminUpi()}  •  ₹150/Mo"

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
        try { startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), "Pay ₹150 via UPI")) }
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
                        toast("VIP PRO UNLOCKED FOR 30 DAYS!")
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
