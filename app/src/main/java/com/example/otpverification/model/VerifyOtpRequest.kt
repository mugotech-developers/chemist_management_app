package com.example.otpverification.model

data class VerifyOtpRequest(
    val email: String,
    val otp: String
)
