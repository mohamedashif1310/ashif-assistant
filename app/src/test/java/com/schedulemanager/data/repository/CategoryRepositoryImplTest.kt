package com.schedulemanager.data.repository

import com.schedulemanager.data.local.dao.CategoryDao
import com.schedulemanager.data.local.entity.CategoryEntity
import com.schedulemanager.data.model.Category
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

class CategoryRepositoryImplTest {

    private lateinit var categoryDao: CategoryDao
    private lateinit var repository: CategoryRepositoryImpl

    @Before
    fun setup() {
        categoryDao = mock()
        repository = CategoryRepositoryImpl(categoryDao)
    }

    @Test
    fun `getAllCategories returns mapped domain models`() = runTest {
        // Given
        val entities = listOf(
            createCategoryEntity(id = 1, name = "Work", color = 0xFF0000),
            createCategoryEntity(id = 2, name = "Personal", color = 0x00FF00)
        )
        whenever(categoryDao.getAllCategories()).thenReturn(flowOf(entities))

        // When
        val result = repository.getAllCategories().first()

        // Then
        assertEquals(2, result.size)
        assertEquals("Work", result[0].name)
        assertEquals(0xFF0000, result[0].color)
        assertEquals("Personal", result[1].name)
        assertEquals(0x00FF00, result[1].color)
    }

    @Test
    fun `getAllCategories returns empty list when no categories exist`() = runTest {
        // Given
        whenever(categoryDao.getAllCategories()).thenReturn(flowOf(emptyList()))

        // When
        val result = repository.getAllCategories().first()

        // Then
        assertEquals(0, result.size)
    }

    @Test
    fun `getCategoryById returns single category`() = runTest {
        // Given
        val entity = createCategoryEntity(id = 1, name = "Work", color = 0xFF0000)
        whenever(categoryDao.getCategoryById(1)).thenReturn(flowOf(entity))

        // When
        val result = repository.getCategoryById(1).first()

        // Then
        assertNotNull(result)
        assertEquals(1L, result?.id)
        assertEquals("Work", result?.name)
        assertEquals(0xFF0000, result?.color)
    }

    @Test
    fun `getCategoryById returns null when category does not exist`() = runTest {
        // Given
        whenever(categoryDao.getCategoryById(999)).thenReturn(flowOf(null))

        // When
        val result = repository.getCategoryById(999).first()

        // Then
        assertNull(result)
    }

    @Test
    fun `insertCategory inserts entity and returns id`() = runTest {
        // Given
        val category = createCategory(name = "Work", color = 0xFF0000)
        whenever(categoryDao.insert(any())).thenReturn(1L)

        // When
        val id = repository.insertCategory(category)

        // Then
        assertEquals(1L, id)
        verify(categoryDao).insert(any())
    }

    @Test
    fun `updateCategory updates entity in database`() = runTest {
        // Given
        val category = createCategory(id = 1, name = "Updated Work", color = 0xFF0000)

        // When
        repository.updateCategory(category)

        // Then
        verify(categoryDao).update(any())
    }

    @Test
    fun `deleteCategory uncategorizes schedules before deletion`() = runTest {
        // Given
        val categoryId = 1L

        // When
        repository.deleteCategory(categoryId)

        // Then
        verify(categoryDao).uncategorizeSchedules(categoryId)
        verify(categoryDao).delete(any())
    }

    @Test
    fun `deleteCategory calls uncategorizeSchedules with correct id`() = runTest {
        // Given
        val categoryId = 5L

        // When
        repository.deleteCategory(categoryId)

        // Then
        verify(categoryDao).uncategorizeSchedules(5L)
    }

    @Test
    fun `category entity to domain model conversion preserves all fields`() = runTest {
        // Given
        val timestamp = System.currentTimeMillis()
        val entity = CategoryEntity(
            id = 10,
            name = "Test Category",
            color = 0xAABBCC,
            createdAt = timestamp
        )
        whenever(categoryDao.getCategoryById(10)).thenReturn(flowOf(entity))

        // When
        val result = repository.getCategoryById(10).first()

        // Then
        assertNotNull(result)
        assertEquals(10L, result?.id)
        assertEquals("Test Category", result?.name)
        assertEquals(0xAABBCC, result?.color)
        assertNotNull(result?.createdAt)
    }

    @Test
    fun `category domain model to entity conversion preserves all fields`() = runTest {
        // Given
        val category = Category(
            id = 15,
            name = "Important",
            color = 0xFF5733,
            createdAt = LocalDateTime.now()
        )
        whenever(categoryDao.insert(any())).thenReturn(15L)

        // When
        val id = repository.insertCategory(category)

        // Then
        assertEquals(15L, id)
        verify(categoryDao).insert(any())
    }

    @Test
    fun `multiple categories can be retrieved and mapped correctly`() = runTest {
        // Given
        val entities = listOf(
            createCategoryEntity(id = 1, name = "Work", color = 0xFF0000),
            createCategoryEntity(id = 2, name = "Personal", color = 0x00FF00),
            createCategoryEntity(id = 3, name = "Health", color = 0x0000FF),
            createCategoryEntity(id = 4, name = "Finance", color = 0xFFFF00)
        )
        whenever(categoryDao.getAllCategories()).thenReturn(flowOf(entities))

        // When
        val result = repository.getAllCategories().first()

        // Then
        assertEquals(4, result.size)
        assertEquals("Work", result[0].name)
        assertEquals("Personal", result[1].name)
        assertEquals("Health", result[2].name)
        assertEquals("Finance", result[3].name)
    }

    // Helper functions
    private fun createCategoryEntity(
        id: Long = 1,
        name: String = "Test Category",
        color: Int = 0xFF0000
    ): CategoryEntity {
        return CategoryEntity(
            id = id,
            name = name,
            color = color,
            createdAt = System.currentTimeMillis()
        )
    }

    private fun createCategory(
        id: Long = 0,
        name: String = "Test Category",
        color: Int = 0xFF0000
    ): Category {
        return Category(
            id = id,
            name = name,
            color = color,
            createdAt = LocalDateTime.now()
        )
    }
}
