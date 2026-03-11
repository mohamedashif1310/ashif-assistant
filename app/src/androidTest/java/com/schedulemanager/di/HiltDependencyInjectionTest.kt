package com.schedulemanager.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.schedulemanager.data.local.database.AppDatabase
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.PreferencesRepository
import com.schedulemanager.data.repository.ScheduleRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Instrumented test to verify Hilt dependency injection is properly configured.
 * Tests that all core dependencies can be injected successfully.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HiltDependencyInjectionTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var appDatabase: AppDatabase

    @Inject
    lateinit var scheduleRepository: ScheduleRepository

    @Inject
    lateinit var categoryRepository: CategoryRepository

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun testAppDatabaseInjection() {
        assertNotNull("AppDatabase should be injected", appDatabase)
        assertNotNull("ScheduleDao should be accessible", appDatabase.scheduleDao())
        assertNotNull("CategoryDao should be accessible", appDatabase.categoryDao())
    }

    @Test
    fun testRepositoryInjection() {
        assertNotNull("ScheduleRepository should be injected", scheduleRepository)
        assertNotNull("CategoryRepository should be injected", categoryRepository)
        assertNotNull("PreferencesRepository should be injected", preferencesRepository)
    }

    @Test
    fun testApplicationContextAvailable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull("Application context should be available", context)
        assertEquals("com.schedulemanager", context.packageName)
    }
}
