package com.example.viruslinkscanner

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.viruslinkscanner.databinding.ActivityMainBinding
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val repository = VirusTotalRepository()
    private lateinit var billingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // تهيئة AdMob
        MobileAds.initialize(this) {}

        // تهيئة نظام الشراء (Pro)
        billingManager = BillingManager(this) { isPro ->
            runOnUiThread { updateAdVisibility(isPro) }
        }

        // زر الفحص
        binding.btnScan.setOnClickListener {
            val url = binding.editUrl.text.toString().trim()
            if (url.isEmpty()) {
                showResult(getString(R.string.enter_valid_url), Color.parseColor("#E53935"))
                return@setOnClickListener
            }
            performScan(url)
        }

        // زر ترقية إلى Pro
        binding.btnUpgrade.setOnClickListener {
            billingManager.launchPurchaseFlow(this)
        }

        updateAdVisibility(billingManager.isPro)
    }

    private fun performScan(url: String) {
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.resultCard.visibility = android.view.View.GONE

        lifecycleScope.launch {
            val result = repository.scanUrl(url)
            binding.progressBar.visibility = android.view.View.GONE

            when (result) {
                is ScanResult.Safe -> showResult(
                    getString(R.string.result_safe),
                    Color.parseColor("#43A047") // أخضر
                )
                is ScanResult.Suspicious -> showResult(
                    getString(R.string.result_suspicious),
                    Color.parseColor("#FDD835") // أصفر
                )
                is ScanResult.Malicious -> showResult(
                    getString(R.string.result_malicious),
                    Color.parseColor("#E53935") // أحمر
                )
                is ScanResult.Error -> showResult(
                    result.message,
                    Color.parseColor("#757575") // رمادي للأخطاء
                )
            }
        }
    }

    private fun showResult(message: String, color: Int) {
        binding.resultCard.visibility = android.view.View.VISIBLE
        binding.resultCard.setCardBackgroundColor(color)
        binding.textResult.text = message
    }

    private fun updateAdVisibility(isPro: Boolean) {
        if (isPro) {
            binding.adView.visibility = android.view.View.GONE
        } else {
            binding.adView.visibility = android.view.View.VISIBLE
            binding.adView.loadAd(AdRequest.Builder().build())
        }
        binding.btnUpgrade.visibility = if (isPro) android.view.View.GONE else android.view.View.VISIBLE
    }
}
