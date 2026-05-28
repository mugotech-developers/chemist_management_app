package com.example.otpverification.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "otp_sessions")
data class OtpSessionEntity(
    @PrimaryKey
    val email: String,
    val code: String,
    val expiresAt: Long,
    val verified: Boolean
)
