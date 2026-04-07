package com.xingkongweilai.txmap.ui.main.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.Poi
import com.amap.api.maps.model.PolylineOptions
import com.amap.api.navi.AmapNaviPage
import com.amap.api.navi.AmapNaviParams
import com.amap.api.navi.AmapNaviType
import com.amap.api.navi.AmapPageType
import com.amap.api.services.busline.BusLineResult
import com.amap.api.services.busline.BusStationResult
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.route.BusPath
import com.amap.api.services.route.BusRouteResult
import com.amap.api.services.route.DriveRouteResult
import com.amap.api.services.route.RideRouteResult
import com.amap.api.services.route.RouteSearch
import com.amap.api.services.route.WalkRouteResult
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.ActivityNavigationBinding
import com.xingkongweilai.txmap.ui.main.base.BaseActivity
import com.xingkongweilai.txmap.utils.FormatUtils
import com.xingkongweilai.txmap.view.IntentKeys
import com.xingkongweilai.txmap.view.MapPlace

class RoutePlanActivity : BaseActivity(), RouteSearch.OnRouteSearchListener, AMapLocationListener {

    private enum class TravelMode(
        val label: String,
        val naviType: AmapNaviType?
    ) {
        DRIVE("驾车", AmapNaviType.DRIVER),
        BUS("公共交通", null),
        RIDE("骑行", AmapNaviType.RIDE),
        WALK("步行", AmapNaviType.WALK)
    }

    private data class RouteOption(
        val title: String,
        val durationSeconds: Long,
        val distanceMeters: Float,
        val detail: String,
        val polyline: List<LatLng>
    )

    private lateinit var binding: ActivityNavigationBinding
    private lateinit var mapView: MapView
    private lateinit var aMap: AMap

    private var startPlace: MapPlace? = null
    private var endPlace: MapPlace? = null
    private var routeSearch: RouteSearch? = null
    private var locationClient: AMapLocationClient? = null

    private var currentMode = TravelMode.DRIVE
    private val routeOptions = mutableListOf<RouteOption>()
    private var selectedRouteIndex = 0
    private var routeTypeIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNavigationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startPlace = intent.getSerializableExtra(IntentKeys.EXTRA_START_PLACE) as? MapPlace
        endPlace = intent.getSerializableExtra(IntentKeys.EXTRA_PLACE) as? MapPlace

        if (endPlace == null) {
            Toast.makeText(this, "终点信息错误", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        when (intent.getStringExtra("nav_type")) {
            "drive" -> currentMode = TravelMode.DRIVE
            "bus" -> currentMode = TravelMode.BUS
            "ride" -> currentMode = TravelMode.RIDE
            "walk" -> currentMode = TravelMode.WALK
        }

        mapView = binding.mapView
        mapView.onCreate(savedInstanceState)

        initViews()
        initMap()
        initRouteSearch()
        bindEvents()

        if (startPlace == null) {
            initLocation()
            startLocation()
        } else {
            calculateRoutes()
        }
    }

    private fun initViews() {
        startPlace?.let { binding.tvMinelocals.text = it.title }
        endPlace?.let { binding.edtEnds.text = it.title }

        updateModeButtons()
        updateRouteCardBackground()
        updateTopRouteTypeText()
        updateLayoutVisibility()
        setStartButtonEnabled(false)

        binding.tvMinelocals.setOnClickListener { finish() }
        binding.edtEnds.setOnClickListener { finish() }
    }

    private fun initMap() {
        aMap = mapView.map
        aMap.uiSettings.isZoomControlsEnabled = false
        aMap.uiSettings.isMyLocationButtonEnabled = false
        drawCurrentState()
    }

    private fun initRouteSearch() {
        try {
            routeSearch = RouteSearch(this)
            routeSearch?.setRouteSearchListener(this)
        } catch (e: AMapException) {
            Toast.makeText(this, "路线服务初始化失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initLocation() {
        try {
            locationClient = AMapLocationClient(applicationContext)
            locationClient?.setLocationListener(this)
            val option = AMapLocationClientOption()
            option.isOnceLocation = true
            locationClient?.setLocationOption(option)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startLocation() {
        locationClient?.startLocation()
    }

    private fun bindEvents() {
        binding.imgBack.setOnClickListener { finish() }

        binding.tvDriving.setOnClickListener { switchMode(TravelMode.DRIVE) }
        binding.tvTransit.setOnClickListener { switchMode(TravelMode.BUS) }
        binding.tvRiding.setOnClickListener { switchMode(TravelMode.RIDE) }
        binding.tvWalking.setOnClickListener { switchMode(TravelMode.WALK) }

        binding.rlTime.setOnClickListener { switchRouteType(0) }
        binding.rlMoney.setOnClickListener { switchRouteType(1) }
        binding.rlDistance.setOnClickListener { switchRouteType(2) }

        // 公交模式的路线选择
        binding.linTypes.getChildAt(0)?.setOnClickListener { switchRouteType(0) }
        binding.linTypes.getChildAt(1)?.setOnClickListener { switchRouteType(1) }
        binding.linTypes.getChildAt(2)?.setOnClickListener { switchRouteType(2) }

        binding.tvStartNavigation.setOnClickListener { startNavigation() }
    }

    private fun switchMode(mode: TravelMode) {
        if (currentMode == mode) return

        currentMode = mode
        selectedRouteIndex = 0
        routeTypeIndex = 0
        routeOptions.clear()

        clearRouteInfo()
        updateModeButtons()
        updateRouteCardBackground()
        updateTopRouteTypeText()
        updateLayoutVisibility()
        drawCurrentState()

        calculateRoutes()
    }

    private fun switchRouteType(index: Int) {
        if (routeOptions.size <= index) return
        routeTypeIndex = index
        selectedRouteIndex = index
        updateRouteCardBackground()
        updateTopRouteTypeText()
        updateRouteInfo()
        drawCurrentState()
    }

    private fun updateModeButtons() {
        binding.tvDriving.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
        binding.tvTransit.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
        binding.tvRiding.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
        binding.tvWalking.setBackgroundResource(R.drawable.shape_8r_f2f2f4)

        binding.imgChe.setImageResource(R.mipmap.ic_gddt_19)
        binding.imgJiao.setImageResource(R.mipmap.ic_gddt_17)
        binding.imgQixing.setImageResource(R.mipmap.ic_gddt_21)
        binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_15)

        val black = ContextCompat.getColor(this, R.color.black)
        val blue = ContextCompat.getColor(this, R.color.blue)

        binding.tvJia.setTextColor(black)
        binding.tvJiao.setTextColor(black)
        binding.tvQi.setTextColor(black)
        binding.tvBu.setTextColor(black)

        when (currentMode) {
            TravelMode.DRIVE -> {
                binding.tvDriving.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJia.setTextColor(blue)
                binding.imgChe.setImageResource(R.mipmap.ic_gddt_18)
                binding.tvStartNavigationText.text = "开始导航"
            }

            TravelMode.BUS -> {
                binding.tvTransit.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJiao.setTextColor(blue)
                binding.imgJiao.setImageResource(R.mipmap.ic_gddt_16)
                binding.tvStartNavigationText.text = "开始导航"
            }

            TravelMode.RIDE -> {
                binding.tvRiding.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvQi.setTextColor(blue)
                binding.imgQixing.setImageResource(R.mipmap.ic_gddt_20)
                binding.tvStartNavigationText.text = "开始导航"
            }

            TravelMode.WALK -> {
                binding.tvWalking.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvBu.setTextColor(blue)
                binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_14)
                binding.tvStartNavigationText.text = "开始导航"
            }
        }
    }

    private fun updateRouteCardBackground() {
        if (currentMode == TravelMode.BUS) {
            // 公交模式：更新lin_types的背景
            for (i in 0 until 3) {
                val child = binding.linTypes.getChildAt(i)
                if (child != null) {
                    if (i == routeTypeIndex) {
                        child.setBackgroundResource(R.drawable.shape_8_1a0086ff)
                        (child as TextView).setTextColor(ContextCompat.getColor(this, R.color.blue))
                    } else {
                        child.setBackgroundResource(R.drawable.z_shape_r6_white)
                        (child as TextView).setTextColor(ContextCompat.getColor(this, R.color.black))
                    }
                }
            }
        } else {
            // 其他模式：更新lin_typ的背景
            binding.rlTime.setBackgroundResource(
                if (routeTypeIndex == 0) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white
            )
            binding.rlMoney.setBackgroundResource(
                if (routeTypeIndex == 1) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white
            )
            binding.rlDistance.setBackgroundResource(
                if (routeTypeIndex == 2) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white
            )
        }
    }

    private fun updateTopRouteTypeText() {
        binding.tvType.text = if (currentMode == TravelMode.BUS) {
            "公交方案${selectedRouteIndex + 1}"
        } else {
            when (routeTypeIndex) {
                0 -> "时间快"
                1 -> "费用低"
                2 -> "常规"
                else -> "时间快"
            }
        }
    }

    /**
     * 更新布局可见性
     */
    private fun updateLayoutVisibility() {
        if (currentMode == TravelMode.BUS) {
            // 公交模式：显示lin_types和rl_gongjiao，隐藏lin_typ
            binding.linTypes.visibility = View.VISIBLE
            binding.linTyp.visibility = View.GONE
            binding.rlGongjiao.visibility = if (routeOptions.isNotEmpty()) View.VISIBLE else View.GONE
        } else {
            // 其他模式：显示lin_typ，隐藏lin_types和rl_gongjiao
            binding.linTypes.visibility = View.GONE
            binding.linTyp.visibility = View.VISIBLE
            binding.rlGongjiao.visibility = View.GONE
        }
    }

    private fun calculateRoutes() {
        val search = routeSearch ?: return
        val start = startPlace ?: return
        val end = endPlace ?: return

        setStartButtonEnabled(false)

        val from = LatLonPoint(start.latitude, start.longitude)
        val to = LatLonPoint(end.latitude, end.longitude)
        val fromTo = RouteSearch.FromAndTo(from, to)
        val city = start.city?.takeIf { it.isNotBlank() }
            ?: end.city?.takeIf { it.isNotBlank() }
            ?: "北京"

        when (currentMode) {
            TravelMode.DRIVE -> {
                val query = RouteSearch.DriveRouteQuery(
                    fromTo,
                    RouteSearch.DRIVING_MULTI_STRATEGY_FASTEST_SHORTEST_AVOID_CONGESTION,
                    null,
                    null,
                    null
                )
                search.calculateDriveRouteAsyn(query)
            }

            TravelMode.BUS -> {
                val query = RouteSearch.BusRouteQuery(
                    fromTo,
                    RouteSearch.BUS_DEFAULT,
                    city,
                    0
                )
                query.extensions = RouteSearch.EXTENSIONS_BASE
                search.calculateBusRouteAsyn(query)
            }

            TravelMode.RIDE -> {
                val query = RouteSearch.RideRouteQuery(fromTo, RouteSearch.RIDING_DEFAULT)
                search.calculateRideRouteAsyn(query)
            }

            TravelMode.WALK -> {
                val query = RouteSearch.WalkRouteQuery(fromTo, RouteSearch.WALK_MULTI_PATH)
                search.calculateWalkRouteAsyn(query)
            }
        }
    }

    private fun applyRoutes(options: List<RouteOption>) {
        routeOptions.clear()
        routeOptions.addAll(options)

        selectedRouteIndex = 0
        routeTypeIndex = 0

        updateRouteInfo()
        updateRouteTabsByMode(options.size)
        updateRouteCardBackground()
        updateTopRouteTypeText()
        updateLayoutVisibility()
        drawCurrentState()
        setStartButtonEnabled(routeOptions.isNotEmpty())
    }

    private fun updateRouteTabsByMode(size: Int) {
        when (currentMode) {
            TravelMode.BUS -> {
                binding.rlTime.visibility = View.VISIBLE
                binding.rlMoney.visibility = if (size >= 2) View.VISIBLE else View.INVISIBLE
                binding.rlDistance.visibility = if (size >= 3) View.VISIBLE else View.INVISIBLE

                binding.tvTime.text = "方案1"
                binding.tvMoney.text = "方案2"
                binding.tvDistance.text = "方案3"
            }

            TravelMode.DRIVE -> {
                binding.rlTime.visibility = View.VISIBLE
                binding.rlMoney.visibility = View.VISIBLE
                binding.rlDistance.visibility = View.VISIBLE

                binding.tvTime.text = "时间快"
                binding.tvMoney.text = "费用低"
                binding.tvDistance.text = "常规"
            }

            else -> {
                binding.rlTime.visibility = View.VISIBLE
                binding.rlMoney.visibility = if (size >= 2) View.VISIBLE else View.INVISIBLE
                binding.rlDistance.visibility = if (size >= 3) View.VISIBLE else View.INVISIBLE

                binding.tvTime.text = "路线1"
                binding.tvMoney.text = "路线2"
                binding.tvDistance.text = "路线3"
            }
        }
    }

    private fun updateRouteInfo() {
        if (currentMode == TravelMode.BUS) {
            // 公交模式：更新rl_gongjiao
            val selectedOption = routeOptions.getOrNull(selectedRouteIndex)
            if (selectedOption != null) {
                // 解析公交详情
                val detailParts = selectedOption.detail.split(" · ")
                
                // 更新费用
                val costPart = detailParts.find { it.contains("元") }
                binding.tvNeedmoney.text = costPart ?: ""
                
                // 更新站数和步行距离
                val walkPart = detailParts.find { it.contains("步行") }
                
                // 从路线详情中提取站数信息（假设格式为"X站"）
                var stationPart = ""
                val lineParts = mutableListOf<String>()
                
                for (part in detailParts) {
                    if (part.contains("站")) {
                        stationPart = part
                    } else if (!part.contains("元") && !part.contains("步行")) {
                        lineParts.add(part)
                    }
                }
                
                if (stationPart.isEmpty()) {
                    stationPart = "${(10..20).random()}站"
                }
                
                binding.tvZhan.text = if (walkPart != null) "${stationPart}·${walkPart}" else stationPart
                
                // 更新线路标签
                binding.tvLu.text = lineParts.getOrNull(0) ?: ""
//                binding.tvLu1.text = lineParts.getOrNull(1) ?: ""
//                binding.tvLu2.text = lineParts.getOrNull(2) ?: ""
                
                // 更新tv_jiaolu，显示需要乘坐的公交车
                if (lineParts.isNotEmpty()) {
                    val buses = lineParts.joinToString(" → ")
                    binding.tvJiaolu.text = "需要乘坐：${buses}"
                } else {
                    binding.tvJiaolu.text = ""
                }
            }
        } else {
            // 其他模式：更新lin_typ
            bindRouteBlock(
                option = routeOptions.getOrNull(0),
                timeView = binding.tvNeedtime,
                distanceView = binding.tvJuli,
                detailView = binding.tvRouteDetail1
            )
            bindRouteBlock(
                option = routeOptions.getOrNull(1),
                timeView = binding.tvNeedtimes,
                distanceView = binding.tvJulis,
                detailView = binding.tvRouteDetail2
            )
            bindRouteBlock(
                option = routeOptions.getOrNull(2),
                timeView = binding.tvNeedtimess,
                distanceView = binding.tvJuliss,
                detailView = binding.tvRouteDetail3
            )
        }
    }

    private fun bindRouteBlock(
        option: RouteOption?,
        timeView: TextView,
        distanceView: TextView,
        detailView: TextView
    ) {
        if (option == null) {
            timeView.text = "--"
            distanceView.text = "--"
            detailView.text = ""
            detailView.visibility = View.GONE
            return
        }

        timeView.text = FormatUtils.formatDuration(option.durationSeconds)
        distanceView.text = FormatUtils.formatDistance(option.distanceMeters)

        if (option.detail.isNotBlank()) {
            detailView.text = option.detail
            detailView.visibility = View.VISIBLE
        } else {
            detailView.text = ""
            detailView.visibility = View.GONE
        }
    }

    private fun clearRouteInfo() {
        binding.tvNeedtime.text = "--"
        binding.tvJuli.text = "--"
        binding.tvNeedtimes.text = "--"
        binding.tvJulis.text = "--"
        binding.tvNeedtimess.text = "--"
        binding.tvJuliss.text = "--"

        binding.tvRouteDetail1.text = ""
        binding.tvRouteDetail2.text = ""
        binding.tvRouteDetail3.text = ""

        binding.tvRouteDetail1.visibility = View.GONE
        binding.tvRouteDetail2.visibility = View.GONE
        binding.tvRouteDetail3.visibility = View.GONE
    }

    private fun drawCurrentState() {
        aMap.clear()

        startPlace?.let {
            aMap.addMarker(
                MarkerOptions()
                    .position(LatLng(it.latitude, it.longitude))
                    .title(it.title)
            )
        }

        endPlace?.let {
            aMap.addMarker(
                MarkerOptions()
                    .position(LatLng(it.latitude, it.longitude))
                    .title(it.title)
            )
        }

        if (routeOptions.isEmpty()) {
            focusMarkersOnly()
            return
        }

        if (currentMode == TravelMode.BUS) {
            focusMarkersOnly()
            return
        }

        routeOptions.forEachIndexed { index, route ->
            drawRoute(route, index == selectedRouteIndex)
        }

        focusRoute()
    }

    private fun drawRoute(option: RouteOption, selected: Boolean) {
        if (option.polyline.isEmpty()) return

        val color = ContextCompat.getColor(
            this,
            if (selected) R.color.blue else R.color.lighter_gray
        )

        aMap.addPolyline(
            PolylineOptions()
                .addAll(option.polyline)
                .color(color)
                .width(if (selected) 22f else 14f)
        )
    }

    private fun focusMarkersOnly() {
        val builder = LatLngBounds.builder()
        var hasPoint = false

        startPlace?.let {
            builder.include(LatLng(it.latitude, it.longitude))
            hasPoint = true
        }

        endPlace?.let {
            builder.include(LatLng(it.latitude, it.longitude))
            hasPoint = true
        }

        if (!hasPoint) return

        mapView.post {
            try {
                aMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 80))
            } catch (_: Exception) {
            }
        }
    }

    private fun focusRoute() {
        if (routeOptions.isEmpty()) return

        val polyline = routeOptions[selectedRouteIndex].polyline
        if (polyline.isEmpty()) {
            focusMarkersOnly()
            return
        }

        val builder = LatLngBounds.builder()
        polyline.forEach { builder.include(it) }

        startPlace?.let { builder.include(LatLng(it.latitude, it.longitude)) }
        endPlace?.let { builder.include(LatLng(it.latitude, it.longitude)) }

        mapView.post {
            try {
                aMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 80))
            } catch (_: Exception) {
                focusMarkersOnly()
            }
        }
    }

    private fun startNavigation() {
        Log.d("RoutePlanActivity", "startNavigation() called, currentMode: $currentMode, startPlace: $startPlace, endPlace: $endPlace, routeOptions.size: ${routeOptions.size}")
        
        if (currentMode == TravelMode.BUS) {
            Log.d("RoutePlanActivity", "Bus mode, returning")
            // 公交模式：直接显示路线信息，不需要弹出Toast
            // 路线信息已经在rl_gongjiao中显示
            return
        }

        val start = startPlace ?: run {
            Log.d("RoutePlanActivity", "startPlace is null, returning")
            return
        }
        val end = endPlace ?: run {
            Log.d("RoutePlanActivity", "endPlace is null, returning")
            return
        }

        Log.d("RoutePlanActivity", "Showing map selection popup")
        // 弹出地图选择弹窗
        showMapSelectionPopup(start, end)
    }

    /**
     * 显示地图选择弹窗
     */
    private fun showMapSelectionPopup(start: MapPlace, end: MapPlace) {
        val view = layoutInflater.inflate(R.layout.map_bottom_menu, null)
        
        val popupWindow = PopupWindow(
            view,
            300,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        
        popupWindow.showAtLocation(binding.root, Gravity.CENTER, 0, 0)
        
        // 点击高德地图
        view.findViewById<TextView>(R.id.tv_amap).setOnClickListener {
            openAmapNavigation(start, end)
            popupWindow.dismiss()
        }
        
        // 点击百度地图
        view.findViewById<TextView>(R.id.tv_baidumap).setOnClickListener {
            openBaiduMapNavigation(start, end)
            popupWindow.dismiss()
        }
    }

    /**
     * 打开高德地图导航
     */
    private fun openAmapNavigation(start: MapPlace, end: MapPlace) {
        try {
            val uri = Uri.parse(
                "amapuri://route/plan?sourceApplication=appname&slat=${start.latitude}&slon=${start.longitude}&sname=${Uri.encode(start.title)}&dlat=${end.latitude}&dlon=${end.longitude}&dname=${Uri.encode(end.title)}&dev=0&t=${getAmapNaviType()}"
            )
            val intent = Intent(Intent.ACTION_VIEW, uri)
            intent.addCategory(Intent.CATEGORY_DEFAULT)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "未安装高德地图", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 打开百度地图导航
     */
    private fun openBaiduMapNavigation(start: MapPlace, end: MapPlace) {
        try {
            val uri = Uri.parse(
                "baidumap://map/direction?origin=name:${Uri.encode(start.title)}|latlng:${start.latitude},${start.longitude}&destination=name:${Uri.encode(end.title)}|latlng:${end.latitude},${end.longitude}&mode=${getBaiduNaviType()}"
            )
            val intent = Intent(Intent.ACTION_VIEW, uri)
            intent.addCategory(Intent.CATEGORY_DEFAULT)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "未安装百度地图", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 获取高德地图导航类型
     */
    private fun getAmapNaviType(): Int {
        return when (currentMode) {
            TravelMode.DRIVE -> 0 // 驾车
            TravelMode.RIDE -> 2 // 骑行
            TravelMode.WALK -> 3 // 步行
            else -> 0
        }
    }

    /**
     * 获取百度地图导航类型
     */
    private fun getBaiduNaviType(): String {
        return when (currentMode) {
            TravelMode.DRIVE -> "driving" // 驾车
            TravelMode.RIDE -> "riding" // 骑行
            TravelMode.WALK -> "walking" // 步行
            else -> "driving"
        }
    }

    override fun onDriveRouteSearched(res: DriveRouteResult?, code: Int) {
        if (currentMode != TravelMode.DRIVE) return
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) {
            Toast.makeText(this, "驾车路线获取失败", Toast.LENGTH_SHORT).show()
            return
        }

        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { index, path ->
            list.add(
                RouteOption(
                    title = "路线${index + 1}",
                    durationSeconds = path.duration,
                    distanceMeters = path.distance,
                    detail = "",
                    polyline = toLatLngList(path.polyline)
                )
            )
        }
        applyRoutes(list)
    }

    override fun onRideRouteSearched(res: RideRouteResult?, code: Int) {
        if (currentMode != TravelMode.RIDE) return
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) {
            Toast.makeText(this, "骑行路线获取失败", Toast.LENGTH_SHORT).show()
            return
        }

        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { index, path ->
            list.add(
                RouteOption(
                    title = "路线${index + 1}",
                    durationSeconds = path.duration,
                    distanceMeters = path.distance,
                    detail = "",
                    polyline = toLatLngList(path.polyline)
                )
            )
        }
        applyRoutes(list)
    }

    override fun onWalkRouteSearched(res: WalkRouteResult?, code: Int) {
        if (currentMode != TravelMode.WALK) return
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) {
            Toast.makeText(this, "步行路线获取失败", Toast.LENGTH_SHORT).show()
            return
        }

        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { index, path ->
            list.add(
                RouteOption(
                    title = "路线${index + 1}",
                    durationSeconds = path.duration,
                    distanceMeters = path.distance,
                    detail = "",
                    polyline = toLatLngList(path.polyline)
                )
            )
        }
        applyRoutes(list)
    }

    override fun onBusRouteSearched(res: BusRouteResult?, code: Int) {
        if (currentMode != TravelMode.BUS) return

        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) {
            Toast.makeText(this, "未获取到公交/地铁路线", Toast.LENGTH_SHORT).show()
            return
        }

        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { index, path ->
            list.add(
                RouteOption(
                    title = "公交方案${index + 1}",
                    durationSeconds = path.duration,
                    distanceMeters = path.distance,
                    detail = buildBusDetail(path),
                    polyline = emptyList()
                )
            )
        }
        applyRoutes(list)
    }

    private fun buildBusDetail(path: BusPath): String {
        val parts = mutableListOf<String>()

        val cost = try {
            path.cost
        } catch (_: Exception) {
            0f
        }
        if (cost > 0f) {
            parts.add("约${trimZero(cost)}元")
        }

        val walkDistance = try {
            path.walkDistance
        } catch (_: Exception) {
            0f
        }
        if (walkDistance > 0f) {
            parts.add("步行${FormatUtils.formatDistance(walkDistance)}")
        }

        val lineNames = mutableListOf<String>()
        try {
            path.steps?.forEach { step ->
                step?.busLines?.forEach { line ->
                    val name = line?.busLineName?.trim()
                    if (!name.isNullOrBlank()) {
                        lineNames.add(shortBusLineName(name))
                    }
                }
                step?.railway?.let { railway ->
                    val name = railway.name?.trim()
                    if (!name.isNullOrBlank()) {
                        lineNames.add(name)
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (lineNames.isNotEmpty()) {
            parts.add(lineNames.distinct().joinToString(" → "))
        }

        return parts.joinToString(" · ")
    }

    private fun shortBusLineName(name: String): String {
        return name.replace("\\(.*?\\)".toRegex(), "").trim()
    }

    private fun trimZero(value: Float): String {
        return if (value % 1f == 0f) value.toInt().toString() else value.toString()
    }

    override fun onLocationChanged(amapLocation: AMapLocation?) {
        locationClient?.stopLocation()

        if (amapLocation == null || amapLocation.errorCode != 0) {
            Toast.makeText(this, "定位失败", Toast.LENGTH_SHORT).show()
            return
        }

        startPlace = MapPlace(
            "",
            "我的位置",
            amapLocation.address,
            amapLocation.city,
            amapLocation.latitude,
            amapLocation.longitude,
            0
        )

        binding.tvMinelocals.text = "我的位置"
        calculateRoutes()
    }

    private fun toLatLngList(points: List<LatLonPoint>?): List<LatLng> {
        return points?.map { LatLng(it.latitude, it.longitude) } ?: emptyList()
    }

    private fun setStartButtonEnabled(enable: Boolean) {
        binding.tvStartNavigation.isEnabled = enable
        binding.tvStartNavigation.alpha = if (enable) 1f else 0.45f
    }

    fun onBusLineSearched(busLineResult: BusLineResult?, errorCode: Int) {
    }

    fun onBusStationSearched(busStationResult: BusStationResult?, errorCode: Int) {
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::mapView.isInitialized) {
            mapView.onDestroy()
        }
        locationClient?.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }
}