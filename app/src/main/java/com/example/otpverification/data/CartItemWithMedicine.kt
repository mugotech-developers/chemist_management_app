package com.example.otpverification.data

import androidx.room.Embedded
import androidx.room.Relation

data class CartItemWithMedicine(
    @Embedded val cartItem: CartItemEntity,
    @Relation(parentColumn = "medicineId", entityColumn = "id")
    val medicine: MedicineEntity
) {
    val lineTotal: Double
        get() = cartItem.quantity * medicine.price
}
