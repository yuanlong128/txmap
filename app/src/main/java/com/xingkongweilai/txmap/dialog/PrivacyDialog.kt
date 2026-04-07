package com.xingkongweilai.txmap.dialog

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.widget.TextView
import androidx.annotation.NonNull
import com.xingkongweilai.txmap.R

/**
 * 隐私协议弹窗封装
 */
class PrivacyDialog(private val context: Context) {

    private lateinit var dialog: AlertDialog
    private var listener: OnPrivacyListener? = null

    interface OnPrivacyListener {
        fun onAgree()
        fun onDisagree()
        fun onPrivacyClick()
        fun onUserAgreementClick()
    }

    fun setOnPrivacyListener(listener: OnPrivacyListener?) {
        this.listener = listener
    }

    private fun initDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_privacy, null)
        dialog = AlertDialog.Builder(context)
            .setView(view)
            .setCancelable(false)
            .create()

        val tvContent = view.findViewById<TextView>(R.id.tv_privacy_content)
        val tvDisagree = view.findViewById<TextView>(R.id.tv_disagree)
        val tvAgree = view.findViewById<TextView>(R.id.tv_agree)

        // 设置富文本点击
        val content = context.getString(R.string.privacy_dialog_content)
        val spannableString = SpannableString(content)

        // 隐私政策点击
        val privacyStart = content.indexOf("《隐私政策》")
        if (privacyStart != -1) {
            spannableString.setSpan(object : ClickableSpan() {
                override fun onClick(@NonNull widget: View) {
                    listener?.onPrivacyClick()
                }

                override fun updateDrawState(@NonNull ds: TextPaint) {
                    ds.isUnderlineText = false
                }
            }, privacyStart, privacyStart + 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            spannableString.setSpan(
                ForegroundColorSpan(Color.parseColor("#2B77FF")),
                privacyStart,
                privacyStart + 6,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        // 用户协议点击
        val protocolStart = content.indexOf("《用户协议》")
        if (protocolStart != -1) {
            spannableString.setSpan(object : ClickableSpan() {
                override fun onClick(@NonNull widget: View) {
                    listener?.onUserAgreementClick()
                }

                override fun updateDrawState(@NonNull ds: TextPaint) {
                    ds.isUnderlineText = false
                }
            }, protocolStart, protocolStart + 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            spannableString.setSpan(
                ForegroundColorSpan(Color.parseColor("#2B77FF")),
                protocolStart,
                protocolStart + 6,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        tvContent.text = spannableString
        tvContent.movementMethod = LinkMovementMethod.getInstance()

        tvDisagree.setOnClickListener {
            listener?.onDisagree()
        }

        tvAgree.setOnClickListener {
            listener?.onAgree()
        }
    }

    fun show() {
        if (!this::dialog.isInitialized) return
        if (dialog.isShowing) return

        dialog.show()
        val window: Window? = dialog.window
        window?.let {
            it.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val lp = it.attributes
            lp.width = (context.resources.displayMetrics.widthPixels * 0.85).toInt()
            it.attributes = lp
        }
    }

    fun dismiss() {
        if (this::dialog.isInitialized && dialog.isShowing) {
            dialog.dismiss()
        }
    }

    init {
        initDialog()
    }
}