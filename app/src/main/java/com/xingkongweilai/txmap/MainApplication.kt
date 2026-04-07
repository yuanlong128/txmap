package com.xingkongweilai.txmap

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.amap.api.location.AMapLocationClient
import com.example.gromoreads.GroMoreAdEvent
import com.tencent.bugly.crashreport.CrashReport
import com.xingkongweilai.ads.gromore.GroMoreSdkConfig
import com.xingkongweilai.ads.gromore.GroMoreSlotConfig
import com.xingkongweilai.txmap.ui.main.activity.MainActivity
import com.xingkongweilai.txmap.ui.splash.SplashActivity
import com.xingkongweilai.txmap.utils.MmkvUtils
import com.xingkongweilai.txmap.view.LocationSnapshot
import java.util.UUID

class MainApplication : Application(), Application.ActivityLifecycleCallbacks {

    private var isInForeground = false
    private var activityReferences = 0
    private var isFirstOpen = true
    private val TAG = "MainApplication"

    // ✅ 修复在这里！！！
    companion object {
        var mCurrentLocation: LocationSnapshot? = null
    }

    override fun onCreate() {
        super.onCreate()
        CrashReport.initCrashReport(applicationContext, "0b94ce82b3", false)
        MmkvUtils.init(baseContext)
        generateEventUUID()
        registerActivityLifecycleCallbacks(this)

        AMapLocationClient.updatePrivacyShow(this, true, true)
        AMapLocationClient.updatePrivacyAgree(this, true)

        val slotConfig = GroMoreSlotConfig.Builder()
            .setSplashCodeId("103996720")
            .setRewardCodeId("YOUR_REWARD_CODE_ID")
            .setFeedCodeId("YOUR_FEED_CODE_ID")
            .setDrawCodeId("YOUR_DRAW_CODE_ID")
            .setFullScreenCodeId("103995999")
            .setBannerCodeId("YOUR_BANNER_CODE_ID")
            .build()

        val sdkConfig: GroMoreSdkConfig? = GroMoreSdkConfig.Builder("5811208", "你的应用名称")
            .setAdsEnabled(true)
            .setDebug(false)
            .setSlotConfig(slotConfig)
            .build()
    }

    override fun onActivityCreated(p0: Activity, p1: Bundle?) {
        if (p0 is MainActivity) {
            isFirstOpen = false
        }
    }

    override fun onActivityStarted(p0: Activity) {
        if (activityReferences == 0 && !isInForeground && !isFirstOpen) {
            isInForeground = true
        }
        activityReferences++
    }

    override fun onActivityResumed(p0: Activity) {}
    override fun onActivityPaused(p0: Activity) {}
    override fun onActivityStopped(p0: Activity) {
        activityReferences--
        if (activityReferences == 0 && isInForeground && !isFirstOpen) {
            isInForeground = false
            Log.d(TAG, "后台")
        }
    }

    override fun onActivitySaveInstanceState(p0: Activity, p1: Bundle) {}
    override fun onActivityDestroyed(p0: Activity) {}

    private fun restartApp() {
        val intent = Intent(applicationContext, SplashActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        intent.putExtra("backTo", true)
        startActivity(intent)
    }

    private fun generateEventUUID() {
        val uuid = UUID.randomUUID()
        MmkvUtils.putString("log_event", uuid.toString())
    }

}