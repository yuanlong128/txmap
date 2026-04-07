package com.xingkongweilai.txmap.ui.main.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.xingkongweilai.txmap.databinding.ActivitySceneryDetailBinding
import com.gyf.immersionbar.ImmersionBar

class SceneryDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySceneryDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySceneryDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ImmersionBar.with(this)
            .statusBarDarkFont(true)
            .init()

        binding.ivBack.setOnClickListener { finish() }

        val name = intent.getStringExtra("name") ?: ""
        val xingcheng = intent.getStringExtra("xingcheng") ?: ""
        val zhusu = intent.getStringExtra("zhusu") ?: ""
        val imageRes = intent.getIntExtra("imageRes", 0)

        binding.tvTitle.text = name
        binding.tvXing.text = xingcheng
        binding.tvZhusu.text = zhusu
        binding.ivBanner.setImageResource(imageRes)
    }
}