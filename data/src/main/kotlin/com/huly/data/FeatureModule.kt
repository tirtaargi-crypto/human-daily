package com.huly.data

import com.huly.domain.AccountRepository
import com.huly.domain.GrowthRepository
import com.huly.domain.HealthRepository
import com.huly.domain.HealthSettingsRepository
import com.huly.domain.LearningRepository
import com.huly.domain.PomodoroRepository
import com.huly.domain.TaskRepository
import com.huly.domain.UpdateRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class FeatureModule {
    @Binds abstract fun tasks(impl: TaskRepositoryImpl): TaskRepository
    @Binds abstract fun learning(impl: LearningRepositoryImpl): LearningRepository
    @Binds abstract fun pomodoro(impl: PomodoroStore): PomodoroRepository
    @Binds abstract fun growth(impl: GrowthRepositoryImpl): GrowthRepository
    @Binds abstract fun health(impl: HealthRepositoryImpl): HealthRepository
    @Binds abstract fun healthSettings(impl: HealthSettingsStore): HealthSettingsRepository
    @Binds abstract fun accounts(impl: AccountRepositoryImpl): AccountRepository
    @Binds abstract fun updates(impl: UpdateRepositoryImpl): UpdateRepository
}
