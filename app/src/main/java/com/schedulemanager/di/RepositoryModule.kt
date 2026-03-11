package com.schedulemanager.di

import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.CategoryRepositoryImpl
import com.schedulemanager.data.repository.PreferencesRepository
import com.schedulemanager.data.repository.PreferencesRepositoryImpl
import com.schedulemanager.data.repository.ScheduleRepository
import com.schedulemanager.data.repository.ScheduleRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindScheduleRepository(
        scheduleRepositoryImpl: ScheduleRepositoryImpl
    ): ScheduleRepository
    
    @Binds
    @Singleton
    abstract fun bindCategoryRepository(
        categoryRepositoryImpl: CategoryRepositoryImpl
    ): CategoryRepository
    
    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(
        preferencesRepositoryImpl: PreferencesRepositoryImpl
    ): PreferencesRepository
}
