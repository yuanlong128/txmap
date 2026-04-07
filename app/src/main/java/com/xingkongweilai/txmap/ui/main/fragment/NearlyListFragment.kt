package com.xingkongweilai.txmap.ui.main.fragment

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.databinding.FragmentNearlyListBinding
import com.xingkongweilai.txmap.ui.main.adapter.SceneryAdapter
import com.xingkongweilai.txmap.utils.MmkvUtils
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener
import com.amap.api.maps.MapsInitializer
import com.amap.api.maps.model.LatLng
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItemV2
import com.amap.api.services.poisearch.PoiResultV2
import com.amap.api.services.poisearch.PoiSearchV2
import com.blankj.utilcode.util.GsonUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * A simple [Fragment] subclass.
 * Use the [NearlyListFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
private const val SHOW_TYPE = "type"
private const val LATLON = "latlon"

class NearlyListFragment : Fragment(), PoiSearchV2.OnPoiSearchListener, AMapLocationListener {

    private lateinit var binding: FragmentNearlyListBinding
    private var type: String? = ""

    private lateinit var locationClient: AMapLocationClient

    private val poiItems = mutableListOf<PoiItemV2>()
    private lateinit var poiSearch: PoiSearchV2
    private var currLocationPoint = LatLonPoint(39.9042, 116.4074)
    private var currLocation = LatLng(39.9042, 116.4074) // 默认位置：北京天安门
    private val SEARCH_RADIUS = 30000 // 30km radius
    private var CATEGORY = "餐饮服务"
    private var keyword = "美景"

    private lateinit var nearlyListAdapter: SceneryAdapter

    private lateinit var snackbar: PermissionSnackbar

    private var TAG = "NearlyListFragment"
    private var isLoading = false
    private var currentPage = 0 // 当前页码，从 0 开始
    private var totalPages = 1 // 总页数，初始为 1
    private val toast_dial_no_app: String = "未找到拨号应用"
    private lateinit var startForResult: ActivityResultLauncher<Intent>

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
//            if (isGranted) {
//                binding.btnLocaltion.visibility = View.GONE
//                binding.btnLocaltion.setOnClickListener {
//                    requestLocationPermissions()
//                }
//                initLocation()
//
//            } else {
//                Toast.makeText(context, "$permissionName 权限被拒绝", Toast.LENGTH_SHORT).show()
//            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MapsInitializer.updatePrivacyShow(requireContext(), true, true)
        MapsInitializer.updatePrivacyAgree(requireContext(), true)

        // 默认为景点类型
        type = "landscape"
        CATEGORY = "风景名胜"
        keyword = "美景"

        // 从参数中获取类型（如果有）
        arguments?.let {
            val typeParam = it.getString(SHOW_TYPE)
            if (!typeParam.isNullOrEmpty()) {
                type = typeParam

                when (type) {
                    "jyz" -> {
                        CATEGORY = "加油站"
                        keyword = "加油站"
                    }

                    "cdz" -> {
                        CATEGORY = ""
                        keyword = "充电桩"
                    }

                    "stop" -> {
                        CATEGORY = "停车场"
                        keyword = "停车场"
                    }

                    "xc" -> {
                        CATEGORY = "洗车"
                        keyword = "洗车"
                    }

                    "xcc" -> {
                        CATEGORY = "汽车维修"
                        keyword = "修车"
                    }

                    "food" -> {
                        CATEGORY = "餐饮服务"
                        keyword = "美食"
                    }

                    "hotel" -> {
                        CATEGORY = "宾馆酒店"
                        keyword = "宾馆酒店"
                    }

                    "dyy" -> {
                        CATEGORY = "电影院"
                        keyword = "电影院"
                    }

                    "market" -> {
                        CATEGORY = "超级市场"
                        keyword = "超市"
                    }

                    "hospital" -> {
                        CATEGORY = "医疗保健服务"
                        keyword = "医院"
                    }

                    "bank" -> {
                        CATEGORY = "银行"
                        keyword = "银行"
                    }

                    "landscape" -> {
                        CATEGORY = "风景名胜"
                        keyword = "美景"
                    }
                }
            }

            // 从参数中获取位置（如果有）
            val latlon = it.getString(LATLON)
            if (!latlon.isNullOrEmpty()) {
                try {
                    val latLngTmp = GsonUtils.fromJson(latlon, LatLng::class.java)
                    currLocation = LatLng(latLngTmp.latitude, latLngTmp.longitude)
                    currLocationPoint = LatLonPoint(latLngTmp.latitude, latLngTmp.longitude)
                    Log.d(TAG, "currLocation from params:" + currLocation.toString())
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse latlon: ${e.message}")
                }
            }
        }

        startForResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
//            showAd("detailBackInsert")
        }
    }

//    private fun showAd(adType: String) {
//        ShowAdCommon.showInteractionAd(activity as AppCompatActivity, adType)
//    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentNearlyListBinding.inflate(layoutInflater)

        if (checkPermissions()) {
//            initList()

            // 初始化定位客户端
            initLocation()
        }

        if (checkPermissions()) {
//            binding.btnLocaltion.visibility = View.GONE
//            initList()
            initLocation()
        } else {
            Toast.makeText(requireContext(), "需要位置权限才能获取附近景点", Toast.LENGTH_SHORT).show()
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
            locationOption.locationMode =
                AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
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

//    fun initList() {
//
//        val layoutManager = LinearLayoutManager(context)
//        nearlyListAdapter = SceneryAdapter(requireContext(), poiItems, currLocation, object : SceneryAdapter.OnItemClickListener {
//            override fun onItemClick(position: Int, poi: PoiItemV2) {
//                // 处理点击事件
//            }
//        })
//
//        binding.rvList.setLayoutManager(GridLayoutManager(context, 1))
//        binding.rvList.adapter = nearlyListAdapter
//
//        binding.rvList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
//            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
//                super.onScrolled(recyclerView, dx, dy)
//                if (dy > 0) {
//                    val visibleItemCount = layoutManager.childCount
//                    val totalItemCount = layoutManager.itemCount
//                    val pastVisibleItems = layoutManager.findFirstVisibleItemPosition()
//
//                    if (!isLoading && (visibleItemCount + pastVisibleItems) >= totalItemCount - 2) {
//                        // 接近列表底部，加载下一页
//                        loadNextPage()
//                    }
//                }
//            }
//        })
//
//    }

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
//        if (isLoading) return // 防止重复请求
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

                    if (item.photos.isNotEmpty()) {
                        poiList.add(item)
                    }
                }

                poiItems.addAll(poiList)
                nearlyListAdapter.notifyDataSetChanged()
                if (poiItems.isEmpty()) {
                    Toast.makeText(context, "No restaurants found", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Search failed: $rCode", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPoiItemSearched(p0: PoiItemV2?, p1: Int) {

    }

    companion object {
        /**
         * Use this factory method to create a new instance of
         * this fragment using the provided parameters.
         *
         * @param param1 Parameter 1.
         * @param param2 Parameter 2.
         * @return A new instance of fragment NearlyListFragment.
         */
        // TODO: Rename and change types and number of parameters
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            NearlyListFragment().apply {
                arguments = Bundle().apply {
                    putString(SHOW_TYPE, param1)
                    putString(LATLON, param2)
                }
            }
    }

    override fun onLocationChanged(aMapLocation: AMapLocation?) {

        if (aMapLocation != null && aMapLocation.errorCode == 0) {

            currLocation = LatLng(aMapLocation.latitude, aMapLocation.longitude)
            currLocationPoint = LatLonPoint(aMapLocation.latitude, aMapLocation.longitude)

            val latLng = LatLng(currLocation.latitude, currLocation.longitude)
            MmkvUtils.putObject("locationLatLng", latLng)

            Log.d(TAG, "Location obtained: $currLocation")
            // 获取到位置后搜索附近的景点
            searchNearby(keyword, 1)

        } else {

            val errorMessage = aMapLocation?.errorInfo ?: "Unknown error"
            Log.e(TAG, "定位失败: $errorMessage")
            // 定位失败时使用默认位置进行搜索
            searchNearby(keyword, 1)
        }
        locationClient.stopLocation()
    }




    /**
     * 检查指定包名的App是否已安装
     * @param context 上下文
     * @param packageName 目标App包名（高德地图为"com.autonavi.minimap"）
     */
    private fun isAppInstalled(context: Context, packageName: String): Boolean {
        return try {
            // 若能获取应用信息，说明已安装
            context.packageManager.getApplicationInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            // 包名不存在，未安装
            false
        }
    }

//    override fun onClick(phone: String) {
//        val intent = Intent(Intent.ACTION_DIAL)
//        intent.setData(Uri.parse("tel:" + phone))
//        startActivityForResult(intent, 1)
//    }
}