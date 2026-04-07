package com.xingkongweilai.txmap.ui.main.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.amap.api.maps.model.LatLng
import com.blankj.utilcode.util.GsonUtils
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.ActivityCommonPlacesBinding
import com.xingkongweilai.txmap.utils.CommonPlaceManager
import com.xingkongweilai.txmap.utils.MmkvUtils

class CommonPlacesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCommonPlacesBinding
    private var mCurrentLocation: LatLng? = null

    private var homeName: String? = null
    private var companyName: String? = null
    private var commonName: String? = null

    private var homeLatLng: LatLng? = null
    private var companyLatLng: LatLng? = null
    private var commonLatLng: LatLng? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCommonPlacesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        getCurrentLocationFromLocal()
        loadSavedPlaces()

        binding.ivBack.setOnClickListener { finish() }
        binding.imgDelete.setOnClickListener { showDeleteConfirmDialog("home") }
        binding.imgDeletes.setOnClickListener { showDeleteConfirmDialog("company") }
        binding.imgDeletess.setOnClickListener { showDeleteConfirmDialog("common") }

        // 导航
        binding.rlDh.setOnClickListener { navigateTo(homeLatLng, homeName) }
        binding.rlDh2.setOnClickListener { navigateTo(companyLatLng, companyName) }
        binding.rlDh3.setOnClickListener { navigateTo(commonLatLng, commonName) }

        // 家庭地点出行方式
        binding.rlTwo.setOnClickListener { setHomeTransportMode(0) }
        binding.rlThree.setOnClickListener { setHomeTransportMode(1) }
        binding.rlFour.setOnClickListener { setHomeTransportMode(2) }
        binding.rlFive.setOnClickListener { setHomeTransportMode(3) }

        // 公司地点出行方式
        binding.rlSix.setOnClickListener { setCompanyTransportMode(0) }
        binding.rlEight.setOnClickListener { setCompanyTransportMode(1) }
        binding.rlSeven.setOnClickListener { setCompanyTransportMode(2) }
        binding.rlNine.setOnClickListener { setCompanyTransportMode(3) }

        // 常用地点出行方式
        binding.rlSixs.setOnClickListener { setCommonTransportMode(0) }
        binding.rlEights.setOnClickListener { setCommonTransportMode(1) }
        binding.rlSevens.setOnClickListener { setCommonTransportMode(2) }
        binding.rlNines.setOnClickListener { setCommonTransportMode(3) }

        // 设置地址
        binding.rlJiating.setOnClickListener {
            val intent = Intent(this, PlacesDetailsActivity::class.java)
            intent.putExtra("type", "home")
            placeDetailsLauncher.launch(intent)
        }
        binding.rlGongsi.setOnClickListener {
            val intent = Intent(this, PlacesDetailsActivity::class.java)
            intent.putExtra("type", "company")
            placeDetailsLauncher.launch(intent)
        }
        binding.rlChangyong.setOnClickListener {
            val intent = Intent(this, PlacesDetailsActivity::class.java)
            intent.putExtra("type", "common")
            placeDetailsLauncher.launch(intent)
        }
    }

    // 从本地取当前定位
    private fun getCurrentLocationFromLocal() {
        val locationStr = MmkvUtils.getString("locationLatLng", "")
        mCurrentLocation = GsonUtils.fromJson(locationStr, LatLng::class.java)
    }

    // ==============================================
    // 🔥 导航：有坐标用坐标，没坐标用地址名！
    // ==============================================
    private fun navigateTo(endLatLng: LatLng?, endName: String?) {
        if (mCurrentLocation == null) {
            Toast.makeText(this, "无法获取当前位置，请先定位", Toast.LENGTH_SHORT).show()
            return
        }

        // 🔥 不需要判断 endLatLng 为空！
        // 直接导航
        openNavigationApp(mCurrentLocation!!, endLatLng, endName)
    }

    // ==============================================
    // 🔥 智能导航：有坐标 → 坐标；没坐标 → 地址名
    // ==============================================
    private fun openNavigationApp(start: LatLng, endLatLng: LatLng?, endName: String?) {
        try {
            val uri = if (endLatLng != null) {
                // 有坐标
                Uri.parse("amapuri://route/plan?" +
                        "slat=${start.latitude}&slon=${start.longitude}" +
                        "&dlat=${endLatLng.latitude}&dlon=${endLatLng.longitude}" +
                        "&dname=${Uri.encode(endName ?: "目的地")}" +
                        "&dev=0&t=0")
            } else {
                // 没有坐标，直接用地址名称导航
                Uri.parse("amapuri://route/plan?" +
                        "slat=${start.latitude}&slon=${start.longitude}" +
                        "&dname=${Uri.encode(endName ?: "目的地")}" +
                        "&dev=0&t=0")
            }

            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "未安装高德地图", Toast.LENGTH_SHORT).show()
        }
    }

    // 读取保存的地址
    private fun loadSavedPlaces() {
        // 家
        homeName = CommonPlaceManager.getHome(this)
        homeLatLng = CommonPlaceManager.getHomeLatLng(this)
        if (homeName != null) {
            binding.rlJia.visibility = View.GONE
            binding.rlJia2.visibility = View.VISIBLE
            binding.tvLocaljia.text = homeName
        }

        // 公司
        companyName = CommonPlaceManager.getCompany(this)
        companyLatLng = CommonPlaceManager.getCompanyLatLng(this)
        if (companyName != null) {
            binding.rlGong.visibility = View.GONE
            binding.rlGong2.visibility = View.VISIBLE
            binding.tvLocalgong.text = companyName
        }

        // 常用
        commonName = CommonPlaceManager.getCommon(this)
        commonLatLng = CommonPlaceManager.getCommonLatLng(this)
        if (commonName != null) {
            binding.rlChang.visibility = View.GONE
            binding.rlChang2.visibility = View.VISIBLE
            binding.tvLocalchang.text = commonName
        }
    }

    // 保存回调
    private val placeDetailsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            val type = data?.getStringExtra("type")
            val name = data?.getStringExtra("name")
            val lat = data?.getDoubleExtra("lat", 0.0) ?: 0.0
            val lng = data?.getDoubleExtra("lng", 0.0) ?: 0.0

            if (type != null && name != null) {
                when (type) {
                    "home" -> {
                        binding.rlJia.visibility = View.GONE
                        binding.rlJia2.visibility = View.VISIBLE
                        binding.tvLocaljia.text = name
                        CommonPlaceManager.saveHome(this, name, lat, lng)
                        homeName = name
                        homeLatLng = LatLng(lat, lng)
                    }
                    "company" -> {
                        binding.rlGong.visibility = View.GONE
                        binding.rlGong2.visibility = View.VISIBLE
                        binding.tvLocalgong.text = name
                        CommonPlaceManager.saveCompany(this, name, lat, lng)
                        companyName = name
                        companyLatLng = LatLng(lat, lng)
                    }
                    "common" -> {
                        binding.rlChang.visibility = View.GONE
                        binding.rlChang2.visibility = View.VISIBLE
                        binding.tvLocalchang.text = name
                        CommonPlaceManager.saveCommon(this, name, lat, lng)
                        commonName = name
                        commonLatLng = LatLng(lat, lng)
                    }
                }
            }
        }
    }

    // 设置家庭地点出行方式
    private fun setHomeTransportMode(mode: Int) {
        // 重置所有背景和文字颜色
        resetHomeTransportModeUI()
        
        // 根据选择设置选中状态
        when (mode) {
            0 -> { // 驾车
                binding.rlTwo.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJias.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgChe.setImageResource(R.mipmap.ic_gddt_18)
            }
            1 -> { // 公共交通
                binding.rlThree.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvGong.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgJiao.setImageResource(R.mipmap.ic_gddt_16)
            }
            2 -> { // 骑行
                binding.rlFour.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvQis.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgQixing.setImageResource(R.mipmap.ic_gddt_20)
            }
            3 -> { // 步行
                binding.rlFive.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvBux.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_14)
            }
        }
    }

    // 重置家庭地点出行方式UI
    private fun resetHomeTransportModeUI() {
        binding.rlTwo.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlThree.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlFour.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlFive.setBackgroundResource(R.drawable.shape_7r_f4f4f4)

        binding.imgChe.setImageResource(R.mipmap.ic_gddt_19)
        binding.imgGong.setImageResource(R.mipmap.ic_gddt_17)
        binding.imgQixing.setImageResource(R.mipmap.ic_gddt_21)
        binding.imgBuxing.setImageResource(R.mipmap.ic_gddt_15)
        
        binding.tvJias.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvGong.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvQis.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvBux.setTextColor(resources.getColor(R.color.color_333333))
    }

    // 设置公司地点出行方式
    private fun setCompanyTransportMode(mode: Int) {
        // 重置所有背景和文字颜色
        resetCompanyTransportModeUI()
        
        // 根据选择设置选中状态
        when (mode) {
            0 -> { // 驾车
                binding.rlSix.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJia2.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgChes.setImageResource(R.mipmap.ic_gddt_18)
            }
            1 -> { // 公共交通
                binding.rlEight.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvGong2.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgJiaos.setImageResource(R.mipmap.ic_gddt_16)
            }
            2 -> { // 骑行
                binding.rlSeven.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvQi2.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgQixings.setImageResource(R.mipmap.ic_gddt_20)
            }
            3 -> { // 步行
                binding.rlNine.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvBu2.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgBuxings.setImageResource(R.mipmap.ic_gddt_14)
            }
        }
    }

    // 重置公司地点出行方式UI
    private fun resetCompanyTransportModeUI() {
        binding.rlSix.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlEight.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlSeven.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlNine.setBackgroundResource(R.drawable.shape_7r_f4f4f4)

        binding.imgChes.setImageResource(R.mipmap.ic_gddt_19)
        binding.imgJiaos.setImageResource(R.mipmap.ic_gddt_17)
        binding.imgQixings.setImageResource(R.mipmap.ic_gddt_21)
        binding.imgBuxings.setImageResource(R.mipmap.ic_gddt_15)
        
        binding.tvJia2.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvGong2.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvQi2.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvBu2.setTextColor(resources.getColor(R.color.color_333333))
    }

    // 设置常用地点出行方式
    private fun setCommonTransportMode(mode: Int) {
        // 重置所有背景和文字颜色
        resetCommonTransportModeUI()
        
        // 根据选择设置选中状态
        when (mode) {
            0 -> { // 驾车
                binding.rlSixs.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvJia3.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgChess.setImageResource(R.mipmap.ic_gddt_18)
            }
            1 -> { // 公共交通
                binding.rlEights.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvGong3.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgJiaoss.setImageResource(R.mipmap.ic_gddt_16)
            }
            2 -> { // 骑行
                binding.rlSevens.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvQi3.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgQixingss.setImageResource(R.mipmap.ic_gddt_20)
            }
            3 -> { // 步行
                binding.rlNines.setBackgroundResource(R.drawable.shape_7r_1a0086ff)
                binding.tvBu3.setTextColor(resources.getColor(R.color.color_FF0086FF))
                binding.imgBuxingss.setImageResource(R.mipmap.ic_gddt_14)
            }
        }
    }

    // 重置常用地点出行方式UI
    private fun resetCommonTransportModeUI() {
        binding.rlSixs.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlEights.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlSevens.setBackgroundResource(R.drawable.shape_7r_f4f4f4)
        binding.rlNines.setBackgroundResource(R.drawable.shape_7r_f4f4f4)

        binding.imgChess.setImageResource(R.mipmap.ic_gddt_19)
        binding.imgJiaoss.setImageResource(R.mipmap.ic_gddt_17)
        binding.imgQixingss.setImageResource(R.mipmap.ic_gddt_21)
        binding.imgBuxingss.setImageResource(R.mipmap.ic_gddt_15)
        
        binding.tvJia3.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvGong3.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvQi3.setTextColor(resources.getColor(R.color.color_333333))
        binding.tvBu3.setTextColor(resources.getColor(R.color.color_333333))
    }

    private fun showDeleteConfirmDialog(type: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_confirm_delete, null)
        val popup = PopupWindow(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        popup.isOutsideTouchable = true
        popup.isFocusable = true

        view.findViewById<View>(R.id.btn_cancel).setOnClickListener { popup.dismiss() }
        view.findViewById<View>(R.id.btn_confirm).setOnClickListener {
            when (type) {
                "home" -> {
                    CommonPlaceManager.clearHome(this)
                    binding.rlJia2.visibility = View.GONE
                    binding.rlJia.visibility = View.VISIBLE
                    homeName = null
                    homeLatLng = null
                }
                "company" -> {
                    CommonPlaceManager.clearCompany(this)
                    binding.rlGong2.visibility = View.GONE
                    binding.rlGong.visibility = View.VISIBLE
                    companyName = null
                    companyLatLng = null
                }
                "common" -> {
                    CommonPlaceManager.clearCommon(this)
                    binding.rlChang2.visibility = View.GONE
                    binding.rlChang.visibility = View.VISIBLE
                    commonName = null
                    commonLatLng = null
                }
            }
            popup.dismiss()
        }
        view.findViewById<View>(R.id.img_close).setOnClickListener { popup.dismiss() }

        popup.showAtLocation(binding.root, Gravity.CENTER, 0, 0)
    }
}