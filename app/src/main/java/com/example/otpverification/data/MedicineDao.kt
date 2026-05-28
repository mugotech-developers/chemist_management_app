package com.example.otpverification.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    suspend fun getAll(): List<MedicineEntity>

    @Query(
        "SELECT * FROM medicines " +
            "WHERE name LIKE '%' || :query || '%' " +
            "OR category LIKE '%' || :query || '%' " +
            "OR dosage LIKE '%' || :query || '%' " +
            "ORDER BY name ASC"
    )
    suspend fun search(query: String): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :medicineId")
    suspend fun getById(medicineId: Int): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medicine: MedicineEntity)

    @Delete
    suspend fun delete(medicine: MedicineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(medicines: List<MedicineEntity>)

    @Query("SELECT COUNT(*) FROM medicines")
    suspend fun count(): Int
}
