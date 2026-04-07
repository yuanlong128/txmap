package com.xingkongweilai.txmap.ui.main.fragment

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.ui.main.adapter.PoiListAdapter
import com.xingkongweilai.txmap.utils.MmkvUtils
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
import com.xingkongweilai.txmap.databinding.FragmentFoodBinding
import com.xingkongweilai.txmap.ui.main.activity.RecipeSearchActivity
import com.xingkongweilai.txmap.ui.main.activity.StoreDetailsActivity
import com.amap.api.maps.MapsInitializer
import com.blankj.utilcode.util.GsonUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FoodFragment : Fragment(), PoiSearchV2.OnPoiSearchListener, AMapLocationListener, PoiListAdapter.OnItemClickListener {

    private lateinit var binding: FragmentFoodBinding
    private lateinit var locationClient: AMapLocationClient
    private val poiItems = mutableListOf<PoiItemV2>()
    private lateinit var poiSearch: PoiSearchV2
    private var currLocationPoint = LatLonPoint(39.9042, 116.4074)
    private var currLocation = LatLng(39.9042, 116.4074) // 默认位置：北京天安门
    private val SEARCH_RADIUS = 30000 // 30km radius
    private var CATEGORY = "餐饮服务"
    private var keyword = "美食"
    private lateinit var foodListAdapter: PoiListAdapter
    private var isLoading = false
    private var currentPage = 0 // 当前页码，从 0 开始
    private var totalPages = 1 // 总页数，初始为 1
    private var TAG = "FoodFragment"

    private lateinit var snackbar: PermissionSnackbar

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
                initLocation()
                initList()

            } else {
                Toast.makeText(context, "$permissionName 权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapsInitializer.updatePrivacyShow(requireContext(), true, true)
        MapsInitializer.updatePrivacyAgree(requireContext(), true)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentFoodBinding.inflate(layoutInflater)


        
        if (checkPermissions()) {
            binding.btnLocaltion.visibility = View.GONE
            initList()
            initLocation()
        } else {
//            Toast.makeText(requireContext(), "需要位置权限才能获取附近美食", Toast.LENGTH_SHORT).show()
        }

        binding.rlSou.setOnClickListener {
            val intent = Intent(requireContext(), RecipeSearchActivity::class.java)
            startActivity(intent)
        }

        binding.etSearch.setOnClickListener {
            val intent = Intent(requireContext(), RecipeSearchActivity::class.java)
            startActivity(intent)
        }


        binding.btnLocaltion.setOnClickListener {
            requestLocationPermissions()
        }

        
        return binding.root
    }

    private fun requestLocationPermissions() {
        showSnarkBar()
        requestPermissionLauncher.launch(permissions)
    }

    private fun showSnarkBar() {
        snackbar = PermissionSnackbar(requireContext(), binding.root)
        snackbar.show("权限使用说明", "申请位置信息权限，用于展示当前位置附近的商家信息")
    }

    private fun initLocation() {
        try {
            locationClient = AMapLocationClient(requireContext())
            locationClient.setLocationListener(this)

            val locationOption = AMapLocationClientOption()
            locationOption.locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
            locationOption.isOnceLocation = true
            locationOption.isOnceLocationLatest = true

            locationClient.setLocationOption(locationOption)
            locationClient.startLocation()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to init location: ${e.message}")
            // 如果定位失败，使用默认位置进行搜索
            searchNearby(keyword, 1)
        }
    }

    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    private fun initList() {
        val layoutManager = GridLayoutManager(context, 2) // 每行2个项目
        foodListAdapter = PoiListAdapter(requireContext(), poiItems, currLocation, this, 4)

        binding.recFoodlist.layoutManager = layoutManager
        binding.recFoodlist.adapter = foodListAdapter

        // ========== 列表 item 之间间距 10dp（修复版）==========
        binding.recFoodlist.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect,
                view: View,
                parent: RecyclerView,
                state: RecyclerView.State
            ) {
                val space = dp2px(10)
                outRect.left = space / 2
                outRect.right = space / 2
                outRect.bottom = space
            }
        })

        binding.recFoodlist.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy > 0) {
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

    // dp转px工具方法
    private fun dp2px(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density + 0.5f).toInt()
    }

    private fun loadNextPage() {
        if (isLoading || currentPage + 1 >= totalPages || poiItems.size >= 50) {
            return
        }
        currentPage++
        searchNearby(keyword, currentPage)
    }

    private fun searchNearby(keyword: String, page: Int) {
        isLoading = true

        try {
            // Setup POI search query
            val query = PoiSearchV2.Query(keyword, CATEGORY, "")
            query.pageSize = 10 // Results per page
            query.pageNum = page // First page
            query.showFields.value = PoiSearchV2.ShowFields.ALL

            // Initialize POI search
            poiSearch = PoiSearchV2(context, query)
            poiSearch.setOnPoiSearchListener(this)
            poiSearch.bound = PoiSearchV2.SearchBound(currLocationPoint, SEARCH_RADIUS)

            // Perform async search
            lifecycleScope.launch(Dispatchers.IO) {
                poiSearch.searchPOIAsyn()
            }

        } catch (e: AMapException) {
            activity?.runOnUiThread {
                isLoading = false
                Toast.makeText(context, "搜索错误: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPoiSearched(result: PoiResultV2?, rCode: Int) {
        activity?.runOnUiThread {
            isLoading = false

            if (rCode == AMapException.CODE_AMAP_SUCCESS && result != null) {
                // 更新总页数
                totalPages = result.count
                // 清除列表仅在第一页时
                if (currentPage == 0) {
                    poiItems.clear()
                }
                val poiList: MutableList<PoiItemV2> = mutableListOf()
                result.pois.map { item ->
                    if (item.photos.isNotEmpty() && poiItems.size + poiList.size < 50) {
                        poiList.add(item)
                    }
                }

                poiItems.addAll(poiList)
                foodListAdapter.notifyDataSetChanged()
                if (poiItems.isEmpty()) {
                    Toast.makeText(context, "未找到附近的美食", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "搜索失败: $rCode", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPoiItemSearched(p0: PoiItemV2?, p1: Int) {

    }

    override fun onLocationChanged(aMapLocation: AMapLocation?) {
        if (aMapLocation != null && aMapLocation.errorCode == 0) {
            currLocation = LatLng(aMapLocation.latitude, aMapLocation.longitude)
            currLocationPoint = LatLonPoint(aMapLocation.latitude, aMapLocation.longitude)

            val latLng = LatLng(currLocation!!.latitude, currLocation!!.longitude)
            MmkvUtils.putObject("locationLatLng", latLng)

            Log.d(TAG, "Location obtained: $currLocation")
            // 更新适配器中的定位信息
            foodListAdapter.setCurrentLocation(currLocation)
            // 获取到位置后搜索附近的美食
            searchNearby(keyword, 1)
        } else {
            val errorMessage = aMapLocation?.errorInfo ?: "Unknown error"
            Log.e(TAG, "定位失败: $errorMessage")
            // 定位失败时使用默认位置进行搜索
            searchNearby(keyword, 1)
        }
        locationClient.stopLocation()
    }

    override fun onItemClick(position: Int, poi: PoiItemV2) {
        val item = GsonUtils.toJson(poi)
        val intent = Intent(requireContext(), StoreDetailsActivity::class.java)
        intent.putExtra("item", item)
        intent.putExtra("currentLocation", currLocation)
        startActivity(intent)
    }

    override fun onPhoneClick(phoneNumber: String) {
        // 可以在这里添加拨打电话的功能
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::locationClient.isInitialized) {
            locationClient.onDestroy()
        }
    }
}