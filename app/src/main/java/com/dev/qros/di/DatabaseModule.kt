package com.dev.qros.di

import android.content.Context
import androidx.room.Room
import com.dev.qros.roomdb.AppDatabase
import com.dev.qros.roomdb.MIGRATION_1_2
import com.dev.qros.roomdb.MIGRATION_2_3
import com.dev.qros.roomdb.ScanHistoryDao
import com.dev.qros.roomdb.UrlDataDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.jvm.java

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesRoomDatabase(@ApplicationContext appContext: Context): AppDatabase {
        return Room.databaseBuilder(
            appContext,
            AppDatabase::class.java, "qros_db"
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
    }

    @Provides
    fun providesDaoObject(db: AppDatabase): UrlDataDao {
        return db.urlDataDao()
    }

    @Provides
    fun providesScanHistoryDao(db: AppDatabase): ScanHistoryDao {
        return db.scanHistoryDao()
    }
}