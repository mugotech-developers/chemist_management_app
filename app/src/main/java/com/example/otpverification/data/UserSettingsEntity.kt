package com.example.otpverification.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val pharmacyName: String = "Afya Bora Pharmacy",
    val attendantName: String = "Pharmacist on Duty",
    val branchLocation: String = "Nairobi, Kenya",
    val currency: String = "KES",
    val notificationsEnabled: Boolean = true
)
