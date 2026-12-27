package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.WorkingDayOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkingDayOverrideDao {
    @Query("SELECT * FROM working_day_overrides ORDER BY date ASC")
    fun getAllOverrides(): Flow<List<WorkingDayOverrideEntity>>

    @Query("SELECT * FROM working_day_overrides WHERE date = :date LIMIT 1")
    suspend fun getOverrideForDate(date: String): WorkingDayOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: WorkingDayOverrideEntity)

    @Delete
    suspend fun deleteOverride(override: WorkingDayOverrideEntity)

    @Query("DELETE FROM working_day_overrides WHERE date = :date")
    suspend fun deleteOverrideByDate(date: String)

    @Query("DELETE FROM working_day_overrides")
    suspend fun deleteAll()
}
