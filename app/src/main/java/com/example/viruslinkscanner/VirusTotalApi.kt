package com.example.viruslinkscanner

import retrofit2.Response
import retrofit2.http.*

// ===== نماذج البيانات (Data Models) =====

data class SubmitUrlResponse(
    val data: SubmitData
)

data class SubmitData(
    val id: String,
    val type: String
)

data class AnalysisResponse(
    val data: AnalysisData
)

data class AnalysisData(
    val id: String,
    val attributes: AnalysisAttributes
)

data class AnalysisAttributes(
    val status: String, // "queued" أو "completed"
    val stats: AnalysisStats?
)

data class AnalysisStats(
    val malicious: Int = 0,
    val suspicious: Int = 0,
    val harmless: Int = 0,
    val undetected: Int = 0,
    val timeout: Int = 0
)

// ===== واجهة Retrofit =====

interface VirusTotalApi {

    // الخطوة 1: إرسال الرابط للفحص
    @FormUrlEncoded
    @POST("urls")
    suspend fun submitUrl(
        @Header("x-apikey") apiKey: String,
        @Field("url") url: String
    ): Response<SubmitUrlResponse>

    // الخطوة 2: جلب نتيجة التحليل باستخدام المعرف (id)
    @GET("analyses/{id}")
    suspend fun getAnalysis(
        @Header("x-apikey") apiKey: String,
        @Path("id") id: String
    ): Response<AnalysisResponse>
}
