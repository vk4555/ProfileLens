package com.local.profilelens
import android.app.Activity
import android.content.Context
import android.os.*
import android.view.*
import android.widget.*
import com.startapp.sdk.ads.banner.*
import com.startapp.sdk.adsbase.*
import com.startapp.sdk.adsbase.adlisteners.*

object AdManager {
    private const val PREF_NAME = "rog_ads_prefs"
    private const val KEY_GAME_ID = "unity_game_id"
    private const val KEY_TEST_MODE = "unity_test_mode"
    private const val KEY_AD_FREE_UNTIL = "ad_free_until_ms"
    private const val DEFAULT_TEST_GAME_ID = "211623065"
    private const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L
    private var initializedId: String? = null
    private var initializedTest: Boolean? = null
    private var rewardedReady = false
    private var rewardedAd: StartAppAd? = null
    private var appCtx: Context? = null
    private var bannerView: View? = null
    private var bannerSlotRef: FrameLayout? = null
    private var statusTextRef: TextView? = null
    private var actionBtnRef: TextView? = null
    private var vipCheckRef: (() -> Boolean)? = null
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() { syncUiState(); handler.postDelayed(this, 1000L) }
    }
    fun getGameId(ctx: Context): String {
        val s = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_GAME_ID, "")?.trim().orEmpty()
        return if (s.isNotEmpty() && s != "800501562" && s != "800523355") s else DEFAULT_TEST_GAME_ID
    }
    fun isTestMode(ctx: Context): Boolean {
        val pr = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val id = pr.getString(KEY_GAME_ID, "")?.trim().orEmpty()
        if (id.isEmpty() || id == "800501562" || id == "800523355") return false
        return pr.getBoolean(KEY_TEST_MODE, false)
    }
    fun saveConfig(ctx: Context, gameId: String, testMode: Boolean) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_GAME_ID, gameId.trim()).putBoolean(KEY_TEST_MODE, testMode).apply()
        initializedId = null
    }
    fun remainingAdFreeMs(ctx: Context): Long {
        val until = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_AD_FREE_UNTIL, 0L)
        return (until - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun isAdFreeActive(ctx: Context): Boolean {
        if (vipCheckRef?.invoke() == true) return true
        return remainingAdFreeMs(ctx) > 0L
    }

    fun grantTwoHours(ctx: Context) {
        val until = System.currentTimeMillis() + TWO_HOURS_MS
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_AD_FREE_UNTIL, until)
            .apply()
        syncUiState()
    }
    fun attach(
        activity: Activity,
        bannerSlot: FrameLayout,
        statusText: TextView,
        actionBtn: TextView,
        isVip: () -> Boolean
    ) {
        bannerSlotRef = bannerSlot
        statusTextRef = statusText
        actionBtnRef = actionBtn
        vipCheckRef = isVip
        initSdk(activity)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }
    private var lastAdError = ""
    fun initSdk(activity: Activity) {
        appCtx = activity.applicationContext
        val gid = getGameId(activity); val test = isTestMode(activity)
        if (initializedId == gid && initializedTest == test) {
            if (!isAdFreeActive(activity)) { loadBanner(activity); if (!rewardedReady) loadRewarded() }
            return
        }
        initializedId = gid; initializedTest = test; rewardedReady = false
        try {
            StartAppSDK.setTestAdsEnabled(test)
            StartAppSDK.initParams(activity.applicationContext, gid).setReturnAdsEnabled(false).init()
            if (!isAdFreeActive(activity)) loadBanner(activity)
            loadRewarded(); syncUiState()
        } catch (e: Exception) { lastAdError = e.message ?: "INIT_ERR"; syncUiState() }
    }
    private fun loadBanner(activity: Activity) {
        val slot = bannerSlotRef ?: return
        if (isAdFreeActive(activity)) { slot.visibility = View.GONE; return }
        if (bannerView != null) { slot.visibility = View.VISIBLE; return }
        try {
            val bv = Banner(activity, object : BannerListener {
                override fun onReceiveAd(b: View?) { activity.runOnUiThread { if (!isAdFreeActive(activity)) slot.visibility = View.VISIBLE } }
                override fun onFailedToReceiveAd(b: View?) {}
                override fun onImpression(b: View?) {}
                override fun onClick(b: View?) {}
            })
            slot.removeAllViews()
            slot.addView(bv, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
            bannerView = bv; bv.loadAd()
        } catch (_: Exception) {}
    }
    private fun destroyBanner() {
        try { bannerSlotRef?.removeAllViews(); bannerSlotRef?.visibility = View.GONE } catch (_: Exception) {}
        bannerView = null
    }
    fun loadRewarded() {
        val ctx = appCtx ?: return
        try {
            val ad = StartAppAd(ctx); rewardedAd = ad
            ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(a: Ad) { rewardedReady = true; lastAdError = ""; handler.post { syncUiState() } }
                override fun onFailedToReceiveAd(a: Ad?) { rewardedReady = false; lastAdError = a?.errorMessage ?: "NO_FILL"; handler.post { syncUiState() } }
            })
        } catch (e: Exception) { rewardedReady = false; lastAdError = e.message ?: "ERR" }
    }
    fun showRewarded(activity: Activity) {
        val act = (bannerSlotRef?.context as? Activity) ?: return
        val ad = rewardedAd
        if (ad == null || !rewardedReady) {
            Toast.makeText(act, "Ad load ho raha hai, 3 sec baad dabayein...", Toast.LENGTH_SHORT).show()
            loadRewarded(); return
        }
        var done = false
        ad.setVideoListener(object : VideoListener { override fun onVideoCompleted() { done = true } })
        ad.showAd(object : AdDisplayListener {
            override fun adHidden(a: Ad) {
                rewardedReady = false
                if (done) {
                    act.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putLong(KEY_AD_FREE_UNTIL, System.currentTimeMillis() + TWO_HOURS_MS).apply()
                    destroyBanner(); Toast.makeText(act, "2 Hours Ad-Free Activated!", Toast.LENGTH_SHORT).show()
                }
                loadRewarded(); syncUiState()
            }
            override fun adDisplayed(a: Ad) {}
            override fun adClicked(a: Ad) {}
            override fun adNotDisplayed(a: Ad) {
                rewardedReady = false; lastAdError = a.errorMessage ?: "ERR"
                Toast.makeText(act, "Ad Error: $lastAdError", Toast.LENGTH_SHORT).show()
                loadRewarded(); syncUiState()
            }
        })
    }
    fun isAdFreeActive(ctx: Context): Boolean {
        if (vipCheckRef?.invoke() == true) return true
        return remainingAdFreeMs(ctx) > 0L
    }

    fun grantTwoHours(ctx: Context) {
        val until = System.currentTimeMillis() + TWO_HOURS_MS
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_AD_FREE_UNTIL, until)
            .apply()
        syncUiState()
    }
    fun attach(
        activity: Activity,
        bannerSlot: FrameLayout,
        statusText: TextView,
        actionBtn: TextView,
        isVip: () -> Boolean
    ) {
        bannerSlotRef = bannerSlot
        statusTextRef = statusText
        actionBtnRef = actionBtn
        vipCheckRef = isVip
        initSdk(activity)
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private var lastAdError: String = ""
    private var loadedRewardedId: String = "Rewarded_Android"

    fun initSdk(activity: Activity) {
        val gid = getGameId(activity)
        val test = isTestMode(activity)
        if (initializedId == gid && initializedTest == test && (initializedId != null)) {
            if (!isAdFreeActive(activity)) {
                loadBanner(activity)
                loadRewarded()
            }
            return
        }
        initializedId = gid
        initializedTest = test
        rewardedReady = false
        UnityAds.initialize(activity.applicationContext, gid, test, object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() {
                activity.runOnUiThread {
                    if (!isAdFreeActive(activity)) loadBanner(activity)
                    loadRewarded()
                    syncUiState()
                }
            }
            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError?, message: String?) {
                lastAdError = "INIT_${error?.name ?: "ERR"}: ${message ?: ""}".trim()
                activity.runOnUiThread { syncUiState() }
            }
        })
    }

    private fun loadBanner(activity: Activity) {
        val slot = bannerSlotRef ?: return
        if (isAdFreeActive(activity)) { slot.visibility = View.GONE; return }
        if (bannerView != null) { slot.visibility = View.VISIBLE; return }
        try {
            val bv = BannerView(activity, BANNER_ID, UnityBannerSize(320, 50))
            bv.listener = object : BannerView.Listener() {
                override fun onBannerLoaded(bannerAdView: BannerView?) {
                    activity.runOnUiThread { if (!isAdFreeActive(activity)) slot.visibility = View.VISIBLE }
                }
                override fun onBannerFailedToLoad(bannerAdView: BannerView?, errorInfo: BannerErrorInfo?) {}
            }
            slot.removeAllViews()
            slot.addView(bv, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            slot.visibility = View.VISIBLE
            bannerView = bv
            bv.load()
        } catch (_: Throwable) {}
    }

    private fun destroyBanner() {
        try { bannerView?.destroy() } catch (_: Throwable) {}
        bannerView = null
        bannerSlotRef?.removeAllViews()
        bannerSlotRef?.visibility = View.GONE
    }
    private fun loadRewarded(pid: String = "Rewarded_Android") {
        if (!(initializedId != null)) return
        UnityAds.load(pid, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(placementId: String?) {
                loadedRewardedId = placementId ?: pid
                lastAdError = ""
                rewardedReady = true
                handler.post { syncUiState() }
            }
            override fun onUnityAdsFailedToLoad(placementId: String?, error: UnityAds.UnityAdsLoadError?, message: String?) {
                if (pid == "Rewarded_Android") {
                    loadRewarded("Interstitial_Android")
                    return
                }
                rewardedReady = false
                lastAdError = "${error?.name ?: "ERR"}: ${message ?: ""}".trim()
                handler.post { syncUiState() }
            }
        })
    }

    fun watchAdForTwoHours(activity: Activity) {
        if (vipCheckRef?.invoke() == true) {
            Toast.makeText(activity, "VIP Pro Active — Ads Already Disabled!", Toast.LENGTH_SHORT).show()
            return
        }
        if (!(initializedId != null)) {
            initSdk(activity)
            Toast.makeText(activity, "Loading Ad Engine... Tap again in 3s", Toast.LENGTH_SHORT).show()
            return
        }
        if (!rewardedReady) {
            loadRewarded()
            Toast.makeText(activity, if (lastAdError.isNotEmpty()) "Ad Error: $lastAdError" else "Preparing Rewarded Video... Tap again in 3s", Toast.LENGTH_LONG).show()
            return
        }
        rewardedReady = false
        UnityAds.show(activity, loadedRewardedId, object : IUnityAdsShowListener {
            override fun onUnityAdsShowFailure(placementId: String?, error: UnityAds.UnityAdsShowError?, message: String?) {
                activity.runOnUiThread {
                    Toast.makeText(activity, "Ad unavailable right now, try again", Toast.LENGTH_SHORT).show()
                    loadRewarded(); syncUiState()
                }
            }
            override fun onUnityAdsShowStart(placementId: String?) {}
            override fun onUnityAdsShowClick(placementId: String?) {}
            override fun onUnityAdsShowComplete(placementId: String?, state: UnityAds.UnityAdsShowCompletionState?) {
                activity.runOnUiThread {
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                        grantTwoHours(activity)
                        Toast.makeText(activity, "Ads Disabled for 2 Hours!", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(activity, "Watch full ad to disable ads for 2 hours", Toast.LENGTH_SHORT).show()
                    }
                    loadRewarded(); syncUiState()
                }
            }
        })
    }

    fun syncUiState() {
        val status = statusTextRef ?: return
        val btn = actionBtnRef ?: return
        val ctx = status.context
        if (vipCheckRef?.invoke() == true) {
            destroyBanner()
            status.text = "STATUS: VIP PRO ACTIVE • ZERO ADS FOREVER"
            btn.text = "VIP AD-FREE ACTIVE"
            return
        }
        val rem = remainingAdFreeMs(ctx)
        if (rem > 0L) {
            destroyBanner()
            val s = rem / 1000L
            status.text = String.format("AD-FREE ACTIVE • %02dh %02dm %02ds LEFT", s / 3600L, (s % 3600L) / 60L, s % 60L)
            btn.text = "EXTEND +2 HOURS (WATCH AD)"
        } else {
            val tag = if (isTestMode(ctx)) "TEST ADS" else "LIVE ADS"
            status.text = if (rewardedReady) "FREE MODE ($tag) • VIDEO AD READY" else "FREE MODE ($tag) • LOADING AD..."
            btn.text = "WATCH 1 AD → 2 HOURS AD-FREE"
            if (ctx is Activity && (initializedId != null) && bannerView == null) loadBanner(ctx)
        }
    }

    fun onHostPause() {
        handler.removeCallbacks(ticker)
        destroyBanner()
    }

    fun onHostResume(activity: Activity) {
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        if (!isAdFreeActive(activity) && (initializedId != null) && bannerView == null) {
            loadBanner(activity)
        }
    }
}

