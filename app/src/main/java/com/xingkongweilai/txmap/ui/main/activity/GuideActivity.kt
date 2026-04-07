package com.xingkongweilai.txmap.ui.main.activity

import android.os.Bundle
import com.xingkongweilai.txmap.ui.main.base.BaseActivity

/**
 * 引导页/导航页
 */
class GuideActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 标记引导页已展示
        getSharedPreferences("app_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("guide_showed", true)
            .apply()

        // 跳转到主页
        startActivity(MainActivity::class.java)
        finish()
    }
}