package com.xingkongweilai.txmap.ui.main.activity;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.amap.api.location.AMapLocation;
import com.amap.api.location.AMapLocationClient;
import com.amap.api.location.AMapLocationClientOption;
import com.amap.api.location.AMapLocationListener;
import com.amap.api.maps.MapsInitializer;
import com.amap.api.maps.model.LatLng;
import com.amap.api.services.core.AMapException;
import com.amap.api.services.core.LatLonPoint;
import com.amap.api.services.core.PoiItemV2;
import com.amap.api.services.poisearch.PoiResultV2;
import com.amap.api.services.poisearch.PoiSearchV2;
import com.blankj.utilcode.util.GsonUtils;
import com.gyf.immersionbar.ImmersionBar;

import java.util.ArrayList;
import java.util.List;

import com.xingkongweilai.txmap.databinding.ActivityHomeGoodsListBinding;
import com.xingkongweilai.txmap.ui.main.adapter.PoiListAdapter;

public class HomeGoodsListActivity extends AppCompatActivity {

    private ActivityHomeGoodsListBinding binding;
    private PoiListAdapter homeGoodsAdapter;
    private List<PoiItemV2> poiItems = new ArrayList<>();

    // ========== 分页加载核心变量 ==========
    private int currentPage = 1; // 当前页码（默认第一页）
    private boolean isLoading = false; // 是否正在加载（防止重复请求）
    private boolean hasMoreData = true; // 是否有更多数据（默认有）
    private String title; // 页面标题
    private String classname; // 分类名称
    private String type; // 请求类型（1/其他）

    // ========== 高德地图定位和POI搜索相关变量 ==========
    private AMapLocationClient locationClient;
    private LatLonPoint currLocationPoint = new LatLonPoint(39.9042, 116.4074); // 默认位置：北京天安门
    private LatLng currLocation = new LatLng(39.9042, 116.4074);
    private PoiSearchV2 poiSearch;
    private static final int SEARCH_RADIUS = 3000; // 搜索半径：3公里

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeGoodsListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
//        ShowAdCommon.INSTANCE.showInteractionAd(this, "detailOpenInsert");
        initView();
        initIntentData(); // 抽离Intent数据解析
        if ("1".equals(type)) {
            // 搜索模式：初始化定位并搜索附近美食
            if (checkPermissions()) {
                initLocation();
            } else {
                // 无权限时使用默认位置搜索
                searchNearby(classname, currentPage);
            }
        } else {
            // 非搜索模式：使用原有接口
            initData(currentPage); // 初始化第一页数据
        }
        addRecyclerViewScrollListener(); // 添加滑动监听

        MapsInitializer.updatePrivacyAgree(this, true);
        MapsInitializer.updatePrivacyShow(this, true, true);
    }

    /**
     * 抽离Intent数据解析（代码解耦）
     */
    private void initIntentData() {
        Intent intent = getIntent();
        title = intent.getStringExtra("title");
        classname = intent.getStringExtra("classname");
        type = intent.getStringExtra("type");
        binding.textTitle.setText(title);
    }

    /**
     * 检查位置权限
     */
    private boolean checkPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 初始化定位客户端
     */
    private void initLocation() {
        try {
            locationClient = new AMapLocationClient(this);
            locationClient.setLocationListener(new AMapLocationListener() {
                @Override
                public void onLocationChanged(AMapLocation aMapLocation) {
                    if (aMapLocation != null && aMapLocation.getErrorCode() == 0) {
                        // 获取到位置
                        double latitude = aMapLocation.getLatitude();
                        double longitude = aMapLocation.getLongitude();
                        currLocation = new LatLng(latitude, longitude);
                        currLocationPoint = new LatLonPoint(latitude, longitude);
                        homeGoodsAdapter.setCurrentLocation(currLocation);
                        Log.d("HomeGoodsListActivity", "Location obtained: " + currLocation);
                        // 搜索附近的美食
                        searchNearby(classname, currentPage);
                    } else {
                        // 定位失败，使用默认位置
                        String errorMessage = aMapLocation != null ? aMapLocation.getErrorInfo() : "Unknown error";
                        Log.e("HomeGoodsListActivity", "定位失败: " + errorMessage);
                        searchNearby(classname, currentPage);
                    }
                    // 停止定位
                    if (locationClient != null) {
                        locationClient.stopLocation();
                    }
                }
            });

            AMapLocationClientOption locationOption = new AMapLocationClientOption();
            locationOption.setLocationMode(AMapLocationClientOption.AMapLocationMode.Hight_Accuracy);
            locationOption.setOnceLocation(true);
            locationOption.setOnceLocationLatest(true);

            locationClient.setLocationOption(locationOption);
            locationClient.startLocation();
        } catch (Exception e) {
            Log.e("HomeGoodsListActivity", "Failed to init location: " + e.getMessage());
            // 定位失败，使用默认位置
            searchNearby(classname, currentPage);
        }
    }

    /**
     * 搜索附近的POI
     */
    private void searchNearby(String keyword, int page) {
        isLoading = true;

        try {
            // 设置搜索参数
            PoiSearchV2.Query query = new PoiSearchV2.Query(keyword, "餐饮服务", "");
            query.setPageSize(10);
            query.setPageNum(page - 1); // 高德地图API的页码从0开始
            query.getShowFields().setValue(PoiSearchV2.ShowFields.ALL);

            // 初始化POI搜索
            poiSearch = new PoiSearchV2(this, query);
            poiSearch.setOnPoiSearchListener(new PoiSearchV2.OnPoiSearchListener() {
                @Override
                public void onPoiSearched(PoiResultV2 poiResultV2, int i) {
                    isLoading = false;

                    if (i == AMapException.CODE_AMAP_SUCCESS && poiResultV2 != null) {
                        List<PoiItemV2> newPoiItems = poiResultV2.getPois();
                        // 过滤有图片的POI
                        List<PoiItemV2> filteredItems = new ArrayList<>();
                        for (PoiItemV2 item : newPoiItems) {
                            if (item.getPhotos() != null && !item.getPhotos().isEmpty()) {
                                filteredItems.add(item);
                            }
                        }

                        // 第一页：清空原有数据；非第一页：追加数据
                        if (currentPage == 1) {
                            poiItems.clear();
                        }
                        poiItems.addAll(filteredItems);

                        // 更新列表显示状态
                        if (poiItems.size() > 0) {
                            binding.myRecyclerview.setVisibility(VISIBLE);
                            binding.ivEm.setVisibility(GONE);
                        } else {
                            binding.myRecyclerview.setVisibility(GONE);
                            binding.ivEm.setVisibility(VISIBLE);
                        }

                        // 通知适配器更新
                        if (homeGoodsAdapter != null) {
                            homeGoodsAdapter.notifyDataSetChanged();
                        }

                        // 判断是否有更多数据
                        hasMoreData = !filteredItems.isEmpty();

                        // 无更多数据时提示
                        if (!hasMoreData && currentPage > 1) {
                            Toast.makeText(HomeGoodsListActivity.this, "已加载全部数据", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        // 搜索失败
                        Toast.makeText(HomeGoodsListActivity.this, "搜索失败: " + i, Toast.LENGTH_SHORT).show();
                        hasMoreData = false;
                    }
                }

                @Override
                public void onPoiItemSearched(PoiItemV2 poiItemV2, int i) {
                    // 不需要处理
                }
            });

            // 设置搜索范围
            poiSearch.setBound(new PoiSearchV2.SearchBound(currLocationPoint, SEARCH_RADIUS));
            // 执行搜索
            poiSearch.searchPOIAsyn();
        } catch (AMapException e) {
            isLoading = false;
            Log.e("HomeGoodsListActivity", "Search error: " + e.getMessage());
            Toast.makeText(this, "搜索错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 初始化View（添加分页滑动监听）
     */
    private void initView() {
        ImmersionBar.with(this)
                .statusBarDarkFont(true)
                .init();
        binding.imageBack.setOnClickListener(v -> finish());

        // 初始化POI列表适配器
        homeGoodsAdapter = new PoiListAdapter(this, poiItems, currLocation, new PoiListAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(int position, PoiItemV2 poi) {
                String item = GsonUtils.toJson(poi);
                Intent intent = new Intent(HomeGoodsListActivity.this, StoreDetailsActivity.class);
                intent.putExtra("item", item);
                intent.putExtra("currentLocation", currLocation);
                startActivity(intent);
            }

            @Override
            public void onPhoneClick(String phoneNumber) {
                // 可以在这里添加拨打电话的功能
            }
        }, 4);

        // RecyclerView配置
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, 2);
        binding.myRecyclerview.setLayoutManager(gridLayoutManager);
        binding.myRecyclerview.setAdapter(homeGoodsAdapter);

        binding.myRecyclerview.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                int space = dp2px(10);
                outRect.left = space / 2;
                outRect.right = space / 2;
                outRect.bottom = space;
            }
        });
    }
    private int dp2px(int dpValue) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dpValue,
                getResources().getDisplayMetrics()
        );
    }

    /**
     * 添加RecyclerView滑动监听（核心：判断是否滑到底部触发分页）
     */
    private void addRecyclerViewScrollListener() {
        binding.myRecyclerview.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                // 仅处理向上滑动（加载下一页）
                if (dy <= 0) return;

                GridLayoutManager layoutManager = (GridLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager == null) return;

                // 获取当前可见的最后一个item位置
                int lastVisibleItemPosition = layoutManager.findLastVisibleItemPosition();
                // 获取总item数
                int totalItemCount = layoutManager.getItemCount();

                // 触发条件：1.不在加载中 2.有更多数据 3.滑到最后一个item（或倒数第2个，提前加载）
                if (!isLoading && hasMoreData && lastVisibleItemPosition >= totalItemCount - 2) {
                    currentPage++; // 页码+1
                    initData(currentPage); // 加载下一页
                }
            }
        });
    }

    /**
     * 分页请求数据（重构为公共方法，接收页码参数）
     */
    private void initData(int page) {
        // 标记为加载中
        isLoading = true;

        // 使用高德地图POI搜索
        searchNearby(classname, page);
    }
}