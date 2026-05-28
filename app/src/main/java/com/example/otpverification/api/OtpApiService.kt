package com.example.otpverification.api

import com.example.otpverification.model.OtpRequest
import com.example.otpverification.model.OtpResponse
import com.example.otpverification.model.VerifyOtpRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface OtpApiService {
    @POST("send-otp")
    suspend fun sendOtp(@Body request: OtpRequest): Response<OtpResponse>

    @POST("verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<OtpResponse>
}
