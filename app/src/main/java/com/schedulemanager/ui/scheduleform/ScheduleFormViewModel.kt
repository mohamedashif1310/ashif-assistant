package com.schedulemanager.ui.scheduleform

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.ScheduleRepository
import com.schedulemanager.notification.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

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
    val parentScheduleId: Long? = null,
    val isRecurringInstance: Boolean = false,
    val recurringEditMode: RecurringEditMode = RecurringEditMode.THIS_INSTANCE,
    val categories: List<Category> = emptyList(),
    val validationErrors: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null
)

enum class RecurringEditMode {
    THIS_INSTANCE,
    ALL_FUTURE,
    ALL_INSTANCES
}

data class ValidationResult(
    val isValid: Boolean,
    val errors: Map<String, String>
)

@HiltViewModel
class ScheduleFormViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    
    private val notificationScheduler = NotificationScheduler(context)

    private val _uiState = MutableStateFlow(ScheduleFormUiState())
    val uiState: StateFlow<ScheduleFormUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    fun loadSchedule(scheduleId: Long?) {
        if (scheduleId == null) return

        viewModelScope.launch {
            try {
                val schedule = scheduleRepository.getScheduleById(scheduleId).first()
                schedule?.let {
                    _uiState.value = _uiState.value.copy(
                        scheduleId = it.id,
                        title = it.title,
                        description = it.description,
                        date = it.date,
                        time = it.time,
                        priority = it.priority,
                        categoryId = it.category?.id,
                        recurrencePattern = it.recurrencePattern,
                        recurrenceEndDate = it.recurrenceEndDate,
                        parentScheduleId = it.parentScheduleId,
                        isRecurringInstance = it.parentScheduleId != null || it.recurrencePattern != RecurrencePattern.NONE
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to load schedule"
                )
            }
        }
    }

    fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = categoryRepository.getAllCategories().first()
                _uiState.value = _uiState.value.copy(categories = categories)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to load categories"
                )
            }
        }
    }

    fun updateTitle(title: String) {
        _uiState.value = _uiState.value.copy(
            title = title,
            validationErrors = _uiState.value.validationErrors - "title"
        )
    }

    fun updateDescription(description: String) {
        _uiState.value = _uiState.value.copy(description = description)
    }

    fun updateDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(
            date = date,
            validationErrors = _uiState.value.validationErrors - "date"
        )
    }

    fun updateTime(time: LocalTime) {
        _uiState.value = _uiState.value.copy(time = time)
    }

    fun updatePriority(priority: Priority) {
        _uiState.value = _uiState.value.copy(priority = priority)
    }

    fun updateCategory(categoryId: Long?) {
        _uiState.value = _uiState.value.copy(categoryId = categoryId)
    }

    fun updateRecurrence(pattern: RecurrencePattern, endDate: LocalDate? = null) {
        _uiState.value = _uiState.value.copy(
            recurrencePattern = pattern,
            recurrenceEndDate = if (pattern == RecurrencePattern.NONE) null else endDate,
            validationErrors = _uiState.value.validationErrors - "recurrenceEndDate"
        )
    }

    fun updateRecurringEditMode(mode: RecurringEditMode) {
        _uiState.value = _uiState.value.copy(recurringEditMode = mode)
    }

    fun validateForm(): ValidationResult {
        val errors = mutableMapOf<String, String>()

        // Title validation
        if (_uiState.value.title.isBlank()) {
            errors["title"] = "Title is required"
        } else if (_uiState.value.title.length > 100) {
            errors["title"] = "Title must not exceed 100 characters"
        }

        // Description validation
        if (_uiState.value.description.length > 500) {
            errors["description"] = "Description must not exceed 500 characters"
        }

        // Date validation - only validate for new schedules
        if (_uiState.value.scheduleId == null && _uiState.value.date.isBefore(LocalDate.now().minusYears(1))) {
            errors["date"] = "Date cannot be more than 1 year in the past"
        }

        // Recurrence validation
        if (_uiState.value.recurrencePattern != RecurrencePattern.NONE) {
            if (_uiState.value.recurrenceEndDate == null) {
                errors["recurrenceEndDate"] = "End date is required for recurring schedules"
            } else if (_uiState.value.recurrenceEndDate!!.isBefore(_uiState.value.date)) {
                errors["recurrenceEndDate"] = "End date must be after start date"
            } else if (_uiState.value.recurrenceEndDate!!.isAfter(_uiState.value.date.plusYears(1))) {
                errors["recurrenceEndDate"] = "End date cannot be more than 1 year from start date"
            }
        }

        _uiState.value = _uiState.value.copy(validationErrors = errors)
        return ValidationResult(errors.isEmpty(), errors)
    }

    fun saveSchedule() {
        val validation = validateForm()
        if (!validation.isValid) {
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)

            try {
                val category = _uiState.value.categoryId?.let { categoryId ->
                    categoryRepository.getAllCategories().first()
                        .find { it.id == categoryId }
                }

                val schedule = Schedule(
                    id = _uiState.value.scheduleId ?: 0L,
                    title = _uiState.value.title,
                    description = _uiState.value.description,
                    date = _uiState.value.date,
                    time = _uiState.value.time,
                    priority = _uiState.value.priority,
                    category = category,
                    isCompleted = false,
                    recurrencePattern = _uiState.value.recurrencePattern,
                    recurrenceEndDate = _uiState.value.recurrenceEndDate,
                    parentScheduleId = null,
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now()
                )

                if (_uiState.value.scheduleId == null) {
                    // Create new schedule - repository handles recurring logic
                    val insertedId = scheduleRepository.insertSchedule(schedule)
                    // Schedule notification for new schedule
                    val scheduledDateTime = LocalDateTime.of(_uiState.value.date, _uiState.value.time)
                    notificationScheduler.scheduleNotification(insertedId, schedule.title, scheduledDateTime)
                } else {
                    // Update existing schedule
                    if (_uiState.value.isRecurringInstance) {
                        // Handle recurring schedule edit based on mode
                        when (_uiState.value.recurringEditMode) {
                            RecurringEditMode.THIS_INSTANCE -> {
                                // Update only this instance
                                scheduleRepository.updateSchedule(schedule)
                                // Reschedule notification
                                val scheduledDateTime = LocalDateTime.of(_uiState.value.date, _uiState.value.time)
                                notificationScheduler.rescheduleNotification(_uiState.value.scheduleId!!, schedule.title, scheduledDateTime)
                            }
                            RecurringEditMode.ALL_FUTURE -> {
                                // Update this and all future instances
                                val parentId = _uiState.value.parentScheduleId ?: _uiState.value.scheduleId!!
                                // Delete future instances and recreate with new data
                                scheduleRepository.deleteFutureRecurringInstances(parentId, schedule.date)
                                // Insert new schedule with recurrence - repository handles generation
                                scheduleRepository.insertSchedule(schedule)
                                // Cancel old notifications and schedule new ones
                                notificationScheduler.cancelNotification(parentId)
                            }
                            RecurringEditMode.ALL_INSTANCES -> {
                                // Update all instances
                                val parentId = _uiState.value.parentScheduleId ?: _uiState.value.scheduleId!!
                                // Delete all instances and recreate with new data
                                scheduleRepository.deleteAllRecurringInstances(parentId)
                                // Insert new schedule with recurrence - repository handles generation
                                scheduleRepository.insertSchedule(schedule)
                                // Cancel old notifications
                                notificationScheduler.cancelNotification(parentId)
                            }
                        }
                    } else {
                        scheduleRepository.updateSchedule(schedule)
                        // Reschedule notification
                        val scheduledDateTime = LocalDateTime.of(_uiState.value.date, _uiState.value.time)
                        notificationScheduler.rescheduleNotification(_uiState.value.scheduleId!!, schedule.title, scheduledDateTime)
                    }
                }

                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    saveSuccess = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Failed to save schedule"
                )
            }
        }
    }

    fun resetSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }
}
