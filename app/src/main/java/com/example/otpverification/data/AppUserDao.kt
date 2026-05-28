package com.example.otpverification.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AppUserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: AppUserEntity)

    @Query("SELECT * FROM app_users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): AppUserEntity?

    @Query("SELECT * FROM app_users ORDER BY lastSeenAt DESC")
    suspend fun getAll(): List<AppUserEntity>

    @Query("DELETE FROM app_users WHERE email = :email")
    suspend fun deleteByEmail(email: String)
}
