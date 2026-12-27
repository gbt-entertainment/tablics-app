package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {

    @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, startTime ASC")
    fun getAllLessons(): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    fun getLessonsForDay(dayOfWeek: Int): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons ORDER BY dayOfWeek ASC, startTime ASC")
    fun getLessonsSync(): List<Lesson>

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    fun getLessonsForDaySync(dayOfWeek: Int): List<Lesson>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: Long): Lesson?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lesson: Lesson): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lessons: List<Lesson>)

    @Update
    suspend fun update(lesson: Lesson)

    @Delete
    suspend fun delete(lesson: Lesson)

    @Query("DELETE FROM lessons WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lessons")
    suspend fun deleteAll()

    @Query("UPDATE lessons SET isCompleted = 0 WHERE isCompleted = 1")
    suspend fun resetAllCompleted(): Int
}
