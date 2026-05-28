package com.example.otpverification.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface CartDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cartItem: CartItemEntity)

    @Query("SELECT * FROM cart_items WHERE medicineId = :medicineId")
    suspend fun getByMedicineId(medicineId: Int): CartItemEntity?

    @Query("DELETE FROM cart_items WHERE medicineId = :medicineId")
    suspend fun deleteByMedicineId(medicineId: Int)

    @Query("DELETE FROM cart_items")
    suspend fun clearAll()

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items")
    suspend fun getCartCount(): Int

    @Transaction
    @Query("SELECT * FROM cart_items ORDER BY medicineId DESC")
    suspend fun getCartItems(): List<CartItemWithMedicine>
}
