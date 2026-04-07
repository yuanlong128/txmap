package com.xingkongweilai.txmap.ui.main.activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.xingkongweilai.txmap.R;
import com.xingkongweilai.txmap.ui.main.base.BaseActivity;


public class FeedbackActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        initView();
    }

    private void initView() {
        View llFeedbackTop = findViewById(R.id.ll_feedback_top);
        ImageView ivFeedbackBack = findViewById(R.id.iv_feedback_back);

        applyStatusBarInsets(llFeedbackTop);
        ivFeedbackBack.setOnClickListener(v -> finish());

        TextView tvFeedbackNext = findViewById(R.id.tv_feedback_next);
        tvFeedbackNext.setOnClickListener(v->{
            String content = ((EditText)findViewById(R.id.et_feedback_content)).getText().toString();
            String phone = ((EditText)findViewById(R.id.et_feedback_phone)).getText().toString();
            if (TextUtils.isEmpty(content)){
                Toast.makeText(this, "请输入您的建议或意见", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(phone)){
                Toast.makeText(this, "请输入您的手机号", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "反馈成功!", Toast.LENGTH_SHORT).show();


        });

    }

//    @Override
//    protected boolean shouldShowAd() {
//        return false;
//    }
}
