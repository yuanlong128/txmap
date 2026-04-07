package com.xingkongweilai.txmap.ui.main.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.amap.api.maps.AMapUtils;
import com.amap.api.maps.model.LatLng;
import com.amap.api.services.core.LatLonPoint;
import com.amap.api.services.core.PoiItemV2;
import com.blankj.utilcode.util.GsonUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.gyf.immersionbar.ImmersionBar;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.xingkongweilai.txmap.R;
import com.xingkongweilai.txmap.databinding.ActivityStoreDetailsBinding;
import com.xingkongweilai.txmap.utils.MmkvUtils;

public class StoreDetailsActivity extends AppCompatActivity {
    private static final String TAG = "StoreDetailsActivity";
    private ActivityStoreDetailsBinding binding;
    private PoiItemV2 mPoi;
    private LatLng mCurrentLocation; // 起点：当前定位坐标
    private LatLng mEndLocation; // 终点：POI商家坐标

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStoreDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ImmersionBar.with(this)
                .statusBarDarkFont(true)
                .init();
        receiveDataFromPreviousPage(); // 接收数据
        if (mPoi != null) {
            initDetailUI();
            initEndLocation(); // 初始化终点坐标（商家位置）
        } else {
            Toast.makeText(this, "数据加载失败", Toast.LENGTH_SHORT).show();
            finish();
        }

        // 导航图标点击事件（修复：使用初始化后的 mEndLocation 作为终点）
        binding.imageDh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mEndLocation == null) {
                    Toast.makeText(StoreDetailsActivity.this, "无法获取商家位置", Toast.LENGTH_SHORT).show();
                    return;
                }
                showBottomSheetDialog(mEndLocation); // 传入商家坐标作为终点
            }
        });

        binding.imageBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
//        ShowAdCommon.INSTANCE.showInteractionAd(this,"detailOpenInsert");
    }

    /**
     * 初始化终点坐标（商家位置）：从POI数据中提取经纬度
     */
    private void initEndLocation() {
        if (mPoi == null || mPoi.getLatLonPoint() == null) {
            Log.e(TAG, "初始化终点坐标失败：POI或经纬度为空");
            return;
        }
        LatLonPoint poiLatLon = mPoi.getLatLonPoint();
        mEndLocation = new LatLng(poiLatLon.getLatitude(), poiLatLon.getLongitude());
        Log.d(TAG, "商家坐标：" + mEndLocation.latitude + "," + mEndLocation.longitude);
    }

    /**
     * 显示导航选择弹窗（修复：用 mCurrentLocation 作为起点，替换未定义的 latLonPoint）
     */
    private void showBottomSheetDialog(LatLng endPoint) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.map_bottom_menu, null);
        bottomSheetDialog.setContentView(view);

        // 高德地图导航
        view.findViewById(R.id.tv_amap).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomSheetDialog.dismiss();
                // 起点判空（当前定位）
                if (mCurrentLocation == null) {
                    Toast.makeText(StoreDetailsActivity.this, "无法获取当前位置", Toast.LENGTH_SHORT).show();
                    return;
                }
                openNavigationApp("amap", mCurrentLocation, endPoint);
            }
        });

        // 百度地图导航
        view.findViewById(R.id.tv_baidumap).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bottomSheetDialog.dismiss();
                // 起点判空（当前定位）
                if (mCurrentLocation == null) {
                    Toast.makeText(StoreDetailsActivity.this, "无法获取当前位置", Toast.LENGTH_SHORT).show();
                    return;
                }
                openNavigationApp("baidu", mCurrentLocation, endPoint);
            }
        });

        bottomSheetDialog.show();
    }

    /**
     * 启动导航 App（优化：添加坐标日志，方便调试）
     * @param appType 地图类型："amap"（高德）、"baidu"（百度）
     * @param startPoint 起点坐标（当前定位）
     * @param endPoint 终点坐标（商家位置）
     */
    private void openNavigationApp(String appType, LatLng startPoint, LatLng endPoint) {
        Intent intent = new Intent();
        try {
            Log.d(TAG, "导航参数：起点=" + startPoint.latitude + "," + startPoint.longitude +
                    "，终点=" + endPoint.latitude + "," + endPoint.longitude);

            if ("amap".equals(appType)) {
                // 高德地图导航（GCJ02坐标，与高德定位一致）
                intent.setAction("android.intent.action.VIEW");
                intent.addCategory("android.intent.category.DEFAULT");
                intent.setData(Uri.parse(String.format(
                        "amapuri://route/plan/?dlat=%f&dlon=%f&dname=%s&slat=%f&slon=%f&sname=我的位置&dev=0&t=0",
                        endPoint.latitude, endPoint.longitude,
                        mPoi.getTitle() != null ? mPoi.getTitle() : "目的地", // 目的地名称（商家名）
                        startPoint.latitude, startPoint.longitude
                )));
            } else if ("baidu".equals(appType)) {
                // 百度地图导航（GCJ02坐标转BD09，避免偏差）
                LatLng bdStart = gcj02ToBd09(startPoint.latitude, startPoint.longitude);
                LatLng bdEnd = gcj02ToBd09(endPoint.latitude, endPoint.longitude);
                intent.setData(Uri.parse(String.format(
                        "baidumap://map/direction?origin=latlng:%f,%f|name:我的位置&destination=latlng:%f,%f|name:%s&mode=driving&coord_type=bd09ll",
                        bdStart.latitude, bdStart.longitude,
                        bdEnd.latitude, bdEnd.longitude,
                        mPoi.getTitle() != null ? mPoi.getTitle() : "目的地" // 目的地名称（商家名）
                )));
            }
            startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "启动" + ("amap".equals(appType) ? "高德" : "百度") + "地图失败", e);
            Toast.makeText(this, "未安装" + ("amap".equals(appType) ? "高德地图" : "百度地图"), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 补充：GCJ02坐标转BD09坐标（解决百度地图导航偏差问题）
     * 高德定位/POI返回GCJ02坐标，百度地图需BD09坐标
     */
    private LatLng gcj02ToBd09(double lat, double lon) {
        double x = lon, y = lat;
        double z = Math.sqrt(x * x + y * y) + 0.00002 * Math.sin(y * Math.PI * 3000.0 / 180.0);
        double theta = Math.atan2(y, x) + 0.000003 * Math.cos(x * Math.PI * 3000.0 / 180.0);
        double bdLon = z * Math.cos(theta) + 0.0065;
        double bdLat = z * Math.sin(theta) + 0.006;
        return new LatLng(bdLat, bdLon);
    }

    /**
     * 接收数据（重点：添加日志排查接收问题）
     */
    private void receiveDataFromPreviousPage() {
        String item = getIntent().getStringExtra("item");
        mPoi = GsonUtils.fromJson(item, PoiItemV2.class);
        // 2. 空值兜底（避免 mPoi 为 null 导致后续崩溃）
        if (mPoi == null) {
            Log.e(TAG, "接收 POI 对象失败，可能是混淆或传递异常");
            Toast.makeText(this, "数据加载失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        String curLocation = MmkvUtils.INSTANCE.getString("locationLatLng", "");
        mCurrentLocation = GsonUtils.fromJson(curLocation, LatLng.class);
        // 关键日志：打印接收结果
        Log.d(TAG, "接收 POI：" + mPoi.getTitle());
        Log.d(TAG, "接收当前定位：" + (mCurrentLocation != null ? mCurrentLocation.latitude + "," + mCurrentLocation.longitude : "null"));

        if (mCurrentLocation == null) {
            Log.w(TAG, "详情页未接收到定位数据！");
            Toast.makeText(this, "无法获取距离信息", Toast.LENGTH_SHORT).show();
        }
    }

    private void initDetailUI() {
        try {
            // 封面图（已修复圆角问题）
            if (mPoi.getPhotos() != null && !mPoi.getPhotos().isEmpty()) {
                String photoUrl = mPoi.getPhotos().get(0).getUrl();
                Glide.with(this)
                        .load(photoUrl)
                        .centerCrop()
                        .apply(new RequestOptions()
                                .transform(new RoundedCorners(8)) // 合法圆角
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .placeholder(R.mipmap.cxcgl_img31)
                                .error(R.mipmap.cxcgl_img31)
                        )
                        .into(binding.image1);
            } else {
                Glide.with(this)
                        .load(R.mipmap.cxcgl_img31)
                        .transform(new RoundedCorners(30))
                        .into(binding.image1);
            }

            // 名称、地址、评分、营业时间（保持不变）
            binding.textName.setText(mPoi.getTitle() != null ? mPoi.getTitle() : "未知名称");
            String city = mPoi.getCityName() != null ? mPoi.getCityName() : "";
            String adName = mPoi.getAdName() != null ? mPoi.getAdName() : "";
            String snippet = mPoi.getSnippet() != null ? mPoi.getSnippet() : "";
            String address = (city + adName + snippet).trim();
            binding.textContent.setText(address.isEmpty() ? "未知地址" : address);

            Float score = PoiDataExtractor.getScore(mPoi);
//            binding.textPf.setText(score != null ? score.toString() : "暂无评分");

            // 控制img_good的显示/隐藏：评分大于4.1显示，否则隐藏
            if (score != null && score > 4.1) {
                binding.imgGood.setVisibility(View.VISIBLE);
            } else {
                binding.imgGood.setVisibility(View.INVISIBLE);
            }

            String openTime = PoiDataExtractor.getOpenTime(mPoi);
            binding.textTime.setText(openTime != null && !openTime.isEmpty()
                    ? "营业时间：" + openTime
                    : "营业时间：未知");

            // 电话（保持不变）
//            String phoneNumber = PoiDataExtractor.getPhoneNumber(mPoi);
//            if (phoneNumber.isEmpty()) {
//                binding.linePhone.setVisibility(View.GONE);
//            } else {
//                binding.linePhone.setVisibility(View.VISIBLE);
//                binding.linePhone.setTag(phoneNumber);
//               // binding.linePhone.setOnClickListener(v -> dialPhone(phoneNumber));
//                binding.linePhone.setOnClickListener(new View.OnClickListener() {
//                    @Override
//                    public void onClick(View view) {
//                        ShowPhoneDialogFragment dialogFragment = ShowPhoneDialogFragment.Companion.newInstance(phoneNumber);
//                        dialogFragment.setOnClickListener(new ShowPhoneDialogFragment.OnClickListener() {
//                            @Override
//                            public void onClick(@NotNull String phone) {
//                                dialPhone(phone);
//                            }
//                        });
//                        FragmentManager fragmentManager = getSupportFragmentManager();
//                        dialogFragment.show(fragmentManager, "ShowPhoneDialog"); // tag可自定义
//                    }
//                });
//            }

            // 4. 距离（优化计算逻辑，添加日志）
            String distanceStr = calculateDistance();
            binding.textJl.setText(  distanceStr);

        } catch (Exception e) {
            Log.e(TAG, "初始化详情UI失败", e);
            // 异常兜底
            binding.textName.setText("未知名称");
            binding.textContent.setText("未知地址");
            binding.textJl.setText("未知");
//            binding.textPf.setText("暂无评分");
            binding.textTime.setText("营业时间：未知");
//            binding.linePhone.setVisibility(View.GONE);
        }
    }

    /**
     * 优化距离计算：添加详细日志，定位失败原因
     */
    private String calculateDistance() {
        // 第一步：判断定位是否为null
        if (mCurrentLocation == null) {
            Log.e(TAG, "距离计算失败：mCurrentLocation为null（未接收到定位）");
            return "未知距离";
        }

        // 第二步：判断POI经纬度是否有效
        double poiLat = mPoi.getLatLonPoint().getLatitude();
        double poiLng = mPoi.getLatLonPoint().getLongitude();
        if (poiLat < -90 || poiLat > 90 || poiLng < -180 || poiLng > 180) {
            Log.e(TAG, "距离计算失败：POI经纬度无效，lat=" + poiLat + ", lng=" + poiLng);
            return "未知距离";
        }

        try {
            // 第三步：计算距离（高德工具类）
            LatLng poiLatLng = new LatLng(poiLat, poiLng);
            double distance = AMapUtils.calculateLineDistance(mCurrentLocation, poiLatLng);
            Log.d(TAG, "距离计算成功：" + distance + "米");

            // 格式转换
            if (distance > 1000) {
                return String.format("%.1fkm", distance / 1000.0);
            } else {
                return (int) distance + "m";
            }
        } catch (Exception e) {
            Log.e(TAG, "距离计算异常", e);
            return "未知距离";
        }
    }

    // 拨号功能（保持不变）
    private void dialPhone(String phoneNumber) {
        Intent dialIntent = new Intent(Intent.ACTION_DIAL);
        dialIntent.setData(Uri.parse("tel:" + phoneNumber));
        if (dialIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(dialIntent);
        } else {
            Toast.makeText(this, "未找到拨号应用", Toast.LENGTH_SHORT).show();
        }
    }

    // PoiDataExtractor工具类（保持不变）
    private static class PoiDataExtractor {
        public static Float getScore(PoiItemV2 poi) {
            try {
                if (poi.getBusiness() == null) return null;
                String scoreStr = poi.getBusiness().getmRating();
                if (scoreStr == null) return null;
                scoreStr = scoreStr.trim();
                if (scoreStr.isEmpty() || "0".equals(scoreStr) || "暂无".equalsIgnoreCase(scoreStr)) {
                    return null;
                }
                return Float.parseFloat(scoreStr);
            } catch (Exception e) {
                Log.e(TAG, "获取评分失败", e);
                return null;
            }
        }

        public static String getOpenTime(PoiItemV2 poi) {
            try {
                if (poi.getBusiness() == null) return null;
                String openTime = poi.getBusiness().getOpentimeToday();
                if (openTime != null) openTime = openTime.trim();
                if (openTime == null || openTime.isEmpty()) {
                    openTime = poi.getBusiness().getOpentimeWeek();
                    if (openTime != null) openTime = openTime.trim();
                }
                return openTime;
            } catch (Exception e) {
                Log.w(TAG, "获取营业时间失败", e);
                return null;
            }
        }

        public static String getPhoneNumber(PoiItemV2 poi) {
            try {
                if (poi.getBusiness() != null) {
                    String officialTel = poi.getBusiness().getTel();
                    if (officialTel != null && !officialTel.trim().isEmpty()) {
                        return officialTel.trim();
                    }
                }
                String snippet = poi.getSnippet() != null ? poi.getSnippet() : "";
                return extractPhoneFromSnippet(snippet);
            } catch (Exception e) {
                Log.w(TAG, "获取电话失败", e);
                String snippet = poi.getSnippet() != null ? poi.getSnippet() : "";
                return extractPhoneFromSnippet(snippet);
            }
        }

        private static String extractPhoneFromSnippet(String snippet) {
            if (snippet.isEmpty()) return "";
            Pattern phonePattern = Pattern.compile("(1[3-9]\\d{9})|(0\\d{2,3}[-\\s]?\\d{7,8})");
            Matcher matcher = phonePattern.matcher(snippet);
            return matcher.find() ? matcher.group() : "";
        }
    }
}