package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.SubjectStatusHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectStatusHistoryDao {
    @Query("SELECT * FROM subject_status_history ORDER BY effectiveDate ASC, createdAt ASC")
    fun getAllHistory(): Flow<List<SubjectStatusHistoryEntity>>

    @Query("SELECT * FROM subject_status_history WHERE subjectId = :subjectId ORDER BY effectiveDate ASC, createdAt ASC")
    fun getHistoryForSubject(subjectId: Long): Flow<List<SubjectStatusHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SubjectStatusHistoryEntity): Long

    @Delete
    suspend fun deleteEvent(event: SubjectStatusHistoryEntity)

    @Query("DELETE FROM subject_status_history")
    suspend fun deleteAll()
}
