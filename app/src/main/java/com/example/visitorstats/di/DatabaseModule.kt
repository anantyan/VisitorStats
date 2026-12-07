package com.example.visitorstats.di

import android.content.Context
import androidx.room.Room
import com.example.visitorstats.data.local.VisitorStatsDatabase
import com.example.visitorstats.data.local.dao.VisitorStatDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideVisitorStatsDatabase(
        @ApplicationContext context: Context
    ): VisitorStatsDatabase {
        return Room.databaseBuilder(
            context,
            VisitorStatsDatabase::class.java,
            "visitor_stats.db"
        ).build()
    }

    @Provides
    fun provideVisitorStatDao(database: VisitorStatsDatabase): VisitorStatDao {
        return database.visitorStatDao()
    }
}
