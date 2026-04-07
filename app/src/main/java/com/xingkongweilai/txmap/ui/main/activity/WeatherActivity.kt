package com.xingkongweilai.txmap.ui.main.activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.com.PermissionSnackbar
import com.xingkongweilai.txmap.databinding.FeatureActivityWeatherBinding
import com.xingkongweilai.txmap.ui.main.adapter.WeatherAdapter
import com.xingkongweilai.txmap.ui.main.vm.WeatherForecast
import com.xingkongweilai.txmap.utils.RecyclerSpace
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.AMapLocationListener
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.weather.LocalWeatherForecastResult
import com.amap.api.services.weather.LocalWeatherLiveResult
import com.amap.api.services.weather.WeatherSearch
import com.amap.api.services.weather.WeatherSearch.OnWeatherSearchListener
import com.amap.api.services.weather.WeatherSearchQuery
import com.gyf.immersionbar.ImmersionBar
import kotlin.apply
import kotlin.collections.forEach
import kotlin.collections.isNotEmpty
import kotlin.collections.map
import kotlin.isInitialized


class WeatherActivity : AppCompatActivity(), OnWeatherSearchListener, AMapLocationListener,
    WeatherAdapter.OnItemSelectedListener {

    private lateinit var binding: FeatureActivityWeatherBinding

    private lateinit var snackbar: PermissionSnackbar
    private var currentLocation = LatLonPoint(39.9042, 116.4074)
    private lateinit var locationClient: AMapLocationClient

    private var TAG = "WeatherActivity"
    private var cityName = "合肥"

    private var isLocation = false

    private lateinit var weatherAdapter: WeatherAdapter
    private var weatherList = mutableListOf<WeatherForecast>()

    private val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.entries.forEach { entry ->
            val isGranted = entry.value
            if (isGranted) {
                snackbar.dismiss()
                initLocationClient()
            } else {
                Toast.makeText(this, "位置信息权限被拒绝", Toast.LENGTH_SHORT).show()
                snackbar.dismiss()
            }
        }
    }

    fun getWeather(cityName: String) {
        val mquery = WeatherSearchQuery(cityName, WeatherSearchQuery.WEATHER_TYPE_LIVE)
        val mweathersearch = WeatherSearch(this)
        mweathersearch.setOnWeatherSearchListener(this)
        mweathersearch.query = mquery
        mweathersearch.searchWeatherAsyn()
    }

    fun weatherForecast(cityName: String) {
        val mquery2 = WeatherSearchQuery(cityName, WeatherSearchQuery.WEATHER_TYPE_FORECAST)
        val mweathersearch2 = WeatherSearch(this)
        mweathersearch2.setOnWeatherSearchListener(object : OnWeatherSearchListener {
            override fun onWeatherLiveSearched(
                weatherLiveResult: LocalWeatherLiveResult?,
                rCode: Int
            ) {}

            override fun onWeatherForecastSearched(p0: LocalWeatherForecastResult?, p1: Int) {
                if (p0 != null && p1 == 1000) {
                    weatherList.clear()
                    p0.forecastResult.weatherForecast.map { v ->
                        weatherList.add(
                            WeatherForecast(
                                v.date,
                                v.week,
                                v.dayWeather,
                                v.nightTemp,
                                v.dayTemp
                            )
                        )
                    }

                    // 数据更新后刷新适配器并设置默认选中项
                    weatherAdapter.notifyDataSetChanged()
                    // 确保列表不为空时才设置选中项
                    if (weatherList.isNotEmpty()) {
                        weatherAdapter.setSelectedPosition(0)
                    }
                }
            }
        })
        mweathersearch2.query = mquery2
        mweathersearch2.searchWeatherAsyn()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 初始化DataBinding
        binding = FeatureActivityWeatherBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ImmersionBar.with(this)
            .statusBarDarkFont(true)
            .init()

        // 接收传入的城市名称（为空时默认显示合肥）
        cityName = intent.getStringExtra("city") ?: "合肥"
        binding.tvWeatherLocaltion.text = cityName

        binding.text2.text = "空气质量：暂无数据"

        // 加载天气数据
        getWeather(cityName)
        weatherForecast(cityName)

        // 权限检查与定位初始化
        if (checkPermission()) {
            initLocationClient()
        }

        // 城市定位点击事件
        binding.tvWeatherLocaltion.setOnClickListener {
            if (checkPermission()) {
                initLocationClient()
                Toast.makeText(this, "已定位到当前城市", Toast.LENGTH_SHORT).show()
            } else {
                requestLocationPermissions()
            }
        }

        // 初始化天气预报列表适配器
        weatherAdapter = WeatherAdapter(weatherList)
        weatherAdapter.setOnItemSelectedListener(this)
        binding.rvWeatherMenu.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvWeatherMenu.setHasFixedSize(true)
        binding.rvWeatherMenu.addItemDecoration(RecyclerSpace(this, 10, R.color.transparent))
        binding.rvWeatherMenu.adapter = weatherAdapter

        // 显示广告
//        showAd()

        // 返回按钮点击事件
        binding.imageBack.setOnClickListener { finish() }
    }

    fun checkPermission(): Boolean {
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
        if (isLocation) return
        try {
            locationClient = AMapLocationClient(this)
            locationClient.setLocationListener(this)
            val locationOption = AMapLocationClientOption().apply {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isOnceLocation = true
                interval = 2000
                isNeedAddress = true
            }
            locationClient.setLocationOption(locationOption)
            locationClient.startLocation()
        } catch (e: Exception) {
            Toast.makeText(this, "Location init failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onLocationChanged(aMapLocation: AMapLocation?) {
        if (aMapLocation != null && aMapLocation.errorCode == 0) {
            isLocation = true
            currentLocation = LatLonPoint(aMapLocation.latitude, aMapLocation.longitude) // 修复之前的经纬度错误（之前写了两个latitude）
            val cityName = aMapLocation.city ?: "合肥"
            binding.tvWeatherLocaltion.text = cityName
            Log.d(TAG, "cityName:" + cityName)
            // 重新获取当前城市的天气数据
            getWeather(cityName)
            weatherForecast(cityName)
        } else {
            val errorMessage = aMapLocation?.errorInfo ?: "Unknown error"
            Log.e(TAG, "定位失败: $errorMessage")
        }
        locationClient.stopLocation()
    }

    private fun requestLocationPermissions() {
        showSnarkBar()
        requestPermissionLauncher.launch(permissions)
    }

    private fun showSnarkBar() {
        snackbar = PermissionSnackbar(this, binding.root)
        snackbar.show("权限使用说明", "申请位置信息权限，用于展示当前城市的天气信息",100f)
    }
    /**
     * 工具方法：天气类型→图标资源映射（替换为你的实际图标）
     */
    private fun getWeatherIconRes(weather: String?): Int {
        // 空值直接返回默认图标，非空则去除首尾空格
        val weatherText = weather?.trim() ?: return R.mipmap.ic_weat_qt

        return when (weatherText) {
            "晴" -> R.mipmap.ic_weat_qt
            "多云" -> R.mipmap.ic_weat_douy
            "阴" -> R.mipmap.ic_weat_yt
            "雨", "小雨" -> R.mipmap.ic_weat_xy
            "中雨" -> R.mipmap.ic_weat_zy
            "大雨" -> R.mipmap.ic_weat_day
            "雪", "小雪" -> R.mipmap.ic_weat_xx
            "中雪" -> R.mipmap.ic_weat_zx
            "雾" -> R.mipmap.ic_weat_w
            "雷阵雨" -> R.mipmap.ic_weat_lzy
            // 所有未匹配的情况返回默认图标（原逻辑默认返回晴的图标，此处保持一致）
            else -> R.mipmap.ic_weat_qt
        }
    }
    /**
     * 实时天气查询回调（核心修改：添加更新时间和空气质量显示）
     */
    @SuppressLint("SetTextI18n")
    override fun onWeatherLiveSearched(weatherLiveResult: LocalWeatherLiveResult?, rCode: Int) {
        Log.d(TAG, "rCode:" + rCode.toString())
        if (rCode == 1000) {
            if (weatherLiveResult != null && weatherLiveResult.liveResult != null) {
                val weatherlive = weatherLiveResult.liveResult

                // 1. 更新时间（格式：更新时间：yyyy-MM-dd HH:mm）
                val reportTime = weatherlive.reportTime ?: "暂无数据"
                binding.text2.text = "更新时间：$reportTime"

                // 3. 原有天气信息
                binding.tvWeatherType.text = weatherlive.weather ?: "未知"
                // 天气图标设置（保持原有逻辑，可根据需要扩展）

                // ---------------------- 4. 实时天气图标（布局ID：image_tq）----------------------
                val iconRes = getWeatherIconRes(weatherlive.weather)
                binding.image1.setImageResource(iconRes)
                binding.tvTemperature.text = "${weatherlive.temperature ?: "0"} ℃"
                binding.tvWind.text = "${weatherlive.windDirection ?: "无"}风 "
                binding.tvWindPower.text = "${weatherlive.windPower ?: "0"}级"
                binding.tvHumidity.text = "${weatherlive.humidity ?: "0"}%"

            } else {
                Log.d(TAG, "未找到结果")
                // 无数据时重置默认值
                binding.text2.text = "更新时间：暂无数据"
                binding.tvWeatherType.text = "未知"
                binding.tvTemperature.text = "0 ℃"
            }
        } else {
            Log.d(TAG, "请求错误，错误码：$rCode")
            Toast.makeText(this, "天气数据请求失败", Toast.LENGTH_SHORT).show()
            // 错误时重置默认值
            binding.text2.text = "更新时间：暂无数据"
        }
    }

    override fun onWeatherForecastSearched(p0: LocalWeatherForecastResult?, p1: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        if (::locationClient.isInitialized) {
            locationClient.onDestroy()
        }
    }

//    private fun showAd() {
//        ShowAdCommon.showInteractionAd(this, "detailOpenInsert")
//    }

    override fun onItemSelected(forecast: WeatherForecast, position: Int) {
        binding.tvTemperature.text = "${forecast.tempMax}℃"
        val iconRes = getWeatherIconRes(forecast.weather)
        binding.image1.setImageResource(iconRes)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        setResult(RESULT_OK, intent)
    }
}

