package com.huly.data

import android.content.Context
import androidx.room.Room
import com.huly.domain.AudioDownloader
import com.huly.domain.FinanceRepository
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.QuranRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class IslamicModule {
    @Binds abstract fun quran(impl: QuranRepositoryImpl): QuranRepository
    @Binds abstract fun settings(impl: IslamicSettingsStore): IslamicSettingsRepository
    @Binds abstract fun downloader(impl: WorkAudioDownloader): AudioDownloader
    @Binds abstract fun finance(impl: FinanceRepositoryImpl): FinanceRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): HulyDatabase =
        Room.databaseBuilder(context, HulyDatabase::class.java, "huly.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()

    @Provides
    fun quranDao(database: HulyDatabase): QuranDao = database.quranDao()

    @Provides
    fun financeDao(database: HulyDatabase): FinanceDao = database.financeDao()

    @Provides
    fun healthDao(database: HulyDatabase): HealthDao = database.healthDao()

    @Provides
    fun backupDao(database: HulyDatabase): BackupDao = database.backupDao()

    @Provides
    fun taskDao(database: HulyDatabase): TaskDao = database.taskDao()

    @Provides
    fun learningDao(database: HulyDatabase): LearningDao = database.learningDao()

    @Provides
    fun growthDao(database: HulyDatabase): GrowthDao = database.growthDao()
}
