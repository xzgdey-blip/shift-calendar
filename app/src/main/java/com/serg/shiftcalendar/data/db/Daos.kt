package com.serg.shiftcalendar.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftTypeDao {
    @Query("SELECT * FROM shift_types ORDER BY id")
    fun getAll(): Flow<List<ShiftTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: ShiftTypeEntity): Long

    @Update
    suspend fun update(e: ShiftTypeEntity)

    @Delete
    suspend fun delete(e: ShiftTypeEntity)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY id")
    fun getAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: Long): ScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: ScheduleEntity): Long

    @Update
    suspend fun update(e: ScheduleEntity)

    @Delete
    suspend fun delete(e: ScheduleEntity)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun getAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: Long): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: ProfileEntity): Long

    @Update
    suspend fun update(e: ProfileEntity)

    @Delete
    suspend fun delete(e: ProfileEntity)
}
