package com.example.otpverification.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface OtpSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: OtpSessionEntity)

    @Query("SELECT * FROM otp_sessions WHERE email = :email")
    suspend fun getByEmail(email: String): OtpSessionEntity?
}
