package com.example.otpverification.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_users")
data class AppUserEntity(
    @PrimaryKey
    val email: String,
    val roleLabel: String,
    val lastSeenAt: Long,
    val acceptedTerms: Boolean = false,
    val acceptedTermsAt: Long = 0L
)
