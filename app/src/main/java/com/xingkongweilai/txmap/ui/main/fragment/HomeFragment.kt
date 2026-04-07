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
    private var locationClient: AMapLocationClient? = null // 改为可空，修复崩溃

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

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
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

        if (checkPermissions()) {
            initLocationClient()
        }
    }

    private fun initCommonPlacesList() {
        commonPlacesList.clear()
        val saved = CommonPlaceManager.getAllSavedPlaces(requireContext())
        if (saved.isNotEmpty()) {
            commonPlacesList.addAll(saved)
        }

        if (commonPlacesList.isEmpty()) {
            commonPlacesList.addAll(listOf("家", "公司", "学校", "医院", "超市"))
        }

        commonAdapter = CommonAdapter(
            requireContext(), commonPlacesList
        ) { item ->
            val intent = Intent(requireContext(), SearchTwoActivity::class.java)
            intent.putExtra("selectedEndName", item)
            startActivity(intent)
        }

        binding.recChangs.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recChangs.adapter = commonAdapter

        if (saved.isNotEmpty()) {
            binding.recChangs.visibility = View.VISIBLE
            binding.tvChangs.visibility = View.GONE
        } else {
            binding.recChangs.visibility = View.GONE
            binding.tvChangs.visibility = View.VISIBLE
        }
    }

    /**
     * 修复：无论是否有缓存，都保证 locationClient 被初始化
     */
    private fun initLocationClient() {
        try {
            // 1. 先创建定位客户端（必走）
            if (locationClient == null) {
                locationClient = AMapLocationClient(requireContext())
                locationClient!!.setLocationListener(this)

                val option = AMapLocationClientOption()
                option.locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                option.isOnceLocation = false
                option.isOnceLocationLatest = true
                locationClient!!.setLocationOption(option)
            }

            // 2. 读取本地缓存
            val savedLatLng = MmkvUtils.getObject("locationLatLng", LatLng::class.java)
            if (savedLatLng != null) {
                Log.d("HomeFragment", "使用本地缓存定位: $savedLatLng")
                currentLocation = LocationSnapshot(savedLatLng.latitude, savedLatLng.longitude, "", "")
                MainApplication.mCurrentLocation = currentLocation

                aMap?.let { map ->
                    if (currentMarker == null) {
                        currentMarker = map.addMarker(
                            MarkerOptions()
                                .position(savedLatLng)
                                .title("当前位置")
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                        )
                    } else {
                        currentMarker?.position = savedLatLng
                    }

                    if (firstLocate) {
                        firstLocate = false
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(savedLatLng, 16.5f))
                    }
                }
            }

            // 3. 启动定位（一定会执行，不会崩溃）
            locationClient!!.startLocation()

        } catch (e: Exception) {
            Log.e("HomeFragment", "定位初始化失败: ${e.message}")
        }
    }

    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun initMap(savedInstanceState: Bundle?) {
        mapView?.onCreate(savedInstanceState)
        aMap = mapView?.map
        aMap?.uiSettings?.isZoomControlsEnabled = false
        aMap?.uiSettings?.isMyLocationButtonEnabled = false
        aMap?.isMyLocationEnabled = true

        initCompass()
    }

    private fun initCompass() {
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        accelerometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }
        magnetometer?.let { sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI) }

        aMap?.setOnCameraChangeListener(object : AMap.OnCameraChangeListener {
            override fun onCameraChange(cameraPosition: CameraPosition) {
                binding.ivCompass.rotation = cameraPosition.bearing
            }

            override fun onCameraChangeFinish(cameraPosition: CameraPosition) {}
        })

        binding.ivCompass.setOnClickListener {
            aMap?.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.builder()
                        .target(aMap?.cameraPosition?.target ?: LatLng(39.9042, 116.4074))
                        .zoom(aMap?.cameraPosition?.zoom ?: 16.5f)
                        .bearing(0f)
                        .tilt(0f)
                        .build()
                )
            )
        }
    }

    private fun calculateOrientation() {
        if (accelerometerValues == null || magneticFieldValues == null) return

        val R = FloatArray(9)
        val I = FloatArray(9)

        if (SensorManager.getRotationMatrix(R, I, accelerometerValues, magneticFieldValues)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(R, orientation)
            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val compassAngle = if (azimuth < 0) azimuth + 360 else azimuth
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

    private fun initBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(binding.llBottomContainer)
        bottomSheetBehavior.peekHeight = 60.dpToPx()
        bottomSheetBehavior.isHideable = false
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        bottomSheetBehavior.halfExpandedRatio = 0.40f

        bottomSheetBehavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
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

    private fun setListeners() {
        binding.llSearchBox.setOnClickListener {
            if (bottomSheetBehavior.state == BottomSheetBehavior.STATE_COLLAPSED) {
                bottomSheetBehavior.state = BottomSheetBehavior.STATE_HALF_EXPANDED
            }
        }

        binding.ivZoomIn.setOnClickListener { aMap?.animateCamera(CameraUpdateFactory.zoomIn()) }
        binding.ivZoomOut.setOnClickListener { aMap?.animateCamera(CameraUpdateFactory.zoomOut()) }
        binding.ivMyLocation.setOnClickListener { startLocate() }

        binding.linGas.setOnClickListener {
            val intent = Intent(requireContext(), SearchTwoActivity::class.java)
            intent.putExtra("gas", "加油站")
            startActivity(intent)
        }
        binding.linChong.setOnClickListener {
            val intent = Intent(requireContext(), SearchTwoActivity::class.java)
            intent.putExtra("chong", "充电站")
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

        binding.llSearchNormal.setOnClickListener { goSearch() }
        binding.etSearch.setOnClickListener { goSearch() }

        binding.linJia.setOnClickListener { startNaviSearch(binding.linJia) }
        binding.linGong.setOnClickListener { startNaviSearch(binding.linGong) }
        binding.linQixing.setOnClickListener { startNaviSearch(binding.linQixing) }
        binding.linBu.setOnClickListener { startNaviSearch(binding.linBu) }
    }

    private fun goSearch() {
        if (checkPermissions()) {
            val intent = Intent(requireContext(), SearchActivity::class.java)
            intent.putExtra("from_home", true)
            startActivity(intent)
        } else {
            requestLocationPermissions()
        }
    }

    /**
     * 修复：安全定位，绝不崩溃
     */
    private fun startLocate() {
        if (!checkPermissions()) {
            requestLocationPermissions()
            return
        }

        if (currentLocation != null) {
            val latLng = LatLng(currentLocation!!.latitude, currentLocation!!.longitude)
            aMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(latLng, 16.5f)
            )
            // 同时刷新一次定位
            locationClient?.startLocation()
            return
        }

        // 如果还没有定位 → 启动定位
        if (locationClient == null) {
            initLocationClient()
        } else {
            locationClient?.startLocation()
        }
    }

    private fun startNaviSearch(view: View) {
        if (!checkPermissions()) {
            requestLocationPermissions()
            return
        }

        val intent = Intent(requireContext(), SearchActivity::class.java)
        when (view.id) {
            R.id.lin_jia -> intent.putExtra("nav_type", "drive")
            R.id.lin_qixing -> intent.putExtra("nav_type", "ride")
            R.id.lin_bu -> intent.putExtra("nav_type", "walk")
        }
        startActivity(intent)
    }

    private fun solveMapTouchConflict() {
        mapView?.setOnTouchListener { _, _ ->
            binding.root.requestDisallowInterceptTouchEvent(true)
            false
        }
    }

    override fun onLocationChanged(location: AMapLocation?) {
        if (location == null || location.errorCode != AMapLocation.LOCATION_SUCCESS) {
            Toast.makeText(requireContext(), "定位失败", Toast.LENGTH_SHORT).show()
            return
        }

        currentLocation = LocationSnapshot.fromLocation(location)
        MainApplication.mCurrentLocation = currentLocation

        val latLng = LatLng(location.latitude, location.longitude)
        MmkvUtils.putObject("locationLatLng", latLng)
        MmkvUtils.putString("cityName", location.city ?: "") // 城市也存
        MmkvUtils.putString("address", location.address ?: "") // 地址也存

        // 3. 地图标记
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

            // 首次定位 → 移动地图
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

        // ✅【修复核心】
        // 其他页面授权后，回到这里自动检测、自动定位
        if (checkPermissions()) {
            if (locationClient == null) {
                // 从未初始化 → 初始化并定位
                initLocationClient()
            } else {
                // 已初始化 → 直接刷新定位
                startLocate()
            }
        }

        // 传感器
        accelerometer?.let {
            sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI)
        }
        magnetometer?.let {
            sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
        sensorManager.unregisterListener(sensorEventListener)
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDestroy()
        locationClient?.onDestroy() // 安全
        sensorManager.unregisterListener(sensorEventListener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }
}