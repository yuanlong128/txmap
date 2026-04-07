package com.xingkongweilai.txmap.ui.main.activity

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.amap.api.maps.MapsInitializer
import com.xingkongweilai.txmap.databinding.ActivityRecipeSearchBinding
import com.xingkongweilai.txmap.ui.main.adapter.SeaHistoryAdapter
import com.xingkongweilai.txmap.utils.MmkvUtils
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.gyf.immersionbar.ImmersionBar

class RecipeSearchActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRecipeSearchBinding
    private lateinit var historyList: MutableList<String>
    // 关键修改1：保存SeaHistoryAdapter引用，方便后续刷新
    private lateinit var seaHistoryAdapter: SeaHistoryAdapter
    private lateinit var startForResult: ActivityResultLauncher<Intent>
    
    // 定位权限相关
    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        var grantedAll = true
        permissions.entries.forEach { entry ->
            if (!entry.value) {
                grantedAll = false
            }
        }
        
        if (grantedAll) {
            // 权限获取成功，执行搜索
            val searchContent = binding.etSearch.text.toString().trim()
            if (searchContent.isNotEmpty()) {
                initRecipe(searchContent)
            }
        } else {
            Toast.makeText(this, "定位权限未授权", Toast.LENGTH_SHORT).show()
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecipeSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ImmersionBar.with(this)
            .statusBarDarkFont(true)
            .init()
        startForResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            //  showAd("detailBackInsert")
        }

        initView()
        initData()

        MapsInitializer.updatePrivacyAgree(this, true)
        MapsInitializer.updatePrivacyShow(this, true, true)
    }

    private fun initView() {
//        showAd("detailOpenInsert")
        // 初始化历史列表（确保每次进入都从Mmkv读取最新数据）
        historyList = MmkvUtils.getList("seaHistory", String::class.java)?.toMutableList() ?: mutableListOf()
        // 关键修改2：初始化历史列表布局显示状态
        updateHistoryLayoutVisibility()

        binding.etSearch.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                // 1. 隐藏软键盘
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)

                // 2. 获取输入内容，处理搜索逻辑
                val searchContent = v.text.toString().trim()
                if (searchContent.isNotEmpty()) {
                    // 新增历史：去重 + 添加 + 保存 + 刷新
                    if (!historyList.contains(searchContent)) {
                        historyList.add(0, searchContent) // 关键优化：新增历史放在最前面
                        // 保存到Mmkv
                        MmkvUtils.putList("seaHistory", historyList)
                        // 关键修改3：刷新历史列表Adapter
                        seaHistoryAdapter.notifyDataSetChanged()
                        // 刷新布局显示状态（有数据则显示）
                        updateHistoryLayoutVisibility()
                    }
                    
                    // 检查定位权限
                    if (checkPermissions()) {
                        // 权限已授予，执行搜索
                        initRecipe(searchContent)
                    } else {
                        // 权限未授予，申请权限
                        requestPermissionLauncher.launch(permissions)
                    }
                } else {
                    Toast.makeText(this, "请输入搜索内容", Toast.LENGTH_SHORT).show()
                }
                return@setOnEditorActionListener true
            }
            false
        }

        binding.ivBack.setOnClickListener { finish() }
        binding.ivDetele.setOnClickListener {
            // 关键修改4：删除历史的完整逻辑
            // 1. 清空内存中的历史列表
            historyList.clear()
            // 2. 从Mmkv中删除key（确保彻底删除）
            MmkvUtils.remove("seaHistory")
            // 3. 刷新Adapter（UI立即清空）
            seaHistoryAdapter.notifyDataSetChanged()
            // 4. 更新布局显示状态（无数据则隐藏）
            updateHistoryLayoutVisibility()
        }

        binding.rvHistory.apply {
            layoutManager = FlexboxLayoutManager(context).apply {
                flexDirection = FlexDirection.ROW
                flexWrap = FlexWrap.WRAP
                justifyContent = JustifyContent.FLEX_START
            }
            // 关键修改5：初始化并保存SeaHistoryAdapter引用
            seaHistoryAdapter = SeaHistoryAdapter(historyList) { itemData, position ->
                // 检查定位权限
                if (checkPermissions()) {
                    // 权限已授予，执行搜索
                    initRecipe(itemData)
                } else {
                    // 权限未授予，申请权限
                    requestPermissionLauncher.launch(permissions)
                }
            }
            adapter = seaHistoryAdapter
            // 保留原有事件拦截逻辑
            isClickable = false
            isFocusable = false
            setOnTouchListener { _, _ -> false }
        }

    }

    // 关键修改6：新增方法：更新历史列表布局显示/隐藏
    private fun updateHistoryLayoutVisibility() {
        if (historyList.isNotEmpty()) {
            binding.clSearch.visibility = View.VISIBLE
            binding.rvHistory.visibility = View.VISIBLE
        } else {
            binding.clSearch.visibility = View.GONE
            binding.rvHistory.visibility = View.GONE
        }
    }

    private fun initRecipe(keyword: String) {
        val intent = Intent(this@RecipeSearchActivity, HomeGoodsListActivity::class.java)
        intent.putExtra("title", "搜索结果")
        intent.putExtra("type", "1")
        intent.putExtra("classname", keyword)
        startActivity(intent)
    }

    private fun initData() {}

    /**
     * 检查定位权限
     */
    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

//    private fun showAd(adType: String) {
//        ShowAdCommon.showInteractionAd(this, adType)
//    }
}