package com.xingkongweilai.txmap.ui.main.activity

import android.os.Bundle
import android.view.View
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
import com.amap.api.maps.model.PolylineOptions
import com.amap.api.navi.AmapNaviPage
import com.amap.api.navi.AmapNaviParams
import com.amap.api.navi.AmapNaviType
import com.amap.api.navi.AmapPageType
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.route.*
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.ActivityNavigationBinding
import com.amap.api.maps.model.Poi
import com.xingkongweilai.txmap.ui.main.base.BaseActivity
import com.xingkongweilai.txmap.utils.FormatUtils
import com.xingkongweilai.txmap.view.IntentKeys
import com.xingkongweilai.txmap.view.MapPlace

class RoutePlanActivity : BaseActivity(), RouteSearch.OnRouteSearchListener, AMapLocationListener {

    // ====================== 修复完成 ======================
    private enum class TravelMode(
        val label: String,
        val naviType: AmapNaviType
    ) {
        DRIVE("驾车", AmapNaviType.DRIVER),
        RIDE("骑行", AmapNaviType.RIDE),
        WALK("步行", AmapNaviType.WALK)
    }

    private class RouteOption(
        val title: String,
        val durationSeconds: Long,
        val distanceMeters: Float,
        val detail: String,
        val polyline: List<LatLng>
    )

    private lateinit var mapView: MapView
    private lateinit var aMap: AMap
    private var startPlace: MapPlace? = null
    private var endPlace: MapPlace? = null
    private var routeSearch: RouteSearch? = null
    private var currentMode = TravelMode.DRIVE
    private val routeOptions = mutableListOf<RouteOption>()
    private var selectedRouteIndex = 0
    private var routeTypeIndex = 0
    private var locationClient: AMapLocationClient? = null
    private lateinit var binding: ActivityNavigationBinding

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

        // 接收并处理导航类型参数
        val navType = intent.getStringExtra("nav_type")
        if (!navType.isNullOrEmpty()) {
            when (navType) {
                "drive" -> currentMode = TravelMode.DRIVE
                "ride" -> currentMode = TravelMode.RIDE
                "walk" -> currentMode = TravelMode.WALK
            }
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
        startPlace?.let {
            binding.tvMinelocals.setText(it.title)
        }
        endPlace?.let {
            binding.edtEnds.setText(it.title)
        }
        updateModeButtons()
        setStartButtonEnabled(false)
        binding.tvMinelocals.setOnClickListener {
            finish()
        }
        binding.edtEnds.setOnClickListener {
            finish()
        }
    }

    private fun initMap() {
        aMap = mapView.map
        aMap.uiSettings.isZoomControlsEnabled = false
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
        binding.tvRiding.setOnClickListener { switchMode(TravelMode.RIDE) }
        binding.tvWalking.setOnClickListener { switchMode(TravelMode.WALK) }
        binding.tvStartNavigation.setOnClickListener { startNavigation() }

        binding.rlTime.setOnClickListener { switchRouteType(0) }
        binding.rlMoney.setOnClickListener { switchRouteType(1) }
        binding.rlDistance.setOnClickListener { switchRouteType(2) }
    }

    private fun switchMode(mode: TravelMode) {
        if (currentMode == mode) return
        currentMode = mode
        updateModeButtons()
        calculateRoutes()
    }

    private fun switchRouteType(index: Int) {
        if (routeOptions.size <= index) return
        routeTypeIndex = index
        selectedRouteIndex = index
        updateRouteCardBackground()
        updateTopRouteTypeText()
        drawCurrentState()
    }

    private fun updateRouteCardBackground() {
        binding.rlTime.setBackgroundResource(if (routeTypeIndex == 0) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white)
        binding.rlMoney.setBackgroundResource(if (routeTypeIndex == 1) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white)
        binding.rlDistance.setBackgroundResource(if (routeTypeIndex == 2) R.mipmap.ic_gddt_42 else R.drawable.bg_shape_r10_white)
    }

    private fun updateTopRouteTypeText() {
        binding.tvType.text = when (routeTypeIndex) {
            0 -> "时间快"
            1 -> "费用低"
            2 -> "常规"
            else -> "时间快"
        }
    }

    private fun updateModeButtons() {
        binding.tvDriving.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
        binding.tvRiding.setBackgroundResource(R.drawable.shape_8r_f2f2f4)
        binding.tvWalking.setBackgroundResource(R.drawable.shape_8r_f2f2f4)

        binding.imgChe.setImageResource(R.mipmap.ic_gddt_19)
        binding.imgQixing.setImageResource(R.mipmap.ic_gddt_21)
        binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_15)

        val black = ContextCompat.getColor(this, R.color.black)
        val blue = ContextCompat.getColor(this, R.color.blue)

        binding.tvJia.setTextColor(black)
        binding.tvQi.setTextColor(black)
        binding.tvBu.setTextColor(black)

        when (currentMode) {
            TravelMode.DRIVE -> {
                binding.tvDriving.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJia.setTextColor(blue)
                binding.imgChe.setImageResource(R.mipmap.ic_gddt_18)
            }
            TravelMode.RIDE -> {
                binding.tvRiding.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvQi.setTextColor(blue)
                binding.imgQixing.setImageResource(R.mipmap.ic_gddt_20)
            }
            TravelMode.WALK -> {
                binding.tvWalking.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvBu.setTextColor(blue)
                binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_14)
            }
        }
    }

    private fun calculateRoutes() {
        val search = routeSearch ?: return
        val start = startPlace ?: return
        val end = endPlace ?: return

        val from = LatLonPoint(start.latitude, start.longitude)
        val to = LatLonPoint(end.latitude, end.longitude)
        val fromTo = RouteSearch.FromAndTo(from, to)

        when (currentMode) {
            TravelMode.DRIVE -> {
                val query = RouteSearch.DriveRouteQuery(fromTo, RouteSearch.DRIVING_MULTI_STRATEGY_FASTEST_SHORTEST_AVOID_CONGESTION, null, null, null)
                search.calculateDriveRouteAsyn(query)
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
        updateRouteCardBackground()
        updateTopRouteTypeText()
        drawCurrentState()
        setStartButtonEnabled(routeOptions.isNotEmpty())

        // ============== 你要的功能：骑行/步行 自动隐藏多余选项 ==============
        if (currentMode == TravelMode.DRIVE) {
            // 驾车：全部显示
            binding.rlTime.visibility = View.VISIBLE
            binding.rlMoney.visibility = View.VISIBLE
            binding.rlDistance.visibility = View.VISIBLE
        } else {
            // 骑行 / 步行：只有1条路线时，隐藏 money + distance
            binding.rlTime.visibility = View.VISIBLE
            if (options.size <= 1) {
                binding.rlMoney.visibility = View.INVISIBLE
                binding.rlDistance.visibility = View.INVISIBLE
            } else {
                binding.rlMoney.visibility = View.VISIBLE
                binding.rlDistance.visibility = View.VISIBLE
            }
        }
    }

    private fun updateRouteInfo() {
        val o1 = routeOptions.getOrNull(0)
        val o2 = routeOptions.getOrNull(1)
        val o3 = routeOptions.getOrNull(2)

        o1?.let {
            binding.tvNeedtime.text = FormatUtils.formatDuration(it.durationSeconds)
            binding.tvJuli.text = FormatUtils.formatDistance(it.distanceMeters)
        }
        o2?.let {
            binding.tvNeedtimes.text = FormatUtils.formatDuration(it.durationSeconds)
            binding.tvJulis.text = FormatUtils.formatDistance(it.distanceMeters)
        }
        o3?.let {
            binding.tvNeedtimess.text = FormatUtils.formatDuration(it.durationSeconds)
            binding.tvJuliss.text = FormatUtils.formatDistance(it.distanceMeters)
        }
    }

    private fun drawCurrentState() {
        aMap.clear()
        startPlace?.let {
            aMap.addMarker(MarkerOptions().position(LatLng(it.latitude, it.longitude)).title(it.title))
        }
        endPlace?.let {
            aMap.addMarker(MarkerOptions().position(LatLng(it.latitude, it.longitude)).title(it.title))
        }

        if (routeOptions.isEmpty()) return
        routeOptions.forEachIndexed { i, opt ->
            drawRoute(opt, i == selectedRouteIndex)
        }
        focusRoute()
    }

    private fun drawRoute(option: RouteOption, selected: Boolean) {
        val color = ContextCompat.getColor(this, if (selected) R.color.blue else R.color.lighter_gray)
        aMap.addPolyline(
            PolylineOptions().addAll(option.polyline).color(color).width(if (selected) 22f else 14f)
        )
    }

    private fun focusRoute() {
        val b = LatLngBounds.builder()
        routeOptions[selectedRouteIndex].polyline.forEach { b.include(it) }
        mapView.post {
            aMap.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), 50))
        }
    }

    private fun startNavigation() {
        val s = startPlace ?: return
        val e = endPlace ?: return
        val from = Poi(s.title, LatLng(s.latitude, s.longitude), "")
        val to = Poi(e.title, LatLng(e.latitude, e.longitude), "")
        val params = AmapNaviParams(from, null, to, currentMode.naviType, AmapPageType.NAVI)
        params.isTrafficEnabled = true

        // 只补全必填参数，不搞多余代码
        AmapNaviPage.getInstance().showRouteActivity(
            this,
            params,
            null
        )
    }

    override fun onDriveRouteSearched(res: DriveRouteResult?, code: Int) {
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) return
        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { i, p ->
            list.add(RouteOption("路线$i", p.duration, p.distance, "", toLatLngList(p.polyline)))
        }
        applyRoutes(list)
    }

    override fun onRideRouteSearched(res: RideRouteResult?, code: Int) {
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) return
        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { i, p ->
            list.add(RouteOption("路线$i", p.duration, p.distance, "", toLatLngList(p.polyline)))
        }
        applyRoutes(list)
    }

    override fun onWalkRouteSearched(res: WalkRouteResult?, code: Int) {
        if (code != AMapException.CODE_AMAP_SUCCESS || res?.paths.isNullOrEmpty()) return
        val list = mutableListOf<RouteOption>()
        res.paths.take(3).forEachIndexed { i, p ->
            list.add(RouteOption("路线$i", p.duration, p.distance, "", toLatLngList(p.polyline)))
        }
        applyRoutes(list)
    }

    override fun onLocationChanged(amapLocation: AMapLocation?) {
        locationClient?.stopLocation()
        if (amapLocation == null || amapLocation.errorCode != 0) return
        startPlace = MapPlace(
            "", "我的位置", amapLocation.address, amapLocation.city,
            amapLocation.latitude, amapLocation.longitude, 0
        )
        binding.tvMinelocals.setText("我的位置")
        calculateRoutes()
    }

    private fun toLatLngList(points: List<LatLonPoint>?): List<LatLng> {
        return points?.map { LatLng(it.latitude, it.longitude) } ?: emptyList()
    }

    private fun setStartButtonEnabled(enable: Boolean) {
        binding.tvStartNavigation.isEnabled = enable
        binding.tvStartNavigation.alpha = if (enable) 1f else 0.45f
    }

    override fun onBusRouteSearched(p0: BusRouteResult?, p1: Int) {}
    override fun onResume() { super.onResume(); mapView.onResume() }
    override fun onPause() { super.onPause(); mapView.onPause() }
    override fun onDestroy() {  super.onDestroy()
        if (::mapView.isInitialized) {
            mapView.onDestroy()
        } }
    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); mapView.onSaveInstanceState(outState) }
}