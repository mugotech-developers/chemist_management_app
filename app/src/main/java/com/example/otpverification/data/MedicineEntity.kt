package com.example.otpverification.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val category: String,
    val dosage: String,
    val price: Double,
    val stock: Int,
    val description: String,
    val requiresPrescription: Boolean
)
