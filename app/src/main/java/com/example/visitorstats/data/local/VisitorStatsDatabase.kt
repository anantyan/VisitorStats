package com.example.visitorstats.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.visitorstats.data.local.dao.VisitorStatDao
import com.example.visitorstats.data.local.entity.SavedVisitorStatEntity

@Database(
    entities = [SavedVisitorStatEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VisitorStatsDatabase : RoomDatabase() {
    abstract fun visitorStatDao(): VisitorStatDao
}
