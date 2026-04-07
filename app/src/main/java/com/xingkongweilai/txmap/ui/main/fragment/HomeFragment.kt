import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.xingkongweilai.txmap.MainApplication
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.databinding.FragmentHomeBinding
import com.xingkongweilai.txmap.ui.main.activity.CommonPlacesActivity
import com.xingkongweilai.txmap.ui.main.activity.SearchActivity
import com.xingkongweilai.txmap.ui.main.activity.SearchTwoActivity
import com.xingkongweilai.txmap.ui.main.activity.WeatherActivity
import com.xingkongweilai.txmap.ui.main.adapter.CommonAdapter
import com.xingkongweilai.txmap.utils.CommonPlaceManager
import com.xingkongweilai.txmap.utils.MmkvUtils
import com.xingkongweilai.txmap.view.LocationSnapshot
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.CameraPosition
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.Marker
import com.amap.api.maps.model.MarkerOptions
import com.google.android.material.bottomsheet.BottomSheetBehavior

class HomeFragment : Fragment(), AMapLocationListener {

    private lateinit var binding: FragmentHomeBinding
    private var mapView: MapView? = null
    private var aMap: AMap? = null
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<*>

    private lateinit var snackbar: PermissionSnackbar
    private lateinit var locationClient: AMapLocationClient

    private var currentLocation: LocationSnapshot? = null
    private var currentMarker: Marker? = null
    private var firstLocate = true
    
    private lateinit var commonAdapter: CommonAdapter
    private val commonPlacesList = mutableListOf<String>()
    
    // 传感器相关
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null
    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            event?.let {
                when (it.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        accelerometerValues = it.values
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        magneticFieldValues = it.values
                    }
                }
                calculateOrientation()
            }
        }
        
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        }
    }
    private var accelerometerValues: FloatArray? = null
    private var magneticFieldValues: FloatArray? = null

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

        snackbar.dismiss()
        if (grantedAll) {
            initLocationClient()
            // 权限获取成功后跳转搜索页
            val intent = Intent(requireContext(), SearchActivity::class.java)
            startActivity(intent)
        } else {
            Toast.makeText(requireContext(), "定位权限未授权", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AMapLocationClient.updatePrivacyAgree(requireContext(), true)
        AMapLocationClient.updatePrivacyShow(requireContext(), true, true)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mapView = binding.mapView
        binding.scrollView.isNestedScrollingEnabled = false

        initMap(savedInstanceState)
        initBottomSheet()
        initCommonPlacesList()
        setListeners()
        solveMapTouchConflict()

        // 权限检查
        if (checkPermissions()) {
            initLocationClient()
        }
    }

    private fun initCommonPlacesList() {
        commonPlacesList.clear()

        // 加载保存的家/公司/常用地点
        val saved = CommonPlaceManager.getAllSavedPlaces(requireContext())
        if (saved.isNotEmpty()) {
            commonPlacesList.addAll(saved)
        }

        // 如果没有保存任何地点，显示默认
        if (commonPlacesList.isEmpty()) {
            commonPlacesList.addAll(listOf(
                "家",
                "公司",
                "学校",
                "医院",
                "超市"
            ))
        }

        // 刷新适配器
        commonAdapter = CommonAdapter(
            requireContext(),
            commonPlacesList,
            { item ->
                val intent = Intent(requireContext(), SearchTwoActivity::class.java)
                intent.putExtra("selectedEndName", item)
                startActivity(intent)
            }
        )

        binding.recChangs.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recChangs.adapter = commonAdapter

        // 控制显示/隐藏：如果有保存的常用地址，显示列表；否则显示添加提示
        if (saved.isNotEmpty()) {
            binding.recChangs.visibility = View.VISIBLE
            binding.tvChangs.visibility = View.GONE
        } else {
            binding.recChangs.visibility = View.GONE
            binding.tvChangs.visibility = View.VISIBLE
        }
    }

    /**
     * 初始化定位（唯一一次，无冲突）
     */
    private fun initLocationClient() {
        try {
            // 优先从本地获取定位信息
            val savedLatLng = MmkvUtils.getObject("locationLatLng", LatLng::class.java)
            if (savedLatLng != null) {
                Log.d("HomeFragment", "从本地获取定位信息: $savedLatLng")
                // 使用本地保存的定位信息
                currentLocation = LocationSnapshot(savedLatLng.latitude, savedLatLng.longitude, "", "")
                MainApplication.mCurrentLocation = currentLocation
                
                // 在地图上显示本地定位
                aMap?.let { map ->
                    val latLng = LatLng(savedLatLng.latitude, savedLatLng.longitude)
                    if (currentMarker == null) {
                        currentMarker = map.addMarker(
                            MarkerOptions()
                                .position(latLng)
                                .title("当前位置")
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                        )
                    } else {
                        currentMarker?.position = latLng
                    }
                    
                    // 第一次定位移动地图
                    if (firstLocate) {
                        firstLocate = false
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16.5f))
                    }
                }
            } else {
                // 本地没有定位信息，启动定位客户端
                locationClient = AMapLocationClient(requireContext())
                locationClient.setLocationListener(this)

                val locationOption = AMapLocationClientOption()
                locationOption.locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                locationOption.isOnceLocation = false
                locationOption.isOnceLocationLatest = true

                locationClient.setLocationOption(locationOption)
                locationClient.startLocation()
            }
        } catch (e: Exception) {
            Log.e("HomeFragment", "定位初始化失败: ${e.message}")
        }
    }

    /**
     * 检查定位权限
     */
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

    /**
     * 初始化地图
     */
    private fun initMap(savedInstanceState: Bundle?) {
        mapView?.onCreate(savedInstanceState)
        aMap = mapView?.map
        aMap?.uiSettings?.isZoomControlsEnabled = false
        aMap?.uiSettings?.isMyLocationButtonEnabled = false
        aMap?.isMyLocationEnabled = true
        
        // 初始化指南针功能
        initCompass()
    }
    
    /**
     * 初始化指南针功能
     */
    private fun initCompass() {
        // 初始化传感器
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        
        // 注册传感器监听器
        accelerometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }
        magnetometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }
        
        // 监听地图旋转，更新指南针角度
        aMap?.setOnCameraChangeListener(object : AMap.OnCameraChangeListener {
            override fun onCameraChange(cameraPosition: CameraPosition) {
                // 获取地图旋转角度（0-360度）
                val rotation = cameraPosition.bearing
                // 更新指南针旋转角度
                binding.ivCompass.rotation = rotation
            }
            
            override fun onCameraChangeFinish(cameraPosition: CameraPosition) {
                // 相机位置改变完成时的回调
            }
        })
        
        // 指南针点击事件：先检查权限，然后重置地图到正北方向
        binding.ivCompass.setOnClickListener {
            if (checkPermissions()) {
                // 权限已授予，重置地图到正北方向
                aMap?.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.builder()
                            .target(aMap?.cameraPosition?.target ?: LatLng(39.9042, 116.4074))
                            .zoom(aMap?.cameraPosition?.zoom ?: 16.5f)
                            .bearing(0f) // 正北方向
                            .tilt(aMap?.cameraPosition?.tilt ?: 0f)
                            .build()
                    )
                )
            } else {
                // 权限未授予，先申请权限
                requestLocationPermissions()
            }
        }
    }
    
    /**
     * 计算设备方向并更新指南针
     */
    private fun calculateOrientation() {
        if (accelerometerValues == null || magneticFieldValues == null) return
        
        val R = FloatArray(9)
        val I = FloatArray(9)
        
        if (SensorManager.getRotationMatrix(R, I, accelerometerValues, magneticFieldValues)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(R, orientation)
            
            // 计算方位角（弧度转角度，0-360度）
            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val compassAngle = if (azimuth < 0) azimuth + 360 else azimuth
            
            // 更新指南针旋转角度
            binding.ivCompass.rotation = compassAngle
        }
    }

    private fun requestLocationPermissions() {
        showSnarkBar()
        requestPermissionLauncher.launch(permissions)
    }

    private fun showSnarkBar() {
        snackbar = PermissionSnackbar(requireContext(), binding.root)
        snackbar.show("权限使用说明", "申请位置信息权限，用于展示当前位置与路线规划")
    }

    /**
     * 初始化底部弹窗
     */
    private fun initBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(binding.llBottomContainer)
        bottomSheetBehavior.peekHeight = 60.dpToPx()
        bottomSheetBehavior.isHideable = false
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        bottomSheetBehavior.halfExpandedRatio = 0.40f

        bottomSheetBehavior.addBottomSheetCallback(object :
            BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {}
            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                if (slideOffset > 0.2f) {
                    bottomSheetBehavior.state = BottomSheetBehavior.STATE_HALF_EXPANDED
                }
            }
        })
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }

    /**
     * 所有点击事件
     */
    private fun setListeners() {
        binding.llSearchBox.setOnClickListener {
            if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_COLLAPSED) {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_HALF_EXPANDED
            }
        }

        binding.ivZoomIn.setOnClickListener { aMap?.animateCamera(CameraUpdateFactory.zoomIn()) }
        binding.ivZoomOut.setOnClickListener { aMap?.animateCamera(CameraUpdateFactory.zoomOut()) }
        binding.ivMyLocation.setOnClickListener { startLocate() }
//        binding.ivLocation.setOnClickListener { startLocate() }
        binding.linGas.setOnClickListener {
            val intent = Intent(requireContext(), SearchTwoActivity::class.java)
            intent.putExtra("gas","加油站")
            startActivity(intent)
        }
        binding.linChong.setOnClickListener {
            val intent = Intent(requireContext(), SearchTwoActivity::class.java)
            intent.putExtra("chong","充电站")
            startActivity(intent)
        }
        binding.linChang.setOnClickListener {
            val intent = Intent(requireContext(), CommonPlacesActivity::class.java)
            startActivity(intent)
        }

        binding.linTq.setOnClickListener {
            val intent = Intent(requireContext(), WeatherActivity::class.java)
            startActivity(intent)
        }
        binding.linTian.setOnClickListener {
            val intent = Intent(requireContext(), CommonPlacesActivity::class.java)
            startActivity(intent)
        }

        binding.ivMapLayer.setOnClickListener {
            aMap?.mapType = when (aMap?.mapType) {
                AMap.MAP_TYPE_NORMAL -> AMap.MAP_TYPE_SATELLITE
                AMap.MAP_TYPE_SATELLITE -> AMap.MAP_TYPE_NIGHT
                else -> AMap.MAP_TYPE_NORMAL
            }
        }

        // 搜索点击
        binding.llSearchNormal.setOnClickListener { goSearch() }
        binding.etSearch.setOnClickListener { goSearch() }

        // 导航方式
        binding.linJia.setOnClickListener { startNaviSearch(binding.linJia) }
        binding.linGong.setOnClickListener { startNaviSearch(binding.linGong) }
        binding.linQixing.setOnClickListener { startNaviSearch(binding.linQixing) }
        binding.linBu.setOnClickListener { startNaviSearch(binding.linBu) }
    }

    /**
     * 跳转搜索页（先检查权限）
     */
    private fun goSearch() {
        if (checkPermissions()) {
            val intent = Intent(requireContext(), SearchActivity::class.java)
            // 传递参数，用于标识是从HomeFragment跳转过来的
            intent.putExtra("from_home", true)
            startActivity(intent)
        } else {
            requestLocationPermissions()
        }
    }

    /**
     * 开始定位
     */
    private fun startLocate() {
        if (checkPermissions()) {
            locationClient.startLocation()
        } else {
            requestLocationPermissions()
        }
    }

    /**
     * 导航类型搜索
     */


// 导航类型搜索
    private fun startNaviSearch(view: View) {  // 这里加 View
        if (!checkPermissions()) {
            requestLocationPermissions()
            return
        }

        val intent = Intent(requireContext(), SearchActivity::class.java)

        // 正确写法：用传进来的 view.id
        when (view.id) {
            R.id.lin_jia -> intent.putExtra("nav_type", "drive")
            R.id.lin_qixing -> intent.putExtra("nav_type", "ride")
            R.id.lin_bu -> intent.putExtra("nav_type", "walk")
        }

        startActivity(intent)
    }

    /**
     * 解决地图滑动冲突
     */
    private fun solveMapTouchConflict() {
        mapView?.setOnTouchListener { _, _ ->
            binding.root.requestDisallowInterceptTouchEvent(true)
            false
        }
    }

    /**
     * 定位结果回调（最核心：成功赋值当前位置）
     */
    override fun onLocationChanged(location: AMapLocation?) {
        if (location == null || location.errorCode != AMapLocation.LOCATION_SUCCESS) {
            Toast.makeText(requireContext(), "定位失败", Toast.LENGTH_SHORT).show()
            return
        }

        // ✅ 核心修复：赋值当前位置 + 全局位置
        currentLocation = LocationSnapshot.fromLocation(location)
        MainApplication.mCurrentLocation = currentLocation

        // 保存定位信息到本地
        val latLng = LatLng(location.latitude, location.longitude)
        MmkvUtils.putObject("locationLatLng", latLng)
        Log.d("HomeFragment", "保存定位信息到本地: $latLng")

        // ✅ 地图标记
        aMap?.let { map ->
            if (currentMarker == null) {
                currentMarker = map.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("当前位置")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                )
            } else {
                currentMarker?.position = latLng
            }

            // ✅ 第一次定位移动地图
            if (firstLocate) {
                firstLocate = false
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16.5f))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
        initCommonPlacesList()
        // 重新注册传感器监听器
        accelerometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }
        magnetometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
        // 注销传感器监听器
        sensorManager.unregisterListener(sensorEventListener)
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDestroy()
        locationClient.onDestroy()
        // 确保传感器监听器被注销
        sensorManager.unregisterListener(sensorEventListener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }
}