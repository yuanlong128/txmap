package com.xingkongweilai.txmap.ui.main.base;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.gromoreads.GroMoreAdEvent;
import com.example.gromoreads.GroMoreFullScreenListener;
import com.example.gromoreads.GroMoreSdk;

/**
 * 基础 Activity 类，统一处理沉浸式布局
 */
public abstract class BaseActivity extends AppCompatActivity {

    private GroMoreSdk.AdHandle fullScreenAdHandle;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 开启沉浸式布局
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // 设置默认的状态栏和导航栏图标颜色（深色）
        setSystemBarLightMode(true);

        showAd();
    }

    /**
     * 为指定的 View 应用状态栏高度边距，防止内容被状态栏遮挡
     * @param targetView 需要避让状态栏的 View（通常是顶部的 Toolbar 或 TitleBar）
     */
    protected void applyStatusBarInsets(View targetView) {
        if (targetView == null) return;
        ViewCompat.setOnApplyWindowInsetsListener(targetView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            mlp.topMargin = insets.top;
            v.setLayoutParams(mlp);
            return windowInsets;
        });
    }

    protected void startActivity(Class<?> cls) {
        startActivity(new Intent(this, cls));
    }

    protected void startActivity(Class<?> cls, Bundle bundle) {
        Intent intent = new Intent(this, cls);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        startActivity(intent);
    }

    protected void setSystemBarLightMode(boolean isLight) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(isLight);
            controller.setAppearanceLightNavigationBars(isLight);
        }
    }

    private void showAd(){
        if (!shouldShowAd()){
            return;
        }
        fullScreenAdHandle = GroMoreSdk.showFullScreenAd(this,new GroMoreFullScreenListener(){
            public void onShown() {

            }

            @Override
            public void onClosed() {
                destroyFullScreenAdOnly();
            }

            @Override
            public void onSkippedVideo() {
                destroyFullScreenAdOnly();
            }

            @Override
            public void onError(int code, String message) {
                destroyFullScreenAdOnly();
            }

            @Override
            public void onStatusChanged(GroMoreAdEvent event) {

            }
        });

    }

    protected boolean shouldShowAd(){
        return true;
    }

    private void destroyFullScreenAdOnly() {
        if (fullScreenAdHandle != null) {
            fullScreenAdHandle.destroy();
            fullScreenAdHandle = null;
        }
    }

}
