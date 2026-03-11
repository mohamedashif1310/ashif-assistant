package com.schedulemanager.data.repository

import com.schedulemanager.data.local.dao.CategoryDao
import com.schedulemanager.data.local.entity.CategoryEntity
import com.schedulemanager.data.model.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject

class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    override fun getAllCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { entities ->
            entities.map { entity -> entity.toDomainModel() }
        }
    }

    override fun getCategoryById(id: Long): Flow<Category?> {
        return categoryDao.getCategoryById(id).map { entity ->
            entity?.toDomainModel()
        }
    }

    override suspend fun insertCategory(category: Category): Long {
        val entity = category.toEntity()
        return categoryDao.insert(entity)
    }

    override suspend fun updateCategory(category: Category) {
        val entity = category.toEntity()
        categoryDao.update(entity)
    }

    override suspend fun deleteCategory(categoryId: Long) {
        // First, uncategorize all schedules associated with this category
        categoryDao.uncategorizeSchedules(categoryId)
        
        // Then delete the category
        // We need to get the entity first to delete it
        val entity = CategoryEntity(
            id = categoryId,
            name = "", // These values don't matter for deletion
            color = 0,
            createdAt = 0
        )
        categoryDao.delete(entity)
    }

    /**
     * Converts a CategoryEntity to a Category domain model.
     */
    private fun CategoryEntity.toDomainModel(): Category {
        return Category(
            id = this.id,
            name = this.name,
            color = this.color,
            createdAt = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(this.createdAt),
                java.time.ZoneId.systemDefault()
            )
        )
    }

    /**
     * Converts a Category domain model to a CategoryEntity.
     */
    private fun Category.toEntity(): CategoryEntity {
        return CategoryEntity(
            id = this.id,
            name = this.name,
            color = this.color,
            createdAt = this.createdAt.atZone(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli()
        )
    }
}
