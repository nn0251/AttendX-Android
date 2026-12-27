package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.VacationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VacationDao {
    @Query("SELECT * FROM vacations ORDER BY startDate ASC, endDate ASC")
    fun getAllVacations(): Flow<List<VacationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVacation(vacation: VacationEntity): Long

    @Update
    suspend fun updateVacation(vacation: VacationEntity)

    @Delete
    suspend fun deleteVacation(vacation: VacationEntity)

    @Query("DELETE FROM vacations")
    suspend fun deleteAll()
}
