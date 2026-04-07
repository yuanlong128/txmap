package com.xingkongweilai.txmap.ui.main.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.databinding.ActivityPoiListBinding
import com.xingkongweilai.txmap.ui.main.adapter.PoiListAdapter
import com.xingkongweilai.txmap.utils.MmkvUtils
import com.xingkongweilai.txmap.utils.RecyclerSpace
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener
import com.amap.api.maps.model.LatLng
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItemV2
import com.amap.api.services.poisearch.PoiResultV2
import com.amap.api.services.poisearch.PoiSearchV2
import com.blankj.utilcode.util.ActivityUtils
import com.blankj.utilcode.util.GsonUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.gyf.immersionbar.ImmersionBar
import com.hjq.bar.OnTitleBarListener
import com.hjq.bar.TitleBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PoiListActivity : AppCompatActivity(), PoiSearchV2.OnPoiSearchListener,
    PoiListAdapter.OnItemClickListener, AMapLocationListener {

    private lateinit var binding: ActivityPoiListBinding

    private lateinit var poiListAdapter: PoiListAdapter
    private val poiItems = mutableListOf<PoiItemV2>()
    private lateinit var startForResult: ActivityResultLauncher<Intent>
    private lateinit var poiSearch: PoiSearchV2

    private var currentLocation = LatLonPoint(39.9042, 116.4074)
    private var curtLocation = LatLng(39.9042, 116.4074)
    private val SEARCH_RADIUS = 5000
    private var CATEGORY = ""
    private var keyword = ""
    private var title = ""
    private var mEndLocation: LatLng? = null
    private var mCurrentLocation: LatLng? = null
    private lateinit var locationClient: AMapLocationClient
    private lateinit var currLocation: LatLng
    private var mPoi: PoiItemV2? = null
    private lateinit var snackbar: PermissionSnackbar

    private var TAG = "PoiListActivity"
    private var isLoading = false
    private var currentPage = 0 // 当前页码，从 0 开始
    private var totalPages = 1 // 总页数，初始为 1


    private var context: Context? = null

    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.entries.forEach { entry ->
            val permissionName = entry.key
            val isGranted = entry.value
            snackbar.dismiss()
            if (isGranted) {
                binding.btnLocaltion.visibility = View.GONE

                initLocationClient()

            } else {
                Toast.makeText(context, "$permissionName 权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        context = this


        binding = ActivityPoiListBinding.inflate(layoutInflater)

        if (checkPermissions()) {
            binding.btnLocaltion.visibility = View.GONE
            initLocationClient()
        }


        binding.btnLocaltion.setOnClickListener {
            requestLocationPermissions()
        }


        startForResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
//            showAd()
        }

        setContentView(binding.root)
        ImmersionBar.with(this)
            .statusBarDarkFont(true)
            .statusBarColor(R.color.white)
            .init()
        //本地坐标
        val locationLatlon: LatLng? = MmkvUtils.getObject("locationLatLng", LatLng::class.java)

        locationLatlon?.let {
            curtLocation = LatLng(locationLatlon.latitude, locationLatlon.longitude)

            currentLocation = LatLonPoint(locationLatlon.latitude, locationLatlon.longitude)
        }

        if (intent != null) {

            val category = intent.getStringExtra("category")

            Log.d(TAG, "category:" + category)

            when (category) {
                "food" -> {
                    CATEGORY = "餐饮服务"
                    keyword = "美食"
                    title = "美食"
                }

                "hotel" -> {
                    CATEGORY = "宾馆酒店"
                    keyword = "宾馆酒店"
                    title = "酒店"
                }

                "gas" -> {
                    CATEGORY = "加油站"
                    keyword = "加油站"
                    title = "加油站"
                }

                "market" -> {
                    CATEGORY = "超级市场"
                    keyword = "超市"
                    title = "超市"
                }

                "hospital" -> {
                    CATEGORY = "医疗保健服务"
                    keyword = "医院"
                    title = "医院"
                }

                "bank" -> {
                    CATEGORY = "银行"
                    keyword = "银行"
                    title = "银行"
                }

                "stop" -> {
                    CATEGORY = "停车场"
                    keyword = "停车场"
                    title = "停车场"
                }

                "landscape" -> {
                    CATEGORY = "风景名胜"
                    keyword = "美景"
                    title = "景点"
                }

                "cdz" -> {
                    CATEGORY = "充电站"
                    keyword = "充电站"
                    title = "充电"
                }

                "xc" -> {
                    CATEGORY = "洗车场"
                    keyword = "洗车场"
                    title = "洗车"
                }

                "carRepair" -> { // 修车（Fragment传递"carRepair"）
                    CATEGORY = "汽车维修"
                    keyword = "汽车维修"
                    title = "修车"
                }

                "cinema" -> { // 电影院（Fragment传递"cinema"）
                    CATEGORY = "影剧院"
                    keyword = "电影院"
                    title = "电影院"
                }

                "yd" -> {
                    CATEGORY = "医疗保健服务"
                    keyword = "医院"
                    title = "药店"
                }
            }
            binding.tbHead.title = title

            initList()

            searchNearby(keyword, 1)
        }

        binding.tbHead.setOnTitleBarListener(object : OnTitleBarListener {
            override fun onLeftClick(titleBar: TitleBar) {
                finish()
            }
        })

//        showAd()
    }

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

    private fun initLocationClient() {
        try {

            locationClient = AMapLocationClient(context)
            locationClient.setLocationListener(this)

            val locationOption = AMapLocationClientOption().apply {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isOnceLocation = true // Single location request
                interval = 2000 // Location interval (not used for single location)
                isNeedAddress = true // Include address information
            }
            locationClient.setLocationOption(locationOption)

            locationClient.startLocation()
        } catch (e: Exception) {
            Toast.makeText(context, "Location init failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestLocationPermissions() {
        showSnarkBar()
        requestPermissionLauncher.launch(permissions)
    }

    private fun showSnarkBar() {
        snackbar = PermissionSnackbar(this, binding.root)
        snackbar.show("权限使用说明", "申请位置信息权限，用于展示当前位置附近的商家信息")
    }

    fun initList() {

        val layoutManager = LinearLayoutManager(this)
        poiListAdapter = PoiListAdapter(this, poiItems, curtLocation, this, 4)
        binding.poiList.apply {

            this.layoutManager = layoutManager
            adapter = poiListAdapter

            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    if (dy > 0) { // 仅在向下滚动时检查
                        val visibleItemCount = layoutManager.childCount
                        val totalItemCount = layoutManager.itemCount
                        val pastVisibleItems = layoutManager.findFirstVisibleItemPosition()

                        if (!isLoading && (visibleItemCount + pastVisibleItems) >= totalItemCount - 2) {
                            // 接近列表底部，加载下一页
                            loadNextPage()
                        }
                    }
                }
            })

        }
        binding.poiList.addItemDecoration(RecyclerSpace(this, 5, R.color.transparent))
    }

    private fun loadNextPage() {
        if (isLoading || currentPage + 1 >= totalPages) {
//            if (currentPage + 1 >= totalPages) {
//                Toast.makeText(context, "已加载所有数据", Toast.LENGTH_SHORT).show()
//            }
            return
        }
        currentPage++
        searchNearby(keyword, currentPage)
    }

    private fun searchNearby(keyword: String, page: Int) {
        if (isLoading) return // 防止重复请求
        isLoading = true

        try {
            // Setup POI search query
            val query = PoiSearchV2.Query(keyword, CATEGORY, "")
            query.pageSize = 10 // Results per page
            query.pageNum = page // First page
            query.showFields.value = PoiSearchV2.ShowFields.ALL

            // Initialize POI search
            poiSearch = PoiSearchV2(this, query)
            poiSearch.setOnPoiSearchListener(this)
            poiSearch.bound = PoiSearchV2.SearchBound(currentLocation, SEARCH_RADIUS)

            // Perform async search
            lifecycleScope.launch(Dispatchers.IO) {
                poiSearch.searchPOIAsyn()
            }

        } catch (e: AMapException) {
            runOnUiThread {
                isLoading = false
                Toast.makeText(this, "搜索错误: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPoiSearched(result: PoiResultV2?, rCode: Int) {
        runOnUiThread {
            isLoading = false
            if (rCode == AMapException.CODE_AMAP_SUCCESS && result != null) {
                // 更新总页数
                totalPages = result.count
                // 清除列表仅在第一页时
                if (currentPage == 0) {
                    poiItems.clear()
                }
                Log.d(TAG, "pois" + result.pois.toString())

                poiItems.addAll(result.pois)
                poiListAdapter.notifyDataSetChanged()
                if (poiItems.isEmpty()) {
                    Toast.makeText(this, "No restaurants found", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Search failed: $rCode", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPoiItemSearched(p0: PoiItemV2?, p1: Int) {

    }

    override fun onItemClick(position: Int, poi: PoiItemV2) {
//        val item = GsonUtils.toJson(poi)
//        val intent = Intent(this, StoreDetailsActivity::class.java)
//        // 传递 PoiItemV2 对象（添加空值判断）
//        if (poi != null) {
//            intent.putExtra("item", item)
//        }
//        intent.putExtra("currentLocation", curtLocation)
//        startForResult.launch(intent)
    }

    override fun onPhoneClick(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL)
        intent.data = Uri.parse("tel:$phoneNumber")
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "未找到拨号应用", Toast.LENGTH_SHORT).show()
        }
    }

//    override fun onPhoneClick(poi: PoiItemV2 ) {
//        receiveDataFromPreviousPage(poi)
//        if (mPoi != null) {
//            Log.d(TAG, Gson().toJson(mPoi))
//            initEndLocation() // 初始化终点坐标（商家位置）
//        } else {
//            Toast.makeText(this, "数据加载失败", Toast.LENGTH_SHORT).show()
//            return
//        }
//        if (mEndLocation == null) {
//            Toast.makeText(this, "无法获取商家位置", Toast.LENGTH_SHORT).show()
//            return
//        }
//        showBottomSheetDialog(mEndLocation!!) // 传入商家坐标作为终点
//    }


    private fun initEndLocation() {
        val poi = mPoi ?: run {
            Log.e(TAG, "初始化终点坐标失败：POI为空")
            return
        }
        val poiLatLon = poi.latLonPoint ?: run {
            Log.e(TAG, "初始化终点坐标失败：POI经纬度为空")
            return
        }
        mEndLocation = LatLng(poiLatLon.latitude, poiLatLon.longitude)
        Log.d(TAG, "商家坐标：${mEndLocation!!.latitude},${mEndLocation!!.longitude}")
    }

    private fun showBottomSheetDialog(endPoint: LatLng) {
        val bottomSheetDialog = BottomSheetDialog(this@PoiListActivity)
        val view = LayoutInflater.from(context).inflate(R.layout.map_bottom_menu, null)
        bottomSheetDialog.setContentView(view)

        // 高德地图导航
        view.findViewById<View>(R.id.tv_amap).setOnClickListener {
            bottomSheetDialog.dismiss()
            if (mCurrentLocation == null) {
                Toast.makeText(context, "无法获取当前位置", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            openNavigationApp("amap", mCurrentLocation!!, endPoint)
        }

        // 百度地图导航
        view.findViewById<View>(R.id.tv_baidumap).setOnClickListener {
            bottomSheetDialog.dismiss()
            if (mCurrentLocation == null) {
                Toast.makeText(context, "无法获取当前位置", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            openNavigationApp("baidu", mCurrentLocation!!, endPoint)
        }

        bottomSheetDialog.show()
    }

    private fun openNavigationApp(appType: String, startPoint: LatLng, endPoint: LatLng) {
        val intent = Intent()
        try {
            Log.d(
                TAG, "导航参数：起点=${startPoint.latitude},${startPoint.longitude}" +
                        "，终点=${endPoint.latitude},${endPoint.longitude}"
            )

            if (appType == "amap") {
                // 高德地图导航（GCJ02坐标）
                intent.action = "android.intent.action.VIEW"
                intent.addCategory("android.intent.category.DEFAULT")
                intent.data = Uri.parse(
                    String.format(
                        "amapuri://route/plan/?dlat=%f&dlon=%f&dname=%s&slat=%f&slon=%f&sname=我的位置&dev=0&t=0",
                        endPoint.latitude,
                        endPoint.longitude,
                        mPoi?.title ?: "目的地",
                        startPoint.latitude,
                        startPoint.longitude
                    )
                )
            } else if (appType == "baidu") {
                // 百度地图导航（GCJ02转BD09）
                val bdStart = gcj02ToBd09(startPoint.latitude, startPoint.longitude)
                val bdEnd = gcj02ToBd09(endPoint.latitude, endPoint.longitude)
                intent.data = Uri.parse(
                    String.format(
                        "baidumap://map/direction?origin=latlng:%f,%f|name:我的位置&destination=latlng:%f,%f|name:%s&mode=driving&coord_type=bd09ll",
                        bdStart.latitude,
                        bdStart.longitude,
                        bdEnd.latitude,
                        bdEnd.longitude,
                        mPoi?.title ?: "目的地"
                    )
                )
            }
            ActivityUtils.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "启动${if (appType == "amap") "高德" else "百度"}地图失败", e)
            Toast.makeText(
                context,
                "未安装${if (appType == "amap") "高德地图" else "百度地图"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun receiveDataFromPreviousPage(poi: PoiItemV2) {
        val item = GsonUtils.toJson(poi)
        mPoi = GsonUtils.fromJson(item, PoiItemV2::class.java)

        // 空值兜底
        if (mPoi == null) {
            Log.e(TAG, "接收 POI 对象失败，可能是混淆或传递异常")
            Toast.makeText(context, "数据加载失败", Toast.LENGTH_SHORT).show()
            return
        }

        val curLocation = MmkvUtils.getString("locationLatLng", "")
        mCurrentLocation = GsonUtils.fromJson(curLocation, LatLng::class.java)

        // 关键日志
        Log.d(TAG, "接收 POI：${mPoi?.title}")
        Log.d(
            TAG, "接收当前定位：${
                mCurrentLocation?.let { "${it.latitude},${it.longitude}" } ?: "null"
            }"
        )

        if (mCurrentLocation == null) {
            Log.w(TAG, "详情页未接收到定位数据！")
            Toast.makeText(context, "无法获取距离信息", Toast.LENGTH_SHORT).show()
        }
    }

    private fun gcj02ToBd09(lat: Double, lon: Double): LatLng {
        val x = lon
        val y = lat
        val z = Math.sqrt(x * x + y * y) + 0.00002 * Math.sin(y * Math.PI * 3000.0 / 180.0)
        val theta = Math.atan2(y, x) + 0.000003 * Math.cos(x * Math.PI * 3000.0 / 180.0)
        val bdLon = z * Math.cos(theta) + 0.0065
        val bdLat = z * Math.sin(theta) + 0.006
        return LatLng(bdLat, bdLon)
    }


//    private fun showAd() {
//        ShowAdCommon.showInteractionAd(this, "detailOpenInsert")
//    }

    override fun onLocationChanged(aMapLocation: AMapLocation?) {

        if (aMapLocation != null && aMapLocation.errorCode == 0) {

            currLocation = LatLng(aMapLocation.latitude, aMapLocation.longitude)
            curtLocation = currLocation
            currentLocation = LatLonPoint(aMapLocation.latitude, aMapLocation.longitude)

            val latLng = LatLng(currLocation.latitude, currLocation.longitude)
            MmkvUtils.putObject("locationLatLng", latLng)

            // 重新搜索附近的POI
            currentPage = 0
            searchNearby(keyword, 1)
        } else {

            val errorMessage = aMapLocation?.errorInfo ?: "Unknown error"
            Log.e(TAG, "定位失败: $errorMessage")
        }
        locationClient.stopLocation()
    }
}

private fun TitleBar.setOnTitleBarListener(listener: Any) {}
