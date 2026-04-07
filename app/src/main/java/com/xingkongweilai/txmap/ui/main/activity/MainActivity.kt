package com.xingkongweilai.txmap.ui.main.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.xingkongweilai.txmap.databinding.ActivityMainBinding
import com.xingkongweilai.txmap.ui.main.vm.MainViewModel
import com.amap.api.maps.MapsInitializer
import com.gyf.immersionbar.ImmersionBar

/**
 *  主页
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val TAG = "MainActivity"
    private val mViewModel = MainViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initView()
        initData()
    }

    private fun initView() {
        ImmersionBar.with(this)
            .statusBarDarkFont(true)
            .init()
        val adapter = MainFragmentStateAdapter(this)
        MapsInitializer.updatePrivacyAgree(this, true)
        MapsInitializer.updatePrivacyShow(this, true, true)
        binding.viewPager.adapter = adapter
        // 缓存所有fragment
        binding.viewPager.offscreenPageLimit = mViewModel.fragments.size
        binding.viewPager.isUserInputEnabled = false
        binding.bottomTab.setTabs(mViewModel.unSelectTabImage, mViewModel.selectTabImage, mViewModel.tabTextList)
        binding.bottomTab.onTabSelected = { index ->
            binding.viewPager.currentItem = index
        }

        //权限示例
//        val permissions = listOf( Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
//        requestPermissionsWithDescription(
//            permissions = permissions,
//            description = "权限使用说明：\n拍照、录音权限用于录制视频录音场景",
//            failMsg = "未获得权限,无法继续",
//            fail = {},
//            doNotAskAgainCallback = { false },
//            success = {
//
//            },
//        )
    }

    private fun setTabs(
        unSelectTabImage: MutableList<Int>,
        selectTabImage2: MutableList<Int>,
        tabTextList: MutableList<String>
    ) {
    }

    private fun initData() {

    }

    inner class MainFragmentStateAdapter(fragmentActivity: FragmentActivity) :
        FragmentStateAdapter(fragmentActivity) {

        override fun getItemCount(): Int {
            return mViewModel.fragments.size
        }

        override fun createFragment(position: Int): Fragment {
            return mViewModel.fragments[position]
        }
    }


}