package com.xingkongweilai.txmap.ui.splash

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.Toast
import androidx.annotation.Nullable
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.ui.main.activity.GuideActivity
import com.xingkongweilai.txmap.ui.main.activity.MainActivity
import com.xingkongweilai.txmap.ui.main.base.BaseActivity
import com.xingkongweilai.txmap.dialog.PrivacyDialog
import com.amap.api.location.AMapLocationClient
import com.amap.api.maps.MapsInitializer
import com.amap.api.services.core.ServiceSettings

/**
 * 启动页
 */
class SplashActivity : BaseActivity() {

    private val PREF_NAME = "app_prefs"
    private val KEY_PRIVACY_AGREED = "privacy_agreed"
    private val KEY_GUIDE_SHOWED = "guide_showed"

    private lateinit var progressBar: ProgressBar


    override fun onCreate(@Nullable savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_initial)
        progressBar = findViewById(R.id.progressBar)
        progressBar.max = 100

        checkStatus()
    }

    private fun checkStatus() {
        val sp = getSharedPreferences(PREF_NAME, MODE_PRIVATE)
        val isPrivacyAgreed = sp.getBoolean(KEY_PRIVACY_AGREED, false)
        val isGuideShowed = sp.getBoolean(KEY_GUIDE_SHOWED, false)

        if (!isPrivacyAgreed) {
            // 未同意协议，显示弹窗
            showPrivacyDialog()
        } else {
            // 已同意协议，更新 AMap 隐私状态
            updateAMapPrivacyAgree()
            // 延迟1秒根据引导页状态跳转
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isGuideShowed) {
                    startActivity(GuideActivity::class.java)
                } else {
                    startActivity(MainActivity::class.java)
                }
                finish()
            }, 1000)
        }
    }

    private fun updateAMapPrivacyAgree() {
        MapsInitializer.updatePrivacyAgree(this, true)
        ServiceSettings.updatePrivacyAgree(this, true)
        AMapLocationClient.updatePrivacyAgree(this, true)
    }


    fun progressNum(i: Int) {

    }

    private fun showPrivacyDialog() {
        val privacyDialog = PrivacyDialog(this)
        privacyDialog.setOnPrivacyListener(object : PrivacyDialog.OnPrivacyListener {
            override fun onAgree() {
                privacyDialog.dismiss()
                // 保存协议同意状态
                getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_PRIVACY_AGREED, true)
                    .apply()

                // 更新 AMap 隐私状态
                updateAMapPrivacyAgree()

                // 跳转至导航页
                startActivity(GuideActivity::class.java)
                finish()
            }

            override fun onDisagree() {
                privacyDialog.dismiss()
                finish() // 退出应用
            }

            override fun onPrivacyClick() {
                Toast.makeText(this@SplashActivity, "跳转至隐私政策", Toast.LENGTH_SHORT).show()
            }

            override fun onUserAgreementClick() {
                Toast.makeText(this@SplashActivity, "跳转至用户协议", Toast.LENGTH_SHORT).show()
            }
        })
        privacyDialog.show()
    }

}