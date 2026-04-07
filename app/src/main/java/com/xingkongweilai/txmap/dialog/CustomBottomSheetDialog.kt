package com.xingkongweilai.txmap.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import com.xingkongweilai.txmap.R
import com.google.android.material.bottomsheet.BottomSheetDialog

class CustomBottomSheetDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireContext(), R.style.BottomSheetDialogStyle)

        // 设置你的布局
        val view = layoutInflater.inflate(R.layout.bottom_sheet_layout, null)
        dialog.setContentView(view)

        // 🔥 核心：设置最大高度（自定义，绝不顶屏）
        val displayMetrics = resources.displayMetrics
        val maxHeight = (displayMetrics.heightPixels * 0.65).toInt() // 65% 高度
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            maxHeight
        )

        return dialog
    }
}