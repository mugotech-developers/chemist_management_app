package com.example.otpverification

import com.example.otpverification.model.OtpResponse
import com.example.otpverification.data.PharmacyRepository

class OtpRepository(
    private val pharmacyRepository: PharmacyRepository
) {

    suspend fun sendOtp(email: String): OtpResponse {
        val code = pharmacyRepository.generateDemoOtp(email)
        return OtpResponse(
            status = "success",
            message = "Your verification code is $code."
        )
    }

    suspend fun verifyOtp(email: String, otp: String): OtpResponse {
        val result = pharmacyRepository.verifyDemoOtp(email, otp)
        return OtpResponse(
            status = if (result.isValid) "success" else "failed",
            message = result.message
        )
    }
}
