# Design Document: Android Schedule Manager

## Overview

The Android Schedule Manager is a native Android application built with Kotlin that enables users to create, manage, and track schedules with comprehensive features including notifications, multiple view modes, data persistence, and import/export capabilities. The application follows Material Design 3 guidelines and implements MVVM architecture for maintainability and testability.

### Key Features

- Schedule creation with detailed attributes (title, description, date, time, priority, category)
- Multiple viewing modes: Dashboard (today's view), List view with filtering, Calendar view
- Push notifications for upcoming schedules
- Recurring schedule support (daily, weekly, monthly)
- Category management with color coding
- Dark mode support with Material You theming
- Data export/import via JSON
- Local data persistence using Room database
- Search and filter capabilities

### Technology Stack

- **Language**: Kotlin
- **Minimum SDK**: API 24 (Android 7.0)
- **Target SDK**: API 34 (Android 14)
- **Architecture**: MVVM (Model-View-ViewModel)
- **UI Framework**: Jetpack Compose with Material Design 3
- **Database**: Room Persistence Library
- **Dependency Injection**: Hilt
- **Asynchronous Operations**: Kotlin Coroutines + Flow
- **Notifications**: WorkManager + AlarmManager
- **Navigation**: Jetpack Navigation Component
- **Date/Time**: Java Time API (java.time)

## Architecture

### MVVM Architecture Pattern

The application follows the MVVM (Model-View-ViewModel) architecture pattern with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────┐
│                         View Layer                          │
│  (Activities, Fragments, Composables)                       │
│  - Observes ViewModel state                                 │
│  - Renders UI                                               │
│  - Handles user interactions                                │
└────────────────────────┬────────────────────────────────────┘
                         │
                         │ observes StateFlow/LiveData
                         │ sends events
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                      ViewModel Layer                        │
│  - Holds UI state                                           │
│  - Processes user actions                                   │
│  - Exposes data via StateFlow                               │
│  - No Android framework dependencies                        │
└────────────────────────┬────────────────────────────────────┘
                         │
                         │ calls repository methods
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                       Model Layer                           │
│  ┌─────────────────────────────────────────────────────┐   │
│  │              Repository Pattern                     │   │
│  │  - Abstracts data sources                           │   │
│  │  - Coordinates between local and remote data        │   │
│  └──────────────────┬──────────────────────────────────┘   │
│                     │                                       │
│  ┌──────────────────┴──────────────────┐                   │
│  │                                     │                   │
│  ▼                                     ▼                   │
│  ┌─────────────────────┐    ┌──────────────────────┐      │
│  │  Room Database      │    │  Notification        │      │
│  │  - Entities         │    │  Service             │      │
│  │  - DAOs             │    │  - WorkManager       │      │
│  │  - Database         │    │  - AlarmManager      │      │
│  └─────────────────────┘    └──────────────────────┘      │
└─────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

**View Layer**:
- Composable functions for UI rendering
- Observes ViewModel state via StateFlow
- Sends user events to ViewModel
- No business logic

**ViewModel Layer**:
- Manages UI state using StateFlow
- Processes user actions and updates state
- Calls repository methods for data operations
- Survives configuration changes
- No references to Android Context, View, or Activity

**Model Layer**:
- **Repository**: Single source of truth for data operations
- **Room Database**: Local data persistence
- **Data Classes**: Immutable data structures
- **Use Cases**: Optional layer for complex business logic

### Package Structure

```
com.schedulemanager
├── data
│   ├── local
│   │   ├── entity
│   │   │   ├── ScheduleEntity.kt
│   │   │   ├── CategoryEntity.kt
│   │   │   └── RecurrenceEntity.kt
│   │   ├── dao
│   │   │   ├── ScheduleDao.kt
│   │   │   └── CategoryDao.kt
│   │   └── database
│   │       └── AppDatabase.kt
│   ├── repository
│   │   ├── ScheduleRepository.kt
│   │   ├── CategoryRepository.kt
│   │   └── NotificationRepository.kt
│   └── model
│       ├── Schedule.kt
│       ├── Category.kt
│       ├── Priority.kt
│       └── RecurrencePattern.kt
├── ui
│   ├── dashboard
│   │   ├── DashboardScreen.kt
│   │   └── DashboardViewModel.kt
│   ├── schedulelist
│   │   ├── ScheduleListScreen.kt
│   │   └── ScheduleListViewModel.kt
│   ├── calendar
│   │   ├── CalendarScreen.kt
│   │   └── CalendarViewModel.kt
│   ├── scheduleform
│   │   ├── ScheduleFormScreen.kt
│   │   └── ScheduleFormViewModel.kt
│   ├── settings
│   │   ├── SettingsScreen.kt
│   │   └── SettingsViewModel.kt
│   ├── components
│   │   ├── ScheduleCard.kt
│   │   ├── CategoryChip.kt
│   │   └── PriorityIndicator.kt
│   └── theme
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
├── notification
│   ├── NotificationScheduler.kt
│   ├── NotificationWorker.kt
│   └── NotificationHelper.kt
├── util
│   ├── DateTimeUtil.kt
│   ├── ValidationUtil.kt
│   └── FileUtil.kt
├── di
│   ├── DatabaseModule.kt
│   ├── RepositoryModule.kt
│   └── AppModule.kt
└── MainActivity.kt
```

## Components and Interfaces

### Core Components

#### 1. Schedule Management Components

**ScheduleRepository**
```kotlin
interface ScheduleRepository {
    fun getAllSchedules(): Flow<List<Schedule>>
    fun getScheduleById(id: Long): Flow<Schedule?>
    fun getSchedulesByDate(date: LocalDate): Flow<List<Schedule>>
    fun getSchedulesByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<Schedule>>
    fun searchSchedules(query: String): Flow<List<Schedule>>
    suspend fun insertSchedule(schedule: Schedule): Long
    suspend fun updateSchedule(schedule: Schedule)
    suspend fun deleteSchedule(schedule: Schedule)
    suspend fun markScheduleComplete(scheduleId: Long, isComplete: Boolean)
    fun getFilteredSchedules(
        dateRange: Pair<LocalDate, LocalDate>?,
        priorities: List<Priority>?,
        categories: List<Long>?,
        isCompleted: Boolean?
    ): Flow<List<Schedule>>
}
```

**CategoryRepository**
```kotlin
interface CategoryRepository {
    fun getAllCategories(): Flow<List<Category>>
    fun getCategoryById(id: Long): Flow<Category?>
    suspend fun insertCategory(category: Category): Long
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(categoryId: Long)
}
```

**NotificationRepository**
```kotlin
interface NotificationRepository {
    suspend fun scheduleNotification(schedule: Schedule)
    suspend fun cancelNotification(scheduleId: Long)
    suspend fun rescheduleNotification(schedule: Schedule)
}
```

#### 2. ViewModel Components

**DashboardViewModel**
```kotlin
class DashboardViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
    
    fun loadTodaySchedules()
    fun markScheduleComplete(scheduleId: Long, isComplete: Boolean)
    fun deleteSchedule(schedule: Schedule)
}

data class DashboardUiState(
    val schedules: List<Schedule> = emptyList(),
    val currentDate: LocalDate = LocalDate.now(),
    val isLoading: Boolean = false,
    val error: String? = null
)
```

**ScheduleListViewModel**
```kotlin
class ScheduleListViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ScheduleListUiState())
    val uiState: StateFlow<ScheduleListUiState> = _uiState.asStateFlow()
    
    fun loadSchedules()
    fun searchSchedules(query: String)
    fun applyFilters(filters: ScheduleFilters)
    fun markScheduleComplete(scheduleId: Long, isComplete: Boolean)
    fun deleteSchedule(schedule: Schedule)
}

data class ScheduleListUiState(
    val schedules: List<Schedule> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val filters: ScheduleFilters = ScheduleFilters(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class ScheduleFilters(
    val dateRange: Pair<LocalDate, LocalDate>? = null,
    val priorities: List<Priority> = emptyList(),
    val categories: List<Long> = emptyList(),
    val completionStatus: CompletionStatus = CompletionStatus.ALL
)

enum class CompletionStatus {
    ALL, PENDING, COMPLETED
}
```

**CalendarViewModel**
```kotlin
class CalendarViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()
    
    fun loadMonth(yearMonth: YearMonth)
    fun selectDate(date: LocalDate)
    fun getSchedulesForDate(date: LocalDate): List<Schedule>
}

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val schedulesForSelectedDate: List<Schedule> = emptyList(),
    val datesWithSchedules: Set<LocalDate> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)
```

**ScheduleFormViewModel**
```kotlin
class ScheduleFormViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ScheduleFormUiState())
    val uiState: StateFlow<ScheduleFormUiState> = _uiState.asStateFlow()
    
    fun loadSchedule(scheduleId: Long?)
    fun loadCategories()
    fun updateTitle(title: String)
    fun updateDescription(description: String)
    fun updateDate(date: LocalDate)
    fun updateTime(time: LocalTime)
    fun updatePriority(priority: Priority)
    fun updateCategory(categoryId: Long?)
    fun updateRecurrence(pattern: RecurrencePattern)
    fun saveSchedule()
    fun validateForm(): ValidationResult
}

data class ScheduleFormUiState(
    val scheduleId: Long? = null,
    val title: String = "",
    val description: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now(),
    val priority: Priority = Priority.MEDIUM,
    val categoryId: Long? = null,
    val recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
    val recurrenceEndDate: LocalDate? = null,
    val categories: List<Category> = emptyList(),
    val validationErrors: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null
)
```

**SettingsViewModel**
```kotlin
class SettingsViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val scheduleRepository: ScheduleRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    
    fun loadSettings()
    fun updateTheme(theme: ThemeMode)
    fun loadCategories()
    fun addCategory(name: String, color: Int)
    fun updateCategory(category: Category)
    fun deleteCategory(categoryId: Long)
    fun exportData()
    fun importData(uri: Uri)
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val categories: List<Category> = emptyList(),
    val exportStatus: ExportStatus = ExportStatus.Idle,
    val importStatus: ImportStatus = ImportStatus.Idle,
    val error: String? = null
)

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}
```

#### 3. Notification Components

**NotificationScheduler**
```kotlin
class NotificationScheduler @Inject constructor(
    private val context: Context,
    private val workManager: WorkManager
) {
    fun scheduleNotification(schedule: Schedule) {
        val notificationTime = calculateNotificationTime(schedule)
        val workRequest = createNotificationWorkRequest(schedule, notificationTime)
        workManager.enqueueUniqueWork(
            "notification_${schedule.id}",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
    
    fun cancelNotification(scheduleId: Long) {
        workManager.cancelUniqueWork("notification_$scheduleId")
    }
    
    private fun calculateNotificationTime(schedule: Schedule): Long {
        // Returns timestamp 15 minutes before schedule time
    }
}
```

**NotificationWorker**
```kotlin
class NotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        val scheduleId = inputData.getLong("schedule_id", -1)
        val title = inputData.getString("title") ?: return Result.failure()
        val time = inputData.getString("time") ?: return Result.failure()
        
        showNotification(scheduleId, title, time)
        return Result.success()
    }
    
    private fun showNotification(scheduleId: Long, title: String, time: String)
}
```

#### 4. Data Import/Export Components

**ExportService**
```kotlin
class ExportService @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository,
    private val context: Context
) {
    suspend fun exportToJson(): Result<String> {
        return try {
            val schedules = scheduleRepository.getAllSchedules().first()
            val categories = categoryRepository.getAllCategories().first()
            
            val exportData = ExportData(
                version = 1,
                exportDate = LocalDateTime.now().toString(),
                schedules = schedules,
                categories = categories
            )
            
            val json = Json.encodeToString(exportData)
            val fileName = "schedules_backup_${getTimestamp()}.json"
            val file = saveToDownloads(fileName, json)
            
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun getTimestamp(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
        return LocalDateTime.now().format(formatter)
    }
}
```

**ImportService**
```kotlin
class ImportService @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository
) {
    suspend fun importFromJson(uri: Uri): Result<ImportSummary> {
        return try {
            val json = readJsonFromUri(uri)
            val exportData = Json.decodeFromString<ExportData>(json)
            
            validateExportData(exportData)
            
            var categoriesImported = 0
            var schedulesImported = 0
            var duplicatesSkipped = 0
            
            // Import categories first
            exportData.categories.forEach { category ->
                if (!categoryExists(category)) {
                    categoryRepository.insertCategory(category)
                    categoriesImported++
                }
            }
            
            // Import schedules
            exportData.schedules.forEach { schedule ->
                if (!scheduleExists(schedule)) {
                    scheduleRepository.insertSchedule(schedule)
                    schedulesImported++
                } else {
                    duplicatesSkipped++
                }
            }
            
            val summary = ImportSummary(
                categoriesImported = categoriesImported,
                schedulesImported = schedulesImported,
                duplicatesSkipped = duplicatesSkipped
            )
            
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private suspend fun scheduleExists(schedule: Schedule): Boolean {
        // Check for duplicate based on title, date, and time
    }
}

data class ImportSummary(
    val categoriesImported: Int,
    val schedulesImported: Int,
    val duplicatesSkipped: Int
)
```

## Data Models

### Entity Classes (Room Database)

**ScheduleEntity**
```kotlin
@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("category_id"), Index("date"), Index("is_completed")]
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    @ColumnInfo(name = "title")
    val title: String,
    
    @ColumnInfo(name = "description")
    val description: String,
    
    @ColumnInfo(name = "date")
    val date: Long, // Stored as epoch day
    
    @ColumnInfo(name = "time")
    val time: Int, // Stored as seconds since midnight
    
    @ColumnInfo(name = "priority")
    val priority: String, // HIGH, MEDIUM, LOW
    
    @ColumnInfo(name = "category_id")
    val categoryId: Long?,
    
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    
    @ColumnInfo(name = "recurrence_pattern")
    val recurrencePattern: String?, // NONE, DAILY, WEEKLY, MONTHLY
    
    @ColumnInfo(name = "recurrence_end_date")
    val recurrenceEndDate: Long?, // Stored as epoch day
    
    @ColumnInfo(name = "parent_schedule_id")
    val parentScheduleId: Long?, // For recurring schedule instances
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
```

**CategoryEntity**
```kotlin
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    @ColumnInfo(name = "name")
    val name: String,
    
    @ColumnInfo(name = "color")
    val color: Int, // ARGB color value
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
```

### Domain Models

**Schedule**
```kotlin
data class Schedule(
    val id: Long = 0,
    val title: String,
    val description: String,
    val date: LocalDate,
    val time: LocalTime,
    val priority: Priority,
    val category: Category?,
    val isCompleted: Boolean = false,
    val recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
    val recurrenceEndDate: LocalDate? = null,
    val parentScheduleId: Long? = null,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)
```

**Category**
```kotlin
data class Category(
    val id: Long = 0,
    val name: String,
    val color: Int,
    val createdAt: LocalDateTime
)
```

**Priority**
```kotlin
enum class Priority {
    HIGH, MEDIUM, LOW
}
```

**RecurrencePattern**
```kotlin
enum class RecurrencePattern {
    NONE, DAILY, WEEKLY, MONTHLY
}
```

### Data Access Objects (DAOs)

**ScheduleDao**
```kotlin
@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY date DESC, time DESC")
    fun getAllSchedules(): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE id = :id")
    fun getScheduleById(id: Long): Flow<ScheduleEntity?>
    
    @Query("SELECT * FROM schedules WHERE date = :date ORDER BY time ASC")
    fun getSchedulesByDate(date: Long): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, time ASC")
    fun getSchedulesByDateRange(startDate: Long, endDate: Long): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchSchedules(query: String): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE " +
           "(:startDate IS NULL OR date >= :startDate) AND " +
           "(:endDate IS NULL OR date <= :endDate) AND " +
           "(:priorities IS NULL OR priority IN (:priorities)) AND " +
           "(:categories IS NULL OR category_id IN (:categories)) AND " +
           "(:isCompleted IS NULL OR is_completed = :isCompleted) " +
           "ORDER BY date DESC, time DESC")
    fun getFilteredSchedules(
        startDate: Long?,
        endDate: Long?,
        priorities: List<String>?,
        categories: List<Long>?,
        isCompleted: Boolean?
    ): Flow<List<ScheduleEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: ScheduleEntity): Long
    
    @Update
    suspend fun update(schedule: ScheduleEntity)
    
    @Delete
    suspend fun delete(schedule: ScheduleEntity)
    
    @Query("UPDATE schedules SET is_completed = :isCompleted WHERE id = :scheduleId")
    suspend fun updateCompletionStatus(scheduleId: Long, isCompleted: Boolean)
    
    @Query("DELETE FROM schedules WHERE parent_schedule_id = :parentId AND date >= :fromDate")
    suspend fun deleteFutureRecurringInstances(parentId: Long, fromDate: Long)
    
    @Query("DELETE FROM schedules WHERE parent_schedule_id = :parentId")
    suspend fun deleteAllRecurringInstances(parentId: Long)
}
```

**CategoryDao**
```kotlin
@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>
    
    @Query("SELECT * FROM categories WHERE id = :id")
    fun getCategoryById(id: Long): Flow<CategoryEntity?>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long
    
    @Update
    suspend fun update(category: CategoryEntity)
    
    @Delete
    suspend fun delete(category: CategoryEntity)
    
    @Query("UPDATE schedules SET category_id = NULL WHERE category_id = :categoryId")
    suspend fun uncategorizeSchedules(categoryId: Long)
}
```

**AppDatabase**
```kotlin
@Database(
    entities = [ScheduleEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao
    abstract fun categoryDao(): CategoryDao
}
```

### Type Converters

```kotlin
class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): LocalDate? {
        return value?.let { LocalDate.ofEpochDay(it) }
    }
    
    @TypeConverter
    fun dateToTimestamp(date: LocalDate?): Long? {
        return date?.toEpochDay()
    }
    
    @TypeConverter
    fun fromSeconds(value: Int?): LocalTime? {
        return value?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    }
    
    @TypeConverter
    fun timeToSeconds(time: LocalTime?): Int? {
        return time?.toSecondOfDay()
    }
}
```

