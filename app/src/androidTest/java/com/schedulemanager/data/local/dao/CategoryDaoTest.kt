package com.schedulemanager.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.schedulemanager.data.local.database.AppDatabase
import com.schedulemanager.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {
    
    private lateinit var database: AppDatabase
    private lateinit var categoryDao: CategoryDao
    
    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java
        ).build()
        categoryDao = database.categoryDao()
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    @Test
    fun insertAndGetCategory() = runTest {
        val category = CategoryEntity(
            name = "Work",
            color = 0xFF0000FF.toInt()
        )
        
        val id = categoryDao.insert(category)
        val retrieved = categoryDao.getCategoryById(id).first()
        
        assertNotNull(retrieved)
        assertEquals("Work", retrieved?.name)
        assertEquals(0xFF0000FF.toInt(), retrieved?.color)
    }
    
    @Test
    fun getAllCategories() = runTest {
        val category1 = CategoryEntity(name = "Work", color = 0xFF0000FF.toInt())
        val category2 = CategoryEntity(name = "Personal", color = 0xFF00FF00.toInt())
        
        categoryDao.insert(category1)
        categoryDao.insert(category2)
        
        val categories = categoryDao.getAllCategories().first()
        
        assertEquals(2, categories.size)
    }
    
    @Test
    fun updateCategory() = runTest {
        val category = CategoryEntity(name = "Work", color = 0xFF0000FF.toInt())
        val id = categoryDao.insert(category)
        
        val updated = category.copy(id = id, name = "Business")
        categoryDao.update(updated)
        
        val retrieved = categoryDao.getCategoryById(id).first()
        
        assertNotNull(retrieved)
        assertEquals("Business", retrieved?.name)
    }
    
    @Test
    fun deleteCategory() = runTest {
        val category = CategoryEntity(name = "Work", color = 0xFF0000FF.toInt())
        val id = categoryDao.insert(category)
        
        val toDelete = category.copy(id = id)
        categoryDao.delete(toDelete)
        
        val retrieved = categoryDao.getCategoryById(id).first()
        
        assertNull(retrieved)
    }
}
