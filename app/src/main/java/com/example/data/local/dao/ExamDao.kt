package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ExamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Query("SELECT * FROM examinations ORDER BY date ASC, startTime ASC")
    fun getAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM examinations WHERE subjectId = :subjectId ORDER BY date ASC, startTime ASC")
    fun getExamsForSubject(subjectId: Long): Flow<List<ExamEntity>>

    @Query("SELECT * FROM examinations WHERE date = :date ORDER BY startTime ASC")
    fun getExamsForDate(date: String): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Delete
    suspend fun deleteExam(exam: ExamEntity)

    @Query("DELETE FROM examinations")
    suspend fun deleteAll()
}
