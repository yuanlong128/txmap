package com.xingkongweilai.txmap.ui.main.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.ActivitySearchBinding
import com.xingkongweilai.txmap.ui.main.adapter.CommonAdapter
import com.xingkongweilai.txmap.ui.main.adapter.SearchHistoryAdapter
import com.xingkongweilai.txmap.utils.SearchHistoryUtils
import com.xingkongweilai.txmap.view.LocationSnapshot
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener

class SearchActivity : AppCompatActivity(), AMapLocationListener {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var searchHistoryAdapter: SearchHistoryAdapter
    private lateinit var commonAdapter: CommonAdapter
    private val historyList = mutableListOf<SearchHistoryAdapter.SearchHistoryItem>()
    private val commonList = mutableListOf<String>()

    private var locationClient: AMapLocationClient? = null
    private var realCurrentLocation: LocationSnapshot? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 接收导航类型
        val navType = intent.getStringExtra("nav_type")
        if (!navType.isNullOrEmpty()) {
            // 显示出行方式布局
            binding.linType.visibility = View.VISIBLE
            binding.recChang.visibility = View.GONE

            // 全部先重置为灰色
            binding.rlTwo.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
            binding.rlFour.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
            binding.rlFive.setBackgroundResource(R.drawable.shape_8r_f2f2f4)

            // 根据类型选中
            when (navType) {
                "drive" -> {
                    binding.rlTwo.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                    binding.tvJiache.setTextColor(resources.getColor(R.color.color_FF0086FF))
                    binding.imgChe.setImageResource(R.mipmap.ic_gddt_18)
                }
                "ride" -> {
                    binding.rlFour.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                    binding.tvQixing.setTextColor(resources.getColor(R.color.color_FF0086FF))
                    binding.imgQixing.setImageResource(R.mipmap.ic_gddt_20)
                }
                "walk" -> {
                    binding.rlFive.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                    binding.tvBuxing.setTextColor(resources.getColor(R.color.color_FF0086FF))
                    binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_14)
                }
            }
        } else {
            // 显示常用地点列表
            binding.linType.visibility = View.GONE
            binding.recChang.visibility = View.VISIBLE
            
            // 初始化常用地点数据
            initCommonList()
        }

        initLocation()
        initViews()
        loadSearchHistory()
        setupRecyclerView()
        setListeners()
    }

    private fun initCommonList() {
        // 从HomeFragment接收参数，这里模拟一些常用地点
        commonList.clear()
        commonList.addAll(listOf(
            "大蜀山",
            "合肥南站",
            "合肥站",
            "政务区",
            "滨湖新区",
            "高新区"
        ))
    }

    private fun initLocation() {
        try {
            locationClient = AMapLocationClient(applicationContext)
            locationClient?.setLocationListener(this)

            val option = AMapLocationClientOption()
            option.locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
            option.isOnceLocation = true
            option.isNeedAddress = true
            locationClient?.setLocationOption(option)
            locationClient?.startLocation()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onLocationChanged(amapLocation: AMapLocation?) {
        locationClient?.stopLocation()
        if (amapLocation == null || amapLocation.errorCode != 0) {
            Toast.makeText(this, "定位失败", Toast.LENGTH_SHORT).show()
            return
        }

        realCurrentLocation = LocationSnapshot(
            amapLocation.latitude,
            amapLocation.longitude,
            amapLocation.city,
            amapLocation.address
        )
    }

    private fun initViews() {
    }

    private fun loadSearchHistory() {
        try {
            val searchHistory = SearchHistoryUtils.getSearchHistory(this)
            historyList.clear()
            val limitedHistory = searchHistory.take(5)
            limitedHistory.forEachIndexed { index, keyword ->
                historyList.add(SearchHistoryAdapter.SearchHistoryItem(
                    index.toString(),
                    keyword,
                    "搜索结果"
                ))
            }
        } catch (e: Exception) {
            historyList.clear()
        }
    }

    private fun setupRecyclerView() {
        // 历史搜索列表
        searchHistoryAdapter = SearchHistoryAdapter(
            this,
            historyList,
            { item -> navigateToSearchTwo(item) }, // 改这里
            { item -> navigateToSearchTwo(item) }
        )
        binding.recHistorysearch.layoutManager = LinearLayoutManager(this)
        binding.recHistorysearch.adapter = searchHistoryAdapter

        // 常用地点列表
        commonAdapter = CommonAdapter(
            this,
            commonList,
            { item -> navigateToSearchTwo(SearchHistoryAdapter.SearchHistoryItem("", item, "常用地点")) }
        )
        binding.recChang.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.recChang.adapter = commonAdapter
    }

    private fun setListeners() {
        binding.imgBack.setOnClickListener { finish() }

        binding.imgDelete.setOnClickListener {
            SearchHistoryUtils.clearHistory(this)
            historyList.clear()
            searchHistoryAdapter.notifyDataSetChanged()
            Toast.makeText(this, "已清空历史", Toast.LENGTH_SHORT).show()
        }

        binding.edtEnd.setOnClickListener {
            startActivity(Intent(this, SearchTwoActivity::class.java))
        }
        binding.edtMinelocal.setOnClickListener {
            startActivity(Intent(this, SearchTwoActivity::class.java))
        }
    }

    // ====================== 【正确跳转：先去 SearchTwo】 ======================  
    private fun navigateToSearchTwo(item: SearchHistoryAdapter.SearchHistoryItem) {
        if (realCurrentLocation == null) {
            Toast.makeText(this, "正在获取定位...", Toast.LENGTH_SHORT).show()
            locationClient?.startLocation()
            return
        }

        val intent = Intent(this, SearchTwoActivity::class.java)
        intent.putExtra("selectedEndName", item.name)
        intent.putExtra("selectedEndAddress", item.address)
        
        // 传递导航类型
        val navType = this.intent.getStringExtra("nav_type")
        if (!navType.isNullOrEmpty()) {
            intent.putExtra("nav_type", navType)
        }
        
        startActivity(intent)
    }

    private fun addToHistory(searchText: String) {
        SearchHistoryUtils.saveSearchHistory(this, searchText)
        loadSearchHistory()
        searchHistoryAdapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
        locationClient?.onDestroy()
    }
}