package com.xingkongweilai.txmap.ui.main.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amap.api.maps.MapsInitializer
import com.xingkongweilai.txmap.MainApplication
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.ActivitySearchTwoBinding
import com.xingkongweilai.txmap.ui.main.adapter.SearchResultAdapter
import com.xingkongweilai.txmap.utils.AMapSearchUtils
import com.xingkongweilai.txmap.utils.SearchHistoryUtils
import com.xingkongweilai.txmap.view.IntentKeys
import com.xingkongweilai.txmap.view.MapPlace
import com.amap.api.services.core.PoiItem

class SearchTwoActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchTwoBinding
    private val DEFAULT_NEARBY_RADIUS = 3000
    private lateinit var mResultAdapter: SearchResultAdapter
    private lateinit var rvSearchResult: RecyclerView
    private var mIsLoading = false
    private var mCurrentPage = 0
    private var mCurrentKeyword = ""
    private var mUseNearbySearch = false

    // 记录当前选中的 起点 和 终点
    private var startPlace: MapPlace? = null
    private var endPlace: MapPlace? = null
    private var currentInputMode = 0 // 0=起点 1=终点

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchTwoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        rvSearchResult = findViewById(R.id.rec_search_result)

        MapsInitializer.updatePrivacyAgree(this, true)
        MapsInitializer.updatePrivacyShow(this, true, true)

        initViews()
        initLogic()
        initIntentData()
    }

    private fun initViews() {
        binding.edtMinelocal.setText("我的位置")
        startPlace = MainApplication.mCurrentLocation?.let {
            MapPlace(
                "",
                "我的位置",
                it.address,
                it.city,
                it.latitude,
                it.longitude,
                0
            )
        }
    }

    private fun initLogic() {
        rvSearchResult.layoutManager = LinearLayoutManager(this)
        mResultAdapter = SearchResultAdapter(object : SearchResultAdapter.OnItemClickListener {
            override fun onItemClick(place: PoiItem) {
                val mapPlace = MapPlace.fromPoiItem(place)
                if (currentInputMode == 0) {
                    startPlace = mapPlace
                    binding.edtMinelocal.setText(place.title)
                } else {
                    endPlace = mapPlace
                    binding.edtEndtwo.setText(place.title)
                }
                mResultAdapter.setData(emptyList())

                // 如果起点终点都有 → 跳转路线页面
                if (startPlace != null && endPlace != null) {
                    gotoRoutePlan()
                }
            }
        })
        rvSearchResult.adapter = mResultAdapter

        // 分页加载
        rvSearchResult.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 && !recyclerView.canScrollVertically(1) && !mIsLoading) {
                    loadMore()
                }
            }
        })

        // ========== 起点输入 ==========
        binding.edtMinelocal.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) currentInputMode = 0
        }
        binding.edtMinelocal.addTextChangedListener(SearchWatcher())
        binding.edtMinelocal.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val kw = binding.edtMinelocal.text.toString().trim()
                if (kw.isNotEmpty()) performSearch(kw, false)
                true
            } else false
        }

        // ========== 终点输入 ==========
        binding.edtEndtwo.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) currentInputMode = 1
        }
        binding.edtEndtwo.addTextChangedListener(SearchWatcher())
        binding.edtEndtwo.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val kw = binding.edtEndtwo.text.toString().trim()
                if (kw.isNotEmpty()) performSearch(kw, false)
                true
            } else false
        }

        // 返回
        binding.imgBack.setOnClickListener { finish() }

        // 交换起点终点
        binding.imgHuhuan.setOnClickListener {
            val s = binding.edtMinelocal.text.toString()
            val e = binding.edtEndtwo.text.toString()
            binding.edtMinelocal.setText(e)
            binding.edtEndtwo.setText(s)

            val temp = startPlace
            startPlace = endPlace
            endPlace = temp
        }
    }

    // 统一搜索监听
    inner class SearchWatcher : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            val kw = s.toString().trim()
            if (kw.isNotEmpty()) performSearch(kw, false)
            else mResultAdapter.setData(emptyList())
        }
        override fun afterTextChanged(s: Editable?) {}
    }

    private fun loadMore() {
        mCurrentPage++
        performSearch(mCurrentKeyword, true)
    }

    private fun performSearch(keyword: String, isLoadMore: Boolean) {
        if (TextUtils.isEmpty(keyword)) return
        mCurrentKeyword = keyword
        mIsLoading = true

        if (!isLoadMore) {
            mCurrentPage = 0
            SearchHistoryUtils.saveSearchHistory(this, keyword)
        }

        val currentLocation = MainApplication.mCurrentLocation
        val city = currentLocation?.city ?: ""

        val listener = object : AMapSearchUtils.OnPoiSearchListener {
            override fun onPoiSearched(poiItems: List<PoiItem>, page: Int) {
                mIsLoading = false
                if (isLoadMore) {
                    val list = ArrayList(mResultAdapter.getData())
                    list.addAll(poiItems)
                    mResultAdapter.setData(list)
                } else {
                    mResultAdapter.setData(poiItems)
                    rvSearchResult.scrollToPosition(0)
                }
            }

            override fun onPoiSearchFailed(errorCode: Int) {
                mIsLoading = false
                if (isLoadMore && mCurrentPage > 0) mCurrentPage--
                Toast.makeText(this@SearchTwoActivity, "搜索失败", Toast.LENGTH_SHORT).show()
            }
        }

        if (currentLocation != null && mUseNearbySearch) {
            AMapSearchUtils.searchNearbyPoi(
                this, keyword, currentLocation.toLatLonPoint(),
                city, mCurrentPage, DEFAULT_NEARBY_RADIUS, listener
            )
        } else {
            AMapSearchUtils.searchPoi(this, keyword, city, mCurrentPage, listener)
        }
    }

    // 跳转到路线页面（携带起点+终点）
    private fun gotoRoutePlan() {
        val intent = Intent(this, RoutePlanActivity::class.java)
        intent.putExtra(IntentKeys.EXTRA_START_PLACE, startPlace)
        intent.putExtra(IntentKeys.EXTRA_PLACE, endPlace)
        
        // 传递导航类型
        val navType = this.intent.getStringExtra("nav_type")
        if (!navType.isNullOrEmpty()) {
            intent.putExtra("nav_type", navType)
        }
        
        startActivity(intent)
    }

    private fun initIntentData() {
        mUseNearbySearch = intent.getBooleanExtra(IntentKeys.EXTRA_USE_NEARBY_SEARCH, false)
        val keyword = intent.getStringExtra(IntentKeys.EXTRA_SEARCH_KEYWORD)


        val endName = intent.getStringExtra("selectedEndName")
        val gss = intent.getStringExtra("gas")
        val full = intent.getStringExtra("chong")
        if (!endName.isNullOrBlank()) {
            binding.edtEndtwo.setText(endName) // 直接显示在 edt_endtwo
            currentInputMode = 1 // 标记当前在输入终点
        }
        if (!gss.isNullOrBlank()) {
            binding.edtEndtwo.setText(gss) // 直接显示在 edt_endtwo
            currentInputMode = 1 // 标记当前在输入终点
        }
        if (!full.isNullOrBlank()) {
            binding.edtEndtwo.setText(full) // 直接显示在 edt_endtwo
            currentInputMode = 1 // 标记当前在输入终点
        }

        if (!TextUtils.isEmpty(keyword)) {
            binding.edtEndtwo.setText(keyword)
            binding.edtEndtwo.post { performSearch(keyword!!, false) }
        }
    }
}