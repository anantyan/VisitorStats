package com.example.visitorstats.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.visitorstats.data.local.entity.SavedVisitorStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitorStatDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: SavedVisitorStatEntity): Long

    @Query("SELECT id FROM saved_visitor_stats")
    fun observeSavedIds(): Flow<List<Int>>

    @Query("SELECT * FROM saved_visitor_stats ORDER BY saved_at DESC")
    suspend fun getAllSaved(): List<SavedVisitorStatEntity>

    @Query("SELECT COUNT(*) FROM saved_visitor_stats")
    suspend fun countSaved(): Int

    @Query("DELETE FROM saved_visitor_stats")
    suspend fun deleteAll()
}
