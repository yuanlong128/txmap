package com.xingkongweilai.txmap.ui.main.activity;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.xingkongweilai.txmap.R;
import com.xingkongweilai.txmap.ui.main.base.BaseActivity;


public class AgreementActivity extends BaseActivity {

    private static final String EXTRA_PAGE_TITLE = "extra_page_title";
    private static final String EXTRA_ASSET_PATH = "extra_asset_path";
    private static final String PRIVACY_ASSET_PATH = "agreements/privacy_policy.html";
    private static final String USER_AGREEMENT_ASSET_PATH = "agreements/user_agreement.html";

    private WebView webView;

    public static Intent createIntent(Context context, String pageTitle, String assetPath) {
        Intent intent = new Intent(context, AgreementActivity.class);
        intent.putExtra(EXTRA_PAGE_TITLE, pageTitle);
        intent.putExtra(EXTRA_ASSET_PATH, assetPath);
        return intent;
    }

    public static void startPrivacy(Context context) {
        context.startActivity(createIntent(
                context,
                context.getString(R.string.agreement_privacy_title),
                PRIVACY_ASSET_PATH
        ));
    }

    public static void startUserAgreement(Context context) {
        context.startActivity(createIntent(
                context,
                context.getString(R.string.agreement_user_title),
                USER_AGREEMENT_ASSET_PATH
        ));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agreement);
        initView();
        initWebView();
    }

    private void initView() {
        View topBar = findViewById(R.id.ll_agreement_top);
        ImageView backView = findViewById(R.id.iv_agreement_back);
        TextView titleView = findViewById(R.id.tv_agreement_title);

        applyStatusBarInsets(topBar);
        titleView.setText(getIntent().getStringExtra(EXTRA_PAGE_TITLE));
        backView.setOnClickListener(v -> finish());
    }

    private void initWebView() {
        webView = findViewById(R.id.wv_agreement);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setDomStorageEnabled(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(true);
        settings.setTextZoom(100);
        settings.setDefaultTextEncodingName("utf-8");

        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    return true;
                }
                return false;
            }
        });

        String assetPath = getIntent().getStringExtra(EXTRA_ASSET_PATH);
        if (assetPath == null || assetPath.trim().isEmpty()) {
            assetPath = PRIVACY_ASSET_PATH;
        }
        webView.loadUrl("file:///android_asset/" + assetPath);
    }

//    @Override
//    protected boolean shouldShowAd() {
//        return false;
//    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebViewClient(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
