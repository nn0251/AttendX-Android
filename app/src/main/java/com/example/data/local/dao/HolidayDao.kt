package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.HolidayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY date ASC, name ASC")
    fun getAllHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE status = 'CONFIRMED' ORDER BY date ASC")
    fun getConfirmedHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE status = 'SUGGESTED' ORDER BY date ASC")
    fun getSuggestedHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE externalEventId = :externalEventId LIMIT 1")
    suspend fun findByExternalEventId(externalEventId: String): HolidayEntity?

    @Query("SELECT * FROM holidays WHERE date = :date AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByDateAndName(date: String, name: String): HolidayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(holiday: HolidayEntity): Long

    @Update
    suspend fun updateHoliday(holiday: HolidayEntity)

    @Delete
    suspend fun deleteHoliday(holiday: HolidayEntity)

    @Query("DELETE FROM holidays")
    suspend fun deleteAll()
}
