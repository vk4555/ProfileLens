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
    private val ADMIN_PASS = "PUBGBOSS"

    private lateinit var activeTheme: AppTheme
    private var activeUiStyle = "GLASS"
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
    private lateinit var adBannerSlot: android.widget.FrameLayout
    override fun onResume() {
        super.onResume()
        try { AdManager.onHostResume(this) } catch (_: Throwable) {}
        try { ThermalGuard.checkAndCool(this) } catch (_: Throwable) {}
    }
    override fun onPause() {
        AdManager.onHostPause()
        super.onPause()
    }
    private lateinit var navAdminBtn: TextView
    private lateinit var pageBoost: ScrollView
    private lateinit var pagePro: ScrollView
    private lateinit var pageAdmin: ScrollView

    private lateinit var deviceInfoText: TextView
    private lateinit var redeemInput: EditText
    private lateinit var redeemStatusText: TextView
    private lateinit var upiDisplayText: TextView
    private lateinit var utrInput: EditText
    private lateinit var verifyStatusText: TextView

    private var selectedAdminThemeId = "CRIMSON"
    private var selectedAdminUiStyle = "GLASS"
    private lateinit var adminThemePreviewText: TextView
    private lateinit var adminUpiInput: EditText
    private lateinit var generatedCodeText: TextView
    private lateinit var inspectInput: EditText
    private lateinit var inspectResultText: TextView
    private lateinit var adminShellInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdManager.initSdk(this)
        getSharedPreferences("rog_hub_prefs", MODE_PRIVATE).let { sp ->
            if (!sp.getBoolean("migrated_pubgboss_v16", false)) {
                sp.edit().remove("admin_pass").remove("admin_unlocked").remove("is_admin").putBoolean("migrated_pubgboss_v16", true).apply()
            }
        }
        getSharedPreferences("rog_hub_prefs", MODE_PRIVATE).let { sp ->
            if (!sp.getBoolean("migrated_pubgboss_v15", false)) {
                sp.edit().remove("admin_pass").remove("admin_unlocked").remove("is_admin").putBoolean("migrated_pubgboss_v15", true).apply()
            }
        }
        prefs = getSharedPreferences("rog_hub_prefs", Context.MODE_PRIVATE)
        val activeHz = RogLiquidGlass.enableHighRefreshRate(this)
        val isLightGlass = RogLiquidGlass.isLight(this)
        activeTheme = ThemeManager.getActiveTheme(this)
        activeUiStyle = ThemeManager.getActiveUiStyle(this)
        selectedAdminThemeId = activeTheme.id
        selectedAdminUiStyle = activeUiStyle

        window.statusBarColor = activeTheme.bg
        window.navigationBarColor = activeTheme.bg
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val d = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = FrameLayout(this).apply { setBackgroundColor(activeTheme.bg) }
        val glowBg = object : View(this) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                super.onDraw(c)
                if (activeUiStyle == "OLED") return
                val w = width.toFloat(); val h = height.toFloat()
                if (w <= 0f) return
                val c1 = Color.argb(140, Color.red(activeTheme.primary), Color.green(activeTheme.primary), Color.blue(activeTheme.primary))
                val c2 = Color.argb(130, Color.red(activeTheme.secondary), Color.green(activeTheme.secondary), Color.blue(activeTheme.secondary))
                val c3 = Color.argb(120, Color.red(activeTheme.accent), Color.green(activeTheme.accent), Color.blue(activeTheme.accent))
                p.shader = RadialGradient(w * 0.15f, h * 0.1f, w * 0.75f, intArrayOf(c1, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.15f, h * 0.1f, w * 0.75f, p)
                p.shader = RadialGradient(w * 0.88f, h * 0.42f, w * 0.7f, intArrayOf(c2, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.88f, h * 0.42f, w * 0.7f, p)
                p.shader = RadialGradient(w * 0.25f, h * 0.88f, w * 0.75f, intArrayOf(c3, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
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
            background = styledCard(activeTheme.cardTint, 115, 20f); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        header.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_rog_gaming_logo)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = RogLiquidGlass.glassPill(this@MainActivity, isLightGlass, android.graphics.Color.parseColor("#FF1744"))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(10) }
        })
        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
        }
        tCol.addView(TextView(this).apply {
            text = "ROG HUB • v5.1.1-ROG"; textSize = 22f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite); letterSpacing = 0.08f
        })
        modeStatusText = TextView(this).apply {
            text = "ENGINE: DETECTING..."; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent)
        }
        tCol.addView(modeStatusText)
        header.addView(tCol)

        tierBadge = TextView(this).apply {
            text = "FREE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            setPadding(dp(12), dp(9), dp(12), dp(9))
        }
        header.addView(tierBadge)
        mainCol.addView(header)
        val glassBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(6) }
        }
        fun pill(lbl: String, hex: String, fn: () -> Unit) = TextView(this).apply {
            text = lbl; textSize = 11f; typeface = android.graphics.Typeface.DEFAULT_BOLD; gravity = android.view.Gravity.CENTER
            setTextColor(if (isLightGlass) android.graphics.Color.parseColor("#0F172A") else android.graphics.Color.WHITE)
            background = RogLiquidGlass.glassPill(this@MainActivity, isLightGlass, android.graphics.Color.parseColor(hex))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) }
            setOnClickListener { fn() }
        }
        glassBar.addView(pill(if (isLightGlass) "🌙 DARK GLASS" else "☀ LIGHT GLASS", "#00E5FF") { RogLiquidGlass.toggleTheme(this); recreate() })
        glassBar.addView(pill("⚡ ${activeHz}Hz UI", "#76FF03") { toast("Liquid Glass UI locked at ${RogLiquidGlass.enableHighRefreshRate(this)}Hz") })
        glassBar.addView(pill("ℹ ABOUT", "#FF1744") {
            val vip = try { tierBadge.text.toString().contains("VIP", true) } catch (_: Exception) { false }
            val id = try { android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "UNKNOWN" } catch (_: Exception) { "UNKNOWN" }
            RogLiquidGlass.showAboutDialog(this, "v5.1.1-ROG", id, vip, activeHz)
        }.apply { (layoutParams as LinearLayout.LayoutParams).rightMargin = 0 })
        mainCol.addView(glassBar)
        val nMsg = RogLiquidGlass.getNotice(this)
        if (nMsg.isNotEmpty()) mainCol.addView(TextView(this).apply {
            text = "📢 NOTICE: $nMsg"; textSize = 12f; typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(if (isLightGlass) android.graphics.Color.parseColor("#991B1B") else android.graphics.Color.parseColor("#FF8A80"))
            background = RogLiquidGlass.glassPill(this@MainActivity, isLightGlass, android.graphics.Color.parseColor("#FF1744"))
            setPadding(dp(12), dp(8), dp(12), dp(8)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        })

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

        val teleCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; background = styledCard(activeTheme.cardTint, 95, 20f)
            setPadding(dp(10), dp(12), dp(10), dp(12))
        }
        fun teleCell(title: String, color: Int): Pair<LinearLayout, TextView> {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            val valTv = TextView(this).apply { text = "--"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(color) }
            val lblTv = TextView(this).apply { text = title; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colSilver) }
            box.addView(valTv); box.addView(lblTv)
            return box to valTv
        }
        val (c1, v1) = teleCell("FREE RAM", activeTheme.accent); teleRam = v1
        val (c2, v2) = teleCell("TEMP", activeTheme.primary); teleTemp = v2
        val (c3, v3) = teleCell("LIVE FPS", activeTheme.secondary); teleHz = v3
        val (c4, v4) = teleCell("PING", colEmerald); telePing = v4
        teleCard.addView(c1); teleCard.addView(c2); teleCard.addView(c3); teleCard.addView(c4)
        boostCol.addView(teleCard)

        val gameSpaceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 100, 20f)
            setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        val gsHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        gsHead.addView(TextView(this).apply {
            text = "MY GAME SPACE"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        gsHead.addView(TextView(this).apply {
            text = "+ ADD GAME"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 12f); setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { openAddGameDialog() }
        })
        gameSpaceCard.addView(gsHead)
        emptyGamesText = TextView(this).apply {
            text = "No games added yet. Tap '+ ADD GAME' to add Free Fire, BGMI, or any game."
            textSize = 13f; setTextColor(colSilver); setPadding(0, dp(8), 0, dp(2))
        }
        gameSpaceCard.addView(emptyGamesText)
        gamesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        
        val shieldStatus = TextView(this).apply {
            text = "MODE: ${GameShieldManager.getMode(this@MainActivity)} • READY"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colEmerald)
            setPadding(0, dp(4), 0, dp(8))
        }
        val btnNormal = TextView(this).apply {
            text = "NORMAL"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(colWhite)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        val btnProMode = TextView(this).apply {
            text = "PRO"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(colWhite)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        val btnMonster = TextView(this).apply {
            text = "MONSTER ⚡"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(colWhite)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        val btnNotif = TextView(this).apply {
            textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        val btnCall = TextView(this).apply {
            textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        fun refreshShieldUi() {
            val m = GameShieldManager.getMode(this@MainActivity)
            btnNormal.background = if (m == "NORMAL") gradPill(colEmerald, activeTheme.secondary, 10f) else gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
            btnProMode.background = if (m == "PRO") gradPill(activeTheme.secondary, activeTheme.primary, 10f) else gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
            btnMonster.background = if (m == "MONSTER") gradPill(Color.parseColor("#DC2626"), Color.parseColor("#9333EA"), 10f) else gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
            val nb = GameShieldManager.isNotifBlocked(this@MainActivity)
            val cb = GameShieldManager.isCallBlocked(this@MainActivity)
            btnNotif.text = if (nb) "NOTIF BLOCK: ON" else "NOTIF BLOCK: OFF"
            btnNotif.background = if (nb) gradPill(colEmerald, activeTheme.secondary, 10f) else gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
            btnCall.text = if (cb) "CALL BLOCK: ON" else "CALL BLOCK: OFF"
            btnCall.background = if (cb) gradPill(Color.parseColor("#DC2626"), activeTheme.primary, 10f) else gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
        }
        btnNormal.setOnClickListener { shieldStatus.text = GameShieldManager.applyPowerMode(this@MainActivity, "NORMAL"); refreshShieldUi(); toast("Normal Mode Active") }
        btnProMode.setOnClickListener { shieldStatus.text = GameShieldManager.applyPowerMode(this@MainActivity, "PRO"); refreshShieldUi(); toast("Pro Mode Active (90Hz)") }
        btnMonster.setOnClickListener { shieldStatus.text = GameShieldManager.applyPowerMode(this@MainActivity, "MONSTER"); refreshShieldUi(); toast("MONSTER MODE UNLEASHED!") }
        btnNotif.setOnClickListener {
            val next = !GameShieldManager.isNotifBlocked(this@MainActivity)
            GameShieldManager.setNotifBlock(this@MainActivity, next)
            refreshShieldUi()
            toast(if (next) "Notifications Blocked" else "Notifications Restored")
        }
        btnCall.setOnClickListener {
            val next = !GameShieldManager.isCallBlocked(this@MainActivity)
            GameShieldManager.setCallBlock(this@MainActivity, next)
            refreshShieldUi()
            toast(if (next) "Incoming Calls Silenced" else "Calls Restored")
        }
        val btnKillBg = TextView(this).apply {
            text = "KILL BACKGROUND APPS (FREE RAM)"
            textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 10f)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            setOnClickListener { shieldStatus.text = GameShieldManager.killBackgroundApps(this@MainActivity) }
        }
        val shieldModeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(btnNormal, LinearLayout.LayoutParams(0, -2, 1f))
            addView(btnProMode, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
            addView(btnMonster, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        }
        val blockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            addView(btnNotif, LinearLayout.LayoutParams(0, -2, 1f))
            addView(btnCall, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        }
        val shieldCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradPill(Color.parseColor("#120E1E"), Color.parseColor("#1B142E"), 14f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = dp(10) }
            addView(TextView(this@MainActivity).apply {
                text = "POWER MODES & GAME SHIELD"
                textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            })
            addView(shieldStatus)
            addView(shieldModeRow)
            addView(blockRow)
            addView(btnKillBg)
        }
        refreshShieldUi()

        gameSpaceCard.addView(shieldCard)
        gameSpaceCard.addView(gamesContainer)
        boostCol.addView(gameSpaceCard)

        val modeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        modeCard.addView(TextView(this).apply { text = "EXECUTION ENGINE (ROOT / SHIZUKU / NON-ROOT)"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent) })
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        fun modePill(lbl: String, m: GamingEngine.Mode): TextView = TextView(this).apply {
            text = lbl; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = styledCard(Color.argb(175, 20, 20, 36), 90, 10f); setPadding(0, dp(10), 0, dp(10))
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

        val actionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 95, 20f)
            setPadding(dp(12), dp(12), dp(12), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        actionCard.addView(TextView(this).apply { text = "GAMING BOOSTERS & SMOOTHNESS ENGINE"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite) })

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

        // 4 FREE MODULES
        actionCard.addView(boostButton("FREE: TURBO RAM & CACHE CLEANER", "Background apps & junk cache flush", false, activeTheme.secondary, Color.parseColor("#1D4ED8")) {
            val std = GamingEngine.boostRamStandard(this)
            val priv = GamingEngine.runPrivileged("pm trim-caches 1024M; sync", selectedMode)
            refreshStatus(); log("$std | $priv")
        })
        actionCard.addView(boostButton("FREE: LIVE FPS, TEMP & RAM HUD", "Auto-updating draggable overlay during games", false, Color.parseColor("#1D4ED8"), activeTheme.secondary) {
            val res = GamingEngine.toggleFloatingHud(this)
            if (res == "NEED_OVERLAY_PERM") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                toast("Please allow 'Display over other apps' permission")
            } else log(res)
        })
        actionCard.addView(boostButton("FREE: DNS PING & LAG STABILIZER", "Lowers network jitter & checks latency", false, activeTheme.secondary, Color.parseColor("#1D4ED8")) {
            Thread {
                val res = GamingEngine.stabilizeNetwork(selectedMode)
                runOnUiThread { refreshStatus(); log(res) }
            }.start()
        })
        actionCard.addView(boostButton("FREE: BATTERY COOL-DOWN & SYNC OFF", "Stops background sync & heating", false, Color.parseColor("#1D4ED8"), activeTheme.secondary) {
            val res = GamingEngine.batteryCooldown(this, selectedMode)
            refreshStatus(); log(res)
        })

        // 5 HIGH-VALUE PRO SMOOTHNESS MODULES
        actionCard.addView(boostButton("PRO: 120Hz EXTREME FPS LOCK", "Locks peak refresh rate via Shizuku/Root/Display", true, activeTheme.primary, activeTheme.secondary) {
            val wRes = GamingEngine.lockWindowRefreshRate(this, 120f)
            val sRes = GamingEngine.runPrivileged("settings put system min_refresh_rate 120; settings put system peak_refresh_rate 120", selectedMode)
            refreshStatus(); log("$wRes | $sRes")
        })
        actionCard.addView(boostButton("PRO: ULTRA SMOOTHNESS & FIXED CPU", "Locks sustained CPU clock & Game Performance Mode", true, activeTheme.primary, Color.parseColor("#1E3A8A")) {
            val games = getTargetGamePackages()
            val cmds = mutableListOf("cmd power set-fixed-performance-mode-enabled true", "cmd thermalservice override-status 0")
            for (pkg in games) cmds.add("cmd game mode performance $pkg")
            val res = GamingEngine.runPrivileged(cmds.joinToString("; "), selectedMode)
            log("Ultra Smoothness Engaged (${games.size} games) | $res")
        })
        actionCard.addView(boostButton("PRO: ART GAME COMPILER (ZERO STUTTER)", "Compiles Free Fire/BGMI shaders for butter FPS", true, activeTheme.primary, activeTheme.secondary) {
            val games = getTargetGamePackages()
            if (games.isEmpty()) {
                log("Please add your game in MY GAME SPACE first!")
            } else {
                log("Compiling ${games.size} game(s) for zero-stutter FPS...")
                Thread {
                    val cmds = games.map { "cmd package compile -m speed-profile -f $it" }
                    val res = GamingEngine.runPrivileged(cmds.joinToString("; "), selectedMode)
                    runOnUiThread { log("Game Compiler Done! Smoothness Boosted | $res") }
                }.start()
            }
        })
        actionCard.addView(boostButton("PRO: PRO AIM CROSSHAIR OVERLAY (⊕)", "Center-screen tactical reticle for hip-fire aim", true, activeTheme.primary, Color.parseColor("#1E3A8A")) {
            val res = GamingEngine.toggleProCrosshair(this)
            if (res == "NEED_OVERLAY_PERM") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                toast("Please allow 'Display over other apps' permission")
            } else log(res)
        })
        actionCard.addView(boostButton("PRO: HYPER TOUCH & GPU TURBO (7/7)", "Max touch sensitivity + 0.25x ultra-fast response", true, activeTheme.primary, activeTheme.secondary) {
            log(GamingEngine.applyHyperTouchAndGpu(selectedMode))
        })
                actionCard.addView(boostButton("FREE: LIVE SERVER PING & JITTER TEST", "Check real-time ping to 1.1.1.1 & 8.8.8.8 gaming servers", false, android.graphics.Color.parseColor("#0284C7"), android.graphics.Color.parseColor("#00E5FF")) { RogLiquidGlass.showPingTester(this) })
        actionCard.addView(boostButton("FREE: TOUCH RESPONSE & INPUT BOOSTER", "Boosts screen pointer speed & reduces touch latency", false, android.graphics.Color.parseColor("#2563EB"), android.graphics.Color.parseColor("#7C3AED")) { toast("Touch Response Boosted! (${GamingEngine.runPrivileged("settings put system pointer_speed 7", selectedMode)})") })
        actionCard.addView(boostButton("PRO: 0.25x ULTRA-FAST SYSTEM ANIMATIONS", "Eliminates transition lag for instant game switching", true, android.graphics.Color.parseColor("#D500F9"), android.graphics.Color.parseColor("#FF1744")) { toast("0.25x Ultra-Fast Animations Applied! (${GamingEngine.runPrivileged("settings put global window_animation_scale 0.25; settings put global transition_animation_scale 0.25; settings put global animator_duration_scale 0.25", selectedMode)})") })
        actionCard.addView(boostButton("PRO: THERMAL THROTTLE GUARD & PRIORITY", "Forces active game bucket & trims thermal load", true, android.graphics.Color.parseColor("#EA580C"), android.graphics.Color.parseColor("#FF1744")) { val g = getTargetGamePackages(); toast("Thermal Guard Active! (${GamingEngine.runPrivileged(if (g.isEmpty()) "pm trim-caches 512M" else g.joinToString("; ") { "am set-standby-bucket $it active" }, selectedMode)})") })
        boostCol.addView(actionCard)

        consoleLog = TextView(this).apply {
            text = "> ROG HUB v5.1.0 Liquid Glass Ready."; textSize = 13f; typeface = Typeface.MONOSPACE; setTextColor(activeTheme.accent)
            background = styledCard(Color.argb(185, 8, 8, 16), 90, 14f); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        boostCol.addView(consoleLog)
        pageBoost.addView(boostCol); mainCol.addView(pageBoost)

        // TAB 2: PRO ₹150 + DEVICE-BOUND VIP CODE REDEEM
        pagePro = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val proCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val devCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 110, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        devCard.addView(TextView(this).apply { text = "DEVICE HARDWARE LICENSE BINDING"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colEmerald) })
        deviceInfoText = TextView(this).apply { textSize = 13f; setTextColor(colWhite); setPadding(0, dp(6), 0, dp(8)) }
        devCard.addView(deviceInfoText)
        val devBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        devBtnRow.addView(TextView(this).apply {
            text = "COPY DEVICE ID"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = styledCard(Color.argb(175, 24, 24, 48), 100, 10f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener {
                val id = LicenseManager.getDeviceId(this@MainActivity)
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("DeviceID", id))
                toast("Device ID Copied: $id")
            }
        })
        devBtnRow.addView(TextView(this).apply {
            text = "RESTORE LICENSE"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(colEmerald, activeTheme.secondary, 10f); setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) }
            setOnClickListener {
                toast("Checking Cloud & Device Backup...")
                LicenseManager.syncAndRestore(this@MainActivity) { msg ->
                    runOnUiThread { refreshStatus(); toast(msg ?: "Sync complete") }
                }
            }
        })
        devCard.addView(devBtnRow)
        proCol.addView(devCard)

        val adFreeStatusText = TextView(this).apply {
            text = "FREE MODE • LOADING AD..."
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colEmerald)
            setPadding(0, dp(4), 0, dp(8))
        }
        val adFreeActionBtn = TextView(this).apply {
            text = "WATCH 1 AD → 2 HOURS AD-FREE"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 10f)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener { AdManager.watchAdForTwoHours(this@MainActivity) }
        }
        val adFreeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradPill(Color.parseColor("#141022"), Color.parseColor("#1D1632"), 14f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
            addView(TextView(this@MainActivity).apply {
                text = "2-HOUR AD-FREE PASS"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(colWhite)
            })
            addView(TextView(this@MainActivity).apply {
                text = "Watch 1 short video ad to turn off all app ads for 2 hours. (VIP tools like 120Hz & Crosshair require VIP Pro ₹150)"
                textSize = 11f
                setTextColor(colSilver)
                setPadding(0, dp(4), 0, dp(4))
            })
            addView(adFreeStatusText)
            addView(adFreeActionBtn)
        }
        proCol.addView(adFreeCard)
        try {
            AdManager.attach(this@MainActivity, adBannerSlot, adFreeStatusText, adFreeActionBtn) {
            tierBadge.text.toString().contains("VIP", ignoreCase = true) ||
                tierBadge.text.toString().contains("PRO", ignoreCase = true)
        }
        } catch (t: Throwable) { toast("Ad Init: ${t.javaClass.simpleName}") }

        val giftCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 110, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(14)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        giftCard.addView(TextView(this).apply { text = "REDEEM 1-DEVICE VIP CODE (30 DAYS)"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent) })
        redeemInput = EditText(this).apply {
            hint = "Enter Code (e.g. ROG-VIP-XXXX-YYYY)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            background = styledCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        giftCard.addView(redeemInput)
        giftCard.addView(Button(this).apply {
            text = "ACTIVATE VIP ON THIS DEVICE"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.secondary, activeTheme.primary, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(9) }
            setOnClickListener { redeemGiftToken() }
        })
        redeemStatusText = TextView(this).apply {
            text = "1 Code = Valid for 1 Device Only • Expires in 30 Days • Auto-restores on reinstall."
            textSize = 12f; setTextColor(colSilver); setPadding(0, dp(8), 0, dp(2))
        }
        giftCard.addView(redeemStatusText)
        proCol.addView(giftCard)

        val proCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 110, 20f)
            setPadding(dp(14), dp(14), dp(14), dp(14)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        proCard.addView(TextView(this).apply { text = "BUY VIP PRO • ₹150 / MONTH"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.primary) })
        proCard.addView(TextView(this).apply {
            text = "• 120Hz Extreme FPS Lock\n• Ultra Smoothness & Fixed CPU Clock\n• ART Zero-Stutter Game Compiler\n• Pro Aim Crosshair Overlay (⊕)\n• Hyper Touch Response & GPU Turbo"
            textSize = 14f; setTextColor(colWhite); setPadding(0, dp(8), 0, dp(10))
        })
        upiDisplayText = TextView(this).apply {
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent)
            background = styledCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        proCard.addView(upiDisplayText)

        val payBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        payBtnRow.addView(TextView(this).apply {
            text = "PAY ₹150 VIA UPI"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 12f); setPadding(0, dp(13), 0, dp(13))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener { launchUpiPayment() }
        })
        payBtnRow.addView(TextView(this).apply {
            text = "COPY UPI"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = styledCard(Color.argb(170, 24, 24, 48), 100, 12f); setPadding(dp(15), dp(13), dp(15), dp(13))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
            setOnClickListener {
                val u = getAdminUpi()
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("UPI", u))
                toast("UPI Copied: $u")
            }
        })
        proCard.addView(payBtnRow)

        utrInput = EditText(this).apply {
            hint = "Enter 12-digit UPI Ref / UTR Number"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            inputType = InputType.TYPE_CLASS_NUMBER
            background = styledCard(Color.argb(175, 8, 10, 20), 90, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        proCard.addView(utrInput)
        proCard.addView(Button(this).apply {
            text = "UPLOAD SCREENSHOT & VERIFY"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.secondary, activeTheme.primary, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) }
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

        // TAB 3: ULTRA ADMIN PANEL (OWNER ONLY - PASSWORD: RIYAL)
        pageAdmin = ScrollView(this).apply { visibility = View.GONE; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) } }
        val admCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val admCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = styledCard(activeTheme.cardTint, 120, 20f); setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        admCard.addView(TextView(this).apply { text = "ADMIN ULTRA PANEL [OWNER ONLY]"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.primary) })

        // ADMIN THEME, UI & COLOR STUDIO (ALL USERS vs ADMIN ONLY)
        admCard.addView(TextView(this).apply { text = "1. THEME, UI STYLE & COLOR STUDIO:"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent); setPadding(0, dp(12), 0, dp(4)) })
        adminThemePreviewText = TextView(this).apply {
            text = "Selected: ${activeTheme.label} • UI: $activeUiStyle"
            textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite); setPadding(0, 0, 0, dp(6))
        }
        admCard.addView(adminThemePreviewText)

        // Color Palette Buttons
        val colorRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val colorRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) } }
        ThemeManager.THEMES.forEachIndexed { idx, th ->
            val btn = TextView(this).apply {
                text = th.id; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
                background = gradPill(th.primary, th.secondary, 10f); setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (idx != 0 && idx != 3) leftMargin = dp(5) }
                setOnClickListener {
                    selectedAdminThemeId = th.id
                    adminThemePreviewText.text = "Selected: ${th.label} • UI: $selectedAdminUiStyle"
                }
            }
            if (idx < 3) colorRow1.addView(btn) else colorRow2.addView(btn)
        }
        admCard.addView(colorRow1); admCard.addView(colorRow2)

        // UI Layout Style Buttons
        val uiRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        for (styleName in ThemeManager.UI_STYLES) {
            uiRow.addView(TextView(this).apply {
                text = "UI: $styleName"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
                background = styledCard(Color.argb(185, 20, 20, 38), 100, 10f); setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) }
                setOnClickListener {
                    selectedAdminUiStyle = styleName
                    adminThemePreviewText.text = "Selected: $selectedAdminThemeId • UI: $selectedAdminUiStyle"
                }
            })
        }
        admCard.addView(uiRow)

        // Scope Toggle: ADMIN ONLY vs ALL USERS
        val scopeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        scopeRow.addView(TextView(this).apply {
            text = "ADMIN ONLY\n(MY PHONE)"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(activeTheme.secondary, Color.parseColor("#1E3A8A"), 12f); setPadding(dp(6), dp(10), dp(6), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener {
                ThemeManager.applyAdminOnly(this@MainActivity, selectedAdminThemeId, selectedAdminUiStyle)
                toast("Applied to ADMIN PHONE ONLY!")
                recreate()
            }
        })
        scopeRow.addView(TextView(this).apply {
            text = "ALL USERS\n(GLOBAL PUSH)"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 12f); setPadding(dp(6), dp(10), dp(6), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) }
            setOnClickListener {
                toast("Pushing Theme & UI to ALL USERS...")
                ThemeManager.applyAllUsers(this@MainActivity, selectedAdminThemeId, selectedAdminUiStyle) { ok ->
                    runOnUiThread {
                        toast(if (ok) "Theme & UI Live for ALL USERS!" else "Saved locally (Net slow)")
                        recreate()
                    }
                }
            }
        })
        admCard.addView(scopeRow)

        // 2. VIP Gift Code Generator
                admCard.addView(TextView(this).apply { text = "3. OWNER BROADCAST NOTICE:"; textSize = 13f; typeface = android.graphics.Typeface.DEFAULT_BOLD; setTextColor(android.graphics.Color.parseColor("#00E5FF")); setPadding(0, dp(14), 0, dp(6)) })
        val nIn = android.widget.EditText(this).apply { hint = "Banner message for all users (blank = clear)"; setText(RogLiquidGlass.getNotice(this@MainActivity)); textSize = 13f; setTextColor(if (isLightGlass) android.graphics.Color.BLACK else android.graphics.Color.WHITE) }
        admCard.addView(nIn)
        admCard.addView(Button(this).apply { text = "SAVE BROADCAST NOTICE"; setOnClickListener { RogLiquidGlass.setNotice(this@MainActivity, nIn.text.toString()); recreate() } })
        admCard.addView(TextView(this).apply { text = "2. GENERATE 1-DEVICE VIP CODE (30 DAYS):"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colEmerald); setPadding(0, dp(14), 0, dp(6)) })
        generatedCodeText = TextView(this).apply {
            text = prefs.getString("last_gift_code", "Tap Generate to create 1-device VIP token")
            textSize = 16f; typeface = Typeface.MONOSPACE; setTextColor(activeTheme.accent)
            background = styledCard(Color.argb(185, 8, 10, 20), 100, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        admCard.addView(generatedCodeText)
        val vipDaysInput = EditText(this).apply {
            setText("30")
            hint = "Days (1-365)"
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(colWhite)
            setHintTextColor(colSilver)
            background = styledCard(Color.argb(180, 8, 10, 20), 95, 10f)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(58), -2)
        }
        val daysRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        }
        daysRow.addView(vipDaysInput)
        listOf(1, 2, 3, 7, 30, 365).forEach { dVal ->
            daysRow.addView(TextView(this).apply {
                text = "${dVal}D"
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(colWhite)
                background = styledCard(Color.argb(170, 24, 24, 48), 95, 10f)
                setPadding(dp(6), dp(9), dp(6), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) }
                setOnClickListener {
                    vipDaysInput.setText(dVal.toString())
                    toast("VIP Duration: $dVal ${if (dVal == 1) "Day" else "Days"}")
                }
            })
        }
        admCard.addView(daysRow)

        val genRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        genRow.addView(TextView(this).apply {
            text = "GENERATE 1-DEVICE CODE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = gradPill(colEmerald, activeTheme.secondary, 12f); setPadding(0, dp(12), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            setOnClickListener {
                val code = GamingEngine.generateVipCode((vipDaysInput.text.toString().trim().toIntOrNull() ?: 30).coerceIn(1, 365))
                prefs.edit().putString("last_gift_code", code).apply()
                generatedCodeText.text = code
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("VIP", code))
                toast("Generated & Copied: $code")
            }
        })
        genRow.addView(TextView(this).apply {
            text = "COPY"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(colWhite)
            background = styledCard(Color.argb(170, 24, 24, 48), 100, 12f); setPadding(dp(15), dp(12), dp(15), dp(12))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) }
            setOnClickListener {
                val c = generatedCodeText.text.toString()
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("VIP", c))
                toast("Copied: $c")
            }
        })
        admCard.addView(genRow)

        // 3. License Inspector
        admCard.addView(TextView(this).apply { text = "3. CHECK DEVICE ID OR CODE STATUS:"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colAmber); setPadding(0, dp(14), 0, dp(6)) })
        inspectInput = EditText(this).apply {
            hint = "Paste Device ID or ROG-VIP-... code"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            background = styledCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val unityIdInput = android.widget.EditText(this).apply {
            hint = "Unity Android Game ID"; setText("800523355")
            setText(if (AdManager.getGameId(this@MainActivity) == "800523355") "" else AdManager.getGameId(this@MainActivity))
            setTextColor(colWhite)
            setHintTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = gradPill(Color.parseColor("#0F0C1D"), Color.parseColor("#1A1530"), 10f)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        var admTestFlag = AdManager.isTestMode(this)
        val unityModeBtn = Button(this).apply {
            text = if (admTestFlag) "AD MODE: LIVE REVENUE ADS" else "AD MODE: LIVE REVENUE ADS"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colWhite)
            background = gradPill(Color.parseColor("#1E293B"), Color.parseColor("#334155"), 10f)
            layoutParams = LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(6) }
            setOnClickListener {
                admTestFlag = !admTestFlag
                text = if (admTestFlag) "AD MODE: LIVE REVENUE ADS" else "AD MODE: LIVE REVENUE ADS"
            }
        }
        val unitySaveBtn = Button(this).apply {
            text = "SAVE UNITY ADS CONFIG"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(colWhite)
            background = gradPill(colEmerald, activeTheme.secondary, 10f)
            layoutParams = LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(6); bottomMargin = dp(10) }
            setOnClickListener {
                val gid = unityIdInput.text.toString().trim()
                AdManager.saveConfig(this@MainActivity, gid, if (gid.isEmpty()) true else admTestFlag)
                AdManager.initSdk(this@MainActivity)
                AdManager.syncUiState()
                toast(if (gid.isEmpty()) "Saved: Unity Test Mode" else "Saved Live Game ID: $gid")
            }
        }
        admCard.addView(unityIdInput)
        admCard.addView(unityModeBtn)
        admCard.addView(unitySaveBtn)
        admCard.addView(inspectInput)
        admCard.addView(Button(this).apply {
            text = "INSPECT CLOUD LICENSE"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.secondary, activeTheme.primary, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) }
            setOnClickListener {
                inspectResultText.text = "Checking Cloud Ledger..."
                LicenseManager.inspectLicense(inspectInput.text.toString()) { info -> runOnUiThread { inspectResultText.text = info } }
            }
        })
        inspectResultText = TextView(this).apply {
            text = "Enter any user's Device ID or VIP Code to verify status."; textSize = 12f; setTextColor(colSilver); setPadding(0, dp(6), 0, dp(4))
        }
        admCard.addView(inspectResultText)

        // 4. UPI ID & Master Override
        admCard.addView(TextView(this).apply { text = "4. SET YOUR UPI ID FOR ₹150/MO PAYMENTS:"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.accent); setPadding(0, dp(14), 0, dp(6)) })
        adminUpiInput = EditText(this).apply {
            hint = "Enter your UPI ID (e.g. name@oksbi)"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 15f
            setText(getAdminUpi()); background = styledCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
        }
        admCard.addView(adminUpiInput)
        admCard.addView(Button(this).apply {
            text = "SAVE MY UPI ID"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, activeTheme.secondary, 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) }
            setOnClickListener {
                val u = adminUpiInput.text.toString().trim()
                if (!u.contains("@")) { toast("Valid UPI ID daalein"); return@setOnClickListener }
                prefs.edit().putString("admin_upi", u).apply(); refreshStatus(); toast("UPI ID Saved: $u")
            }
        })

        val swMaster = Switch(this).apply {
            text = "MASTER OVERRIDE: Unlock All Pro + Ultra Features"; textSize = 14f; setTextColor(colWhite)
            isChecked = prefs.getBoolean("admin_master", false); setPadding(0, dp(12), 0, dp(6))
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("admin_master", c).apply(); refreshStatus() }
        }
        admCard.addView(swMaster)

        adminShellInput = EditText(this).apply {
            hint = "Custom Root/Shizuku Command"; setHintTextColor(colSilver); setTextColor(colWhite); textSize = 14f
            background = styledCard(Color.argb(180, 8, 10, 20), 95, 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        admCard.addView(adminShellInput)
        admCard.addView(Button(this).apply {
            text = "EXECUTE ULTRA SHELL COMMAND"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
            background = gradPill(activeTheme.primary, Color.parseColor("#1E3A8A"), 12f); layoutParams = LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(8) }
            setOnClickListener {
                val c = adminShellInput.text.toString().trim()
                if (c.isNotEmpty()) { val out = GamingEngine.runPrivileged(c, selectedMode); showTab("boost"); log(out) }
            }
        })
        admCol.addView(admCard); pageAdmin.addView(admCol); mainCol.addView(pageAdmin)

        root.addView(mainCol); adBannerSlot = android.widget.FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#080810"))
            visibility = android.view.View.GONE
        }
        val rootWithAds = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = android.view.ViewGroup.LayoutParams(-1, -1)
        }
        rootWithAds.addView(root, LinearLayout.LayoutParams(-1, 0, 1f))
        rootWithAds.addView(adBannerSlot, LinearLayout.LayoutParams(-1, -2))
        setContentView(rootWithAds)
        renderSavedGames(); showTab("boost"); refreshStatus()

        UpdateManager.checkForUpdates(this, silent = true)
        LicenseManager.syncAndRestore(this) { msg ->
            runOnUiThread { refreshStatus(); if (!msg.isNullOrEmpty()) toast(msg) }
        }
        ThemeManager.syncGlobalTheme(this) {
            runOnUiThread { recreate() }
        }
    }

    private fun getTargetGamePackages(): Set<String> {
        val saved = prefs.getStringSet("saved_games", emptySet()).orEmpty().toMutableSet()
        if (saved.isEmpty()) {
            listOf("com.dts.freefireth", "com.dts.freefiremax", "com.pubg.imobile", "com.tencent.ig").forEach { pkg ->
                if (packageManager.getLaunchIntentForPackage(pkg) != null) saved.add(pkg)
            }
        }
        return saved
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

        if (installed.isEmpty()) { toast("No launchable apps found"); return }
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
                background = styledCard(Color.argb(175, 22, 18, 42), 95, 14f); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            }
            row.addView(ImageView(this).apply { setImageDrawable(icon); layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)) })
            row.addView(TextView(this).apply {
                text = label; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(8) }
            })
            row.addView(TextView(this).apply {
                text = "✕"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(activeTheme.primary)
                background = styledCard(Color.argb(175, 12, 12, 24), 90, 10f); setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    val cur = prefs.getStringSet("saved_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                    cur.remove(pkg); prefs.edit().putStringSet("saved_games", cur).apply(); renderSavedGames()
                }
            })
            row.addView(TextView(this).apply {
                text = "LAUNCH ▶"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(colWhite)
                background = gradPill(activeTheme.primary, activeTheme.secondary, 10f); setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) }
                setOnClickListener {
                    GamingEngine.boostRamStandard(this@MainActivity)
                    if (hasProAccess()) {
                        GamingEngine.lockWindowRefreshRate(this@MainActivity, 120f)
                        GamingEngine.runPrivileged("pm trim-caches 512M; cmd power set-fixed-performance-mode-enabled true; cmd game mode performance $pkg", selectedMode)
                        toast("ULTRA SMOOTHNESS ENGAGED • Launching $label...")
                    } else {
                        GamingEngine.runPrivileged("pm trim-caches 512M", selectedMode)
                        toast("Turbo Boost Applied! Launching $label...")
                    }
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
        redeemStatusText.text = "Verifying code & binding to ${LicenseManager.getDeviceName()}..."
        redeemStatusText.setTextColor(activeTheme.accent)
        LicenseManager.redeemCodeForDevice(this, code) { ok, msg ->
            runOnUiThread {
                redeemStatusText.text = msg
                redeemStatusText.setTextColor(if (ok) colEmerald else activeTheme.primary)
                if (ok) { redeemInput.setText(""); refreshStatus() }
            }
        }
    }

    private fun getAdminUpi(): String = prefs.getString("admin_upi", "set-your-upi@okaxis") ?: "set-your-upi@okaxis"

    private fun hasProAccess(): Boolean {
        if (prefs.getBoolean("admin_master", false)) return true
        if (AdManager.isVipTrialActive(this)) return true
        return LicenseManager.getRemainingDays(this) > 0
    }

    private fun refreshStatus() {
        val m = GamingEngine.detectBestMode(selectedMode)
        val devId = LicenseManager.getDeviceId(this)
        val devName = LicenseManager.getDeviceName()
        modeStatusText.text = "ENGINE: ${m.name} • ID: ${devId.take(8)}"

        val days = LicenseManager.getRemainingDays(this)
        val isMaster = prefs.getBoolean("admin_master", false)
        tierBadge.text = if (isMaster) "ULTRA" else if (days > 0) "VIP ${days}D" else "FREE"
        tierBadge.background = if (isMaster || days > 0) gradPill(activeTheme.primary, activeTheme.secondary, 12f) else styledCard(Color.argb(165, 24, 24, 48), 90, 12f)

        val statusLine = if (isMaster) "ADMIN ULTRA (UNLIMITED)" else if (days > 0) "VIP PRO ACTIVE • $days Days Left" else "FREE TIER (Not Subscribed)"
        deviceInfoText.text = "Phone: $devName\nDevice ID: $devId\nStatus: $statusLine"
        upiDisplayText.text = "UPI ID: ${getAdminUpi()}  •  ₹150/Mo"

        val t = GamingEngine.getTelemetry(this)
        teleRam.text = t["ram"]?.substringBefore(" ") ?: "--"
        teleTemp.text = t["temp"] ?: "--"
        teleHz.text = "${GamingEngine.getLiveFps(this)} FPS"
        Thread {
            val p = GamingEngine.measurePingMs()
            runOnUiThread { telePing.text = if (p > 0) "${p}ms" else "NET" }
        }.start()
    }

    private fun launchUpiPayment() {
        val upi = getAdminUpi()
        if (upi == "set-your-upi@okaxis") {
            toast("Please set your UPI ID in the Admin Panel first!")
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
            val utr = utrInput.text.toString().trim()
            verifyStatusText.text = "Scanning screenshot EXIF, ELA pixels & UTR..."
            verifyStatusText.setTextColor(activeTheme.accent)
            Thread {
                val res = PaymentVerifier.verifyScreenshot(this, uri, utr)
                runOnUiThread {
                    verifyStatusText.text = "${res.title}\n${res.report}"
                    verifyStatusText.setTextColor(if (res.isAuthentic) colEmerald else activeTheme.primary)
                    if (res.isAuthentic) {
                        LicenseManager.activatePaidProForDevice(this, utr) {
                            runOnUiThread { refreshStatus(); toast("VIP PRO LOCKED TO YOUR DEVICE FOR 30 DAYS!") }
                        }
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
            tv.background = if (act) gradPill(activeTheme.primary, activeTheme.secondary, 14f) else styledCard(Color.argb(150, 16, 16, 32), 85, 14f)
            tv.setTextColor(if (act) colWhite else colSilver)
        }
    }

    private fun log(msg: String) { consoleLog.text = "> $msg" }

    private fun effectiveRadius(radiusDp: Float): Float {
        val d = resources.displayMetrics.density
        return when (activeUiStyle) {
            "SHARP" -> 4f * d
            else -> radiusDp * d
        }
    }

    private fun styledCard(tint: Int, borderAlpha: Int, radiusDp: Float): LayerDrawable {
        val d = resources.displayMetrics.density
        val r = effectiveRadius(radiusDp)
        val fill = if (activeUiStyle == "OLED") Color.BLACK else tint
        val strokeColor = if (activeUiStyle == "SHARP" || activeUiStyle == "OLED") activeTheme.primary else Color.argb(borderAlpha, 255, 255, 255)
        val base = GradientDrawable().apply { setColor(fill); cornerRadius = r }
        val sheen = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.argb(42, 255, 255, 255), Color.argb(6, 255, 255, 255), Color.argb(32, Color.red(activeTheme.primary), Color.green(activeTheme.primary), Color.blue(activeTheme.primary)))).apply {
            cornerRadius = r; setStroke((1.3f * d).toInt(), strokeColor)
        }
        return LayerDrawable(arrayOf(base, sheen))
    }

    private fun gradPill(c1: Int, c2: Int, radiusDp: Float): GradientDrawable {
        val d = resources.displayMetrics.density
        return GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c1, c2)).apply {
            cornerRadius = effectiveRadius(radiusDp); setStroke((1f * d).toInt(), Color.argb(120, 255, 255, 255))
        }
    }

    private fun toast(m: String) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show() }
}
