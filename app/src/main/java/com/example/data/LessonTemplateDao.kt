package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonTemplateDao {

    @Query("SELECT * FROM lesson_templates ORDER BY subject ASC")
    fun getAllTemplates(): Flow<List<LessonTemplate>>

    @Query("SELECT * FROM lesson_templates ORDER BY subject ASC")
    suspend fun getAllTemplatesSync(): List<LessonTemplate>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: LessonTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<LessonTemplate>)

    @Update
    suspend fun updateTemplate(template: LessonTemplate)

    @Delete
    suspend fun deleteTemplate(template: LessonTemplate)

    @Query("DELETE FROM lesson_templates")
    suspend fun clearAllTemplates()
}
