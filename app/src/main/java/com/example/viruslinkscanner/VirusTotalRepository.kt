package com.example.viruslinkscanner

import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Base64

// نتيجة الفحص التي ستُعرض في الواجهة
sealed class ScanResult {
    data class Safe(val stats: AnalysisStats) : ScanResult()       // أخضر
    data class Suspicious(val stats: AnalysisStats) : ScanResult() // أصفر
    data class Malicious(val stats: AnalysisStats) : ScanResult()  // أحمر
    data class Error(val message: String) : ScanResult()
}

class VirusTotalRepository {

    // ⚠️ ضع مفتاح VirusTotal API الخاص بك هنا (يُنصح بإخفائه عن طريق BuildConfig أو خادم وسيط)
    private val apiKey = "ضع_مفتاح_VirusTotal_API_هنا"

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    private val api: VirusTotalApi = Retrofit.Builder()
        .baseUrl("https://www.virustotal.com/api/v3/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(VirusTotalApi::class.java)

    suspend fun scanUrl(url: String): ScanResult {
        return try {
            // إرسال الرابط
            val submitResponse = api.submitUrl(apiKey, url)
            if (!submitResponse.isSuccessful || submitResponse.body() == null) {
                return ScanResult.Error("فشل إرسال الرابط. تحقق من مفتاح API أو اتصال الإنترنت.")
            }

            val analysisId = submitResponse.body()!!.data.id

            // الانتظار قليلاً ثم محاولة جلب النتيجة (مع عدة محاولات لأن الفحص قد يستغرق وقتاً)
            var attempts = 0
            while (attempts < 8) {
                delay(2500)
                val analysisResponse = api.getAnalysis(apiKey, analysisId)
                if (analysisResponse.isSuccessful && analysisResponse.body() != null) {
                    val attributes = analysisResponse.body()!!.data.attributes
                    if (attributes.status == "completed" && attributes.stats != null) {
                        return mapStatsToResult(attributes.stats)
                    }
                }
                attempts++
            }
            ScanResult.Error("استغرق الفحص وقتاً طويلاً، حاول مرة أخرى لاحقاً.")
        } catch (e: Exception) {
            ScanResult.Error("حدث خطأ: ${e.message}")
        }
    }

    private fun mapStatsToResult(stats: AnalysisStats): ScanResult {
        return when {
            stats.malicious > 0 -> ScanResult.Malicious(stats)
            stats.suspicious > 0 -> ScanResult.Suspicious(stats)
            else -> ScanResult.Safe(stats)
        }
    }
}
