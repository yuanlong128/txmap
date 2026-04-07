package com.xingkongweilai.txmap.ui.splash

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import androidx.annotation.Nullable
import com.amap.api.location.AMapLocationClient
import com.amap.api.maps.MapsInitializer
import com.amap.api.navi.NaviSetting
import com.amap.api.services.core.ServiceSettings
import com.example.gromoreads.GroMoreSdk
import com.example.gromoreads.GroMoreSplashListener
import com.umeng.commonsdk.UMConfigure
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.dialog.PrivacyDialog
import com.xingkongweilai.txmap.ui.main.activity.AgreementActivity
import com.xingkongweilai.txmap.ui.main.activity.GuideActivity
import com.xingkongweilai.txmap.ui.main.activity.MainActivity
import com.xingkongweilai.txmap.ui.main.base.BaseActivity
import com.xingkongweilai.txmap.ui.main.base.Const

class SplashActivity : BaseActivity() {

    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var progressBar: ProgressBar
    private lateinit var loadingRoot: View
    private lateinit var splashContainer: FrameLayout

    private var firstSplashAd: GroMoreSdk.SplashHandle? = null
    private var secondSplashAd: GroMoreSdk.SplashHandle? = null

    private var currentProgress = 0
    private var currentSplashStage = SPLASH_STAGE_NONE
    private var startupStarted = false
    private var navigationTriggered = false
    private var splashReady = false
    private var splashVisible = false
    private var secondSplashReady = false
    private var secondSplashLoadStarted = false
    private var waitingSecondSplashToShow = false

    private val fakeProgressRunnable = object : Runnable {
        override fun run() {
            if (navigationTriggered || splashVisible || !::progressBar.isInitialized) return
            if (currentProgress < MAX_FAKE_PROGRESS) {
                currentProgress = nextFakeProgress(currentProgress)
                progressBar.progress = currentProgress
            }
            mainHandler.postDelayed(this, PROGRESS_TICK_MS)
        }
    }

    private val completeProgressRunnable = object : Runnable {
        override fun run() {
            if (navigationTriggered || splashVisible || !::progressBar.isInitialized) return
            if (currentProgress < 100) {
                currentProgress = Math.min(100, currentProgress + 4)
                progressBar.progress = currentProgress
                mainHandler.postDelayed(this, PROGRESS_COMPLETE_TICK_MS)
                return
            }
            showFirstSplashUi()
        }
    }

    private val startupTimeoutRunnable = Runnable { proceedWithoutAd() }

    private val secondSplashTimeoutRunnable = object : Runnable {
        override fun run() {
            if (!waitingSecondSplashToShow || navigationTriggered || splashVisible) return
            proceedWithoutAd()
        }
    }

    override fun onCreate(@Nullable savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_initial)
        bindViews()
        checkStatus()
    }

    private fun bindViews() {
        loadingRoot = findViewById(R.id.layout_loading)
        splashContainer = findViewById(R.id.fl_splash_container)
        progressBar = findViewById(R.id.pb_initial)
        progressBar.progress = 0
    }

    private fun checkStatus() {
        if (!isPrivacyAgreed) {
            showPrivacyDialog()
            return
        }
        startStartupSequence()
    }

    private val isPrivacyAgreed: Boolean
        get() = getPrefs().getBoolean(Const.PRIVACY_AGREED, false)

    private val shouldShowGuide: Boolean
        get() = !getPrefs().getBoolean(Const.GUIDE_SHOWED, false)

    private fun getPrefs(): SharedPreferences {
        return getSharedPreferences(Const.PREF_NAME, Context.MODE_PRIVATE)
    }

    private fun startStartupSequence() {
        if (startupStarted) return
        startupStarted = true
        navigationTriggered = false
        splashReady = false
        splashVisible = false
        secondSplashReady = false
        secondSplashLoadStarted = false
        waitingSecondSplashToShow = false
        currentSplashStage = SPLASH_STAGE_NONE
        currentProgress = 0
        progressBar.progress = currentProgress
        loadingRoot.visibility = View.VISIBLE
        splashContainer.visibility = View.GONE
        destroyAllSplashAds()

        applyPrivacyConsent()
        startFakeProgress()
        mainHandler.postDelayed(startupTimeoutRunnable, STARTUP_TIMEOUT_MS)
        loadFirstSplashAd()
    }

    private fun applyPrivacyConsent() {
        MapsInitializer.updatePrivacyAgree(this, true)
        ServiceSettings.updatePrivacyAgree(this, true)
        AMapLocationClient.updatePrivacyAgree(this, true)
        NaviSetting.updatePrivacyShow(this, true, true)
        NaviSetting.updatePrivacyAgree(this, true)

        UMConfigure.preInit(this, "69ba68249a7f376488977837", "xiaomi")
        UMConfigure.init(
            this,
            "69ba68249a7f376488977837",
            "xiaomi",
            UMConfigure.DEVICE_TYPE_PHONE,
            null
        )
    }

    override fun shouldShowAd(): Boolean {
        return false
    }

    private fun loadFirstSplashAd() {
        if (!isActivityAlive || navigationTriggered) return

        destroyFirstSplashAdOnly()
        firstSplashAd = GroMoreSdk.preloadSplashAd(this, object : GroMoreSplashListener() {
            override fun onRendered() {
                runOnUiThread {
                    if (!isActivityAlive || navigationTriggered) return@runOnUiThread
                    splashReady = true
                    finishPreloadAndShowSplash()
                }
            }

            override fun onShown() {
                runOnUiThread {
                    if (!isActivityAlive || navigationTriggered) return@runOnUiThread
                    currentSplashStage = SPLASH_STAGE_FIRST
                    splashVisible = true
                    preloadSecondSplashAd()
                }
            }

            override fun onClosed(closeType: Int) {
                Log.d("InitialActivity", "first splash close")
                runOnUiThread { handleFirstSplashClosed() }
            }

            override fun onError(code: Int, message: String) {
                Log.d("InitialActivity", "first splash error: $message")
                runOnUiThread {
                    if (!splashVisible) proceedWithoutAd()
                }
            }
        })
    }

    private fun preloadSecondSplashAd() {
        if (!isActivityAlive || navigationTriggered || secondSplashLoadStarted || secondSplashReady) return

        secondSplashLoadStarted = true
        destroySecondSplashAdOnly()
        secondSplashAd = GroMoreSdk.preloadSplashAd(this, object : GroMoreSplashListener() {
            override fun onRendered() {
                runOnUiThread {
                    if (!isActivityAlive || navigationTriggered)
                        return@runOnUiThread
                    secondSplashLoadStarted = false
                    secondSplashReady = true
                    if (waitingSecondSplashToShow && !splashVisible) {
                        showSecondSplashUi()
                    }
                }
            }

            override fun onShown() {
                runOnUiThread {
                    if (!isActivityAlive || navigationTriggered) return@runOnUiThread
                    waitingSecondSplashToShow = false
                    splashVisible = true
                    currentSplashStage = SPLASH_STAGE_SECOND
                    mainHandler.removeCallbacks(secondSplashTimeoutRunnable)
                }
            }

            override fun onClosed(closeType: Int) {
                Log.d("InitialActivity", "second splash close")
                runOnUiThread { navigateNext() }
            }

            override fun onError(code: Int, message: String) {
                Log.d("InitialActivity", "second splash error: $message")
                runOnUiThread {
                    secondSplashLoadStarted = false
                    secondSplashReady = false
                    secondSplashAd = null
                    if (waitingSecondSplashToShow || currentSplashStage == SPLASH_STAGE_SECOND) {
                        proceedWithoutAd()
                    }
                }
            }
        })
    }

    private fun showFirstSplashUi() {
        if (splashVisible || navigationTriggered) return
        stopFakeProgress()
        mainHandler.removeCallbacks(completeProgressRunnable)
        mainHandler.removeCallbacks(startupTimeoutRunnable)
        currentProgress = 100
        progressBar.progress = currentProgress
        splashContainer.visibility = View.VISIBLE
        loadingRoot.visibility = View.GONE

        if (firstSplashAd == null || !firstSplashAd!!.show(splashContainer)) {
            splashContainer.visibility = View.GONE
            proceedWithoutAd()
            return
        }
        splashVisible = true
        currentSplashStage = SPLASH_STAGE_FIRST
    }

    private fun showSecondSplashUi() {
        if (navigationTriggered) return
        waitingSecondSplashToShow = false
        mainHandler.removeCallbacks(secondSplashTimeoutRunnable)
        splashContainer.visibility = View.VISIBLE
        loadingRoot.visibility = View.GONE

        if (secondSplashAd == null || !secondSplashAd!!.show(splashContainer)) {
            proceedWithoutAd()
            return
        }
        splashVisible = true
        currentSplashStage = SPLASH_STAGE_SECOND
    }

    private fun handleFirstSplashClosed() {
        if (navigationTriggered) return
        splashVisible = false
        currentSplashStage = SPLASH_STAGE_NONE
        firstSplashAd = null

        if (secondSplashReady && secondSplashAd != null) {
            showSecondSplashUi()
            return
        }

        waitingSecondSplashToShow = true
        preloadSecondSplashAd()
        mainHandler.removeCallbacks(secondSplashTimeoutRunnable)
        mainHandler.postDelayed(secondSplashTimeoutRunnable, SECOND_SPLASH_TIMEOUT_MS)
    }

    private fun finishPreloadAndShowSplash() {
        if (!splashReady || splashVisible || navigationTriggered) return
        stopFakeProgress()
        mainHandler.removeCallbacks(startupTimeoutRunnable)
        mainHandler.removeCallbacks(completeProgressRunnable)
        mainHandler.post(completeProgressRunnable)
    }

    private fun proceedWithoutAd() {
        if (navigationTriggered || splashVisible) return
        waitingSecondSplashToShow = false
        secondSplashReady = false
        secondSplashLoadStarted = false
        currentSplashStage = SPLASH_STAGE_NONE
        stopFakeProgress()
        mainHandler.removeCallbacks(completeProgressRunnable)
        mainHandler.removeCallbacks(startupTimeoutRunnable)
        mainHandler.removeCallbacks(secondSplashTimeoutRunnable)
        destroyAllSplashAds()
        currentProgress = 100
        progressBar.progress = currentProgress
        mainHandler.postDelayed({ navigateNext() }, 150)
    }

    private fun navigateNext() {
        if (navigationTriggered || !isActivityAlive) return
        navigationTriggered = true
        waitingSecondSplashToShow = false
        stopFakeProgress()
        mainHandler.removeCallbacks(completeProgressRunnable)
        mainHandler.removeCallbacks(startupTimeoutRunnable)
        mainHandler.removeCallbacks(secondSplashTimeoutRunnable)

        val target = if (shouldShowGuide) GuideActivity::class.java else MainActivity::class.java
        startActivity(Intent(this, target))
        finish()
    }

    private fun startFakeProgress() {
        stopFakeProgress()
        mainHandler.post(fakeProgressRunnable)
    }

    private fun stopFakeProgress() {
        mainHandler.removeCallbacks(fakeProgressRunnable)
    }

    private fun nextFakeProgress(progress: Int): Int {
        return when {
            progress < 25 -> Math.min(MAX_FAKE_PROGRESS, progress + 8)
            progress < 55 -> Math.min(MAX_FAKE_PROGRESS, progress + 5)
            progress < 78 -> Math.min(MAX_FAKE_PROGRESS, progress + 3)
            else -> Math.min(MAX_FAKE_PROGRESS, progress + 1)
        }
    }

    private val isActivityAlive: Boolean
        get() = !isFinishing && !isDestroyed

    private fun destroyFirstSplashAdOnly() {
        firstSplashAd?.destroy()
        firstSplashAd = null
    }

    private fun destroySecondSplashAdOnly() {
        secondSplashAd?.destroy()
        secondSplashAd = null
    }

    private fun destroyAllSplashAds() {
        destroyFirstSplashAdOnly()
        destroySecondSplashAdOnly()
    }

    private fun showPrivacyDialog() {
        val privacyDialog = PrivacyDialog(this)
        privacyDialog.setOnPrivacyListener(object : PrivacyDialog.OnPrivacyListener {
            override fun onAgree() {
                privacyDialog.dismiss()
                getPrefs().edit().putBoolean(Const.PRIVACY_AGREED, true).apply()
                startStartupSequence()
            }

            override fun onDisagree() {
                privacyDialog.dismiss()
                finish()
            }

            override fun onPrivacyClick() {
                AgreementActivity.startPrivacy(this@SplashActivity)
            }

            override fun onUserAgreementClick() {
                AgreementActivity.startUserAgreement(this@SplashActivity)
            }
        })
        privacyDialog.show()
    }

    override fun onDestroy() {
        stopFakeProgress()
        mainHandler.removeCallbacks(completeProgressRunnable)
        mainHandler.removeCallbacks(startupTimeoutRunnable)
        mainHandler.removeCallbacks(secondSplashTimeoutRunnable)
        destroyAllSplashAds()
        super.onDestroy()
    }

    companion object {
        private const val STARTUP_TIMEOUT_MS = 8000L
        private const val SECOND_SPLASH_TIMEOUT_MS = 3000L
        private const val PROGRESS_TICK_MS = 120L
        private const val PROGRESS_COMPLETE_TICK_MS = 24L
        private const val MAX_FAKE_PROGRESS = 92

        private const val SPLASH_STAGE_NONE = 0
        private const val SPLASH_STAGE_FIRST = 1
        private const val SPLASH_STAGE_SECOND = 2
    }
}