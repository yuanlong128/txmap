package com.xingkongweilai.txmap.ui.main.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.com.SearchHistory
import com.xingkongweilai.txmap.databinding.ActivityPlacesDetailsBinding
import com.xingkongweilai.txmap.ui.main.adapter.HistoryAdapter
import com.xingkongweilai.txmap.utils.SearchHistoryUtils
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener

class PlacesDetailsActivity : AppCompatActivity(), AMapLocationListener {

    private lateinit var snackbar: PermissionSnackbar
    private lateinit var locationClient: AMapLocationClient
    private lateinit var binding: ActivityPlacesDetailsBinding
    private var placeType: String? = null

    private val historyList = mutableListOf<SearchHistory>()
    private lateinit var historyAdapter: HistoryAdapter

    private var selectedLat: Double = 0.0
    private var selectedLng: Double = 0.0

    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlacesDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        placeType = intent.getStringExtra("type")
        initViews()
        setListeners()
        initHistoryList()

        binding.imgDele.setOnClickListener {
            historyList.clear()
            historyAdapter.notifyDataSetChanged()
            val sp = getSharedPreferences("search_history", MODE_PRIVATE)
            sp.edit().clear().apply()
            Toast.makeText(this, "已清空历史搜索", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initViews() {
        val hintText = when (placeType) {
            "home" -> "请输入家庭地址名称"
            "company" -> "请输入公司地址名称"
            "common" -> "请输入常用地址名称"
            else -> "请输入地址名称"
        }
        binding.tvLocalname.hint = hintText
    }

    private fun setListeners() {
        binding.ivBack.setOnClickListener { finish() }
        binding.tvBaocun.setOnClickListener { savePlace() }
        binding.rlMinelocal.setOnClickListener { checkLocationPermission() }
    }

    // ==========================
    // ✅ 只显示前 5 条历史
    // ==========================
    private fun initHistoryList() {
        binding.recHistory.layoutManager = LinearLayoutManager(this)
        val historyKeywords = SearchHistoryUtils.getSearchHistory(this)

        historyList.clear()
        val limitedList = historyKeywords.take(5) // 只取前5个

        limitedList.forEach {
            historyList.add(SearchHistory(it, it))
        }

        historyAdapter = HistoryAdapter(historyList) { item ->
            binding.tvLocalname.setText(item.address)
        }
        binding.recHistory.adapter = historyAdapter
    }

    private fun checkLocationPermission() {
        if (checkPermissions()) initLocationClient()
        else requestLocationPermissions()
    }

    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationPermissions() {
        showSnarkBar()
        requestPermissionLauncher.launch(permissions)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        snackbar.dismiss()
        var allGranted = true
        permissions.entries.forEach { if (!it.value) allGranted = false }
        if (allGranted) initLocationClient()
        else Toast.makeText(this, "权限被拒绝，无法获取位置", Toast.LENGTH_SHORT).show()
    }

    private fun showSnarkBar() {
        snackbar = PermissionSnackbar(this, window.decorView)
        snackbar.show("权限使用说明", "申请位置信息权限，用于获取当前位置")
    }

    private fun initLocationClient() {
        try {
            locationClient = AMapLocationClient(applicationContext)
            locationClient.setLocationListener(this)
            val option = AMapLocationClientOption().apply {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isOnceLocation = true
                isNeedAddress = true
            }
            locationClient.setLocationOption(option)
            locationClient.startLocation()
        } catch (e: Exception) {
            Toast.makeText(this, "定位失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onLocationChanged(location: AMapLocation?) {
        locationClient.stopLocation()
        if (location == null || location.errorCode != 0) {
            Toast.makeText(this, "定位失败", Toast.LENGTH_SHORT).show()
            return
        }
        selectedLat = location.latitude
        selectedLng = location.longitude
        binding.tvLocalname.setText(location.address)
        Toast.makeText(this, "已获取当前位置", Toast.LENGTH_SHORT).show()
    }

    private fun savePlace() {
        val name = binding.tvLocalname.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "请输入地址名称", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent()
        intent.putExtra("type", placeType)
        intent.putExtra("name", name)
        intent.putExtra("lat", selectedLat)
        intent.putExtra("lng", selectedLng)

        setResult(RESULT_OK, intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::locationClient.isInitialized) locationClient.onDestroy()
    }
}