package com.xingkongweilai.txmap.ui.main.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.databinding.FragmentMineBinding
import com.xingkongweilai.txmap.ui.main.activity.AgreementActivity
import com.xingkongweilai.txmap.ui.main.activity.FeedbackActivity
import com.xingkongweilai.txmap.ui.main.base.BaseFragment


class MineFragment : BaseFragment(),View.OnClickListener {

    private lateinit var binding : FragmentMineBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
       binding = FragmentMineBinding.inflate(layoutInflater)

        initListen()
        return binding.root


    }

    fun initListen() {
        binding.rlVersionUpdate.setOnClickListener(this)
//        binding.tvClearCache.setOnClickListener(this)
        binding.rlPrivacyPolicy.setOnClickListener(this)
        binding.rlUserAgreement.setOnClickListener(this)
//        binding.tvAboutUs.setOnClickListener(this)
        binding.rlFeedback.setOnClickListener(this)
        binding.rlContactUs.setOnClickListener(this)
//        binding.tvPrivateZX.setOnClickListener(this)

    }

    override fun onClick(p0: View?) {

        if (p0 != null) {
            when (p0.id) {
                R.id.rlVersionUpdate -> Toast.makeText(context, "已是最新版本", Toast.LENGTH_SHORT).show()

//                R.id.tvClearCache -> clearAllCache(requireContext())

                R.id.rlPrivacyPolicy -> openPrivateZC()
                R.id.rlUserAgreement -> openUserXY()
//                R.id.tvAboutUs -> openAboutUs()
                R.id.rlFeedback -> openFeedback()
                R.id.rlContactUs -> openConnectUs()

            }
        }

    }

    private fun openFeedback() {

        startActivity(Intent(requireContext(), FeedbackActivity::class.java))
    }

//    private fun openAboutUs() {
//
//        val intent = Intent(activity, AboutUsActivity::class.java)
//        startActivity(intent)
//    }

    private fun openUserXY() {
        context?.let {
            AgreementActivity.startUserAgreement(requireContext())
        }
    }

    private fun openConnectUs() {
        Toast.makeText(requireContext(), getString(R.string.mine_contact_value), Toast.LENGTH_SHORT).show()
    }


    private fun openPrivateZC() {
        context?.let {
            AgreementActivity.startPrivacy(requireContext())
        }
    }


}