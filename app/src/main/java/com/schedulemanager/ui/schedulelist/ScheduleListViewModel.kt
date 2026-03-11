package com.schedulemanager.ui.schedulelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.CompletionStatus
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel for the Schedule List screen.
 * Manages UI state and handles user actions for viewing, searching, and filtering all schedules.
 */
@HiltViewModel
class ScheduleListViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleListUiState())
    val uiState: StateFlow<ScheduleListUiState> = _uiState.asStateFlow()

    init {
        loadSchedules()
        loadCategories()
    }

    /**
     * Loads all schedules from the repository.
     * Schedules are sorted by date and time in descending order by default.
     */
    fun loadSchedules() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            scheduleRepository.getAllSchedules()
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = exception.message ?: "Failed to load schedules"
                    )
                }
                .collect { schedules ->
                    // Sort schedules by date and time in descending order
                    val sortedSchedules = schedules.sortedWith(
                        compareByDescending<Schedule> { it.date }
                            .thenByDescending { it.time }
                    )
                    _uiState.value = _uiState.value.copy(
                        schedules = sortedSchedules,
                        isLoading = false,
                        error = null
                    )
                    // Apply current filters and search
                    applyFiltersAndSearch()
                }
        }
    }

    /**
     * Loads all categories from the repository.
     */
    private fun loadCategories() {
        viewModelScope.launch {
            categoryRepository.getAllCategories()
                .catch { exception ->
                    // Silently fail for categories, as they're not critical
                }
                .collect { categories ->
                    _uiState.value = _uiState.value.copy(categories = categories)
                }
        }
    }

    /**
     * Searches schedules by query string.
     * Performs case-insensitive search on title and description.
     * Updates results in real-time as the user types.
     * 
     * @param query The search query string
     */
    fun searchSchedules(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFiltersAndSearch()
    }

    /**
     * Applies filters to the schedule list.
     * 
     * @param filters The filters to apply (date range, priority, category, completion status)
     */
    fun applyFilters(filters: ScheduleFilters) {
        _uiState.value = _uiState.value.copy(filters = filters)
        applyFiltersAndSearch()
    }

    /**
     * Applies both search and filters to the schedule list.
     * This method combines search query filtering with all active filters.
     */
    private fun applyFiltersAndSearch() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val query = currentState.searchQuery
            val filters = currentState.filters
            
            // Start with all schedules
            var filteredSchedules = currentState.schedules
            
            // Apply search query filter (case-insensitive)
            if (query.isNotBlank()) {
                val lowerQuery = query.lowercase()
                filteredSchedules = filteredSchedules.filter { schedule ->
                    schedule.title.lowercase().contains(lowerQuery) ||
                    schedule.description.lowercase().contains(lowerQuery)
                }
            }
            
            // Apply date range filter
            filters.dateRange?.let { (startDate, endDate) ->
                filteredSchedules = filteredSchedules.filter { schedule ->
                    !schedule.date.isBefore(startDate) && !schedule.date.isAfter(endDate)
                }
            }
            
            // Apply priority filter
            if (filters.priorities.isNotEmpty()) {
                filteredSchedules = filteredSchedules.filter { schedule ->
                    schedule.priority in filters.priorities
                }
            }
            
            // Apply category filter
            if (filters.categories.isNotEmpty()) {
                filteredSchedules = filteredSchedules.filter { schedule ->
                    schedule.category?.id in filters.categories
                }
            }
            
            // Apply completion status filter
            when (filters.completionStatus) {
                CompletionStatus.PENDING -> {
                    filteredSchedules = filteredSchedules.filter { !it.isCompleted }
                }
                CompletionStatus.COMPLETED -> {
                    filteredSchedules = filteredSchedules.filter { it.isCompleted }
                }
                CompletionStatus.ALL -> {
                    // No filtering needed
                }
            }
            
            _uiState.value = _uiState.value.copy(filteredSchedules = filteredSchedules)
        }
    }

    /**
     * Marks a schedule as complete or incomplete.
     * 
     * @param scheduleId The ID of the schedule to update
     * @param isComplete The new completion status
     */
    fun markScheduleComplete(scheduleId: Long, isComplete: Boolean) {
        viewModelScope.launch {
            try {
                scheduleRepository.markScheduleComplete(scheduleId, isComplete)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update schedule: ${e.message}"
                )
            }
        }
    }

    /**
     * Deletes a schedule from the database.
     * 
     * @param schedule The schedule to delete
     */
    fun deleteSchedule(schedule: Schedule) {
        viewModelScope.launch {
            try {
                scheduleRepository.deleteSchedule(schedule)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to delete schedule: ${e.message}"
                )
            }
        }
    }

    /**
     * Clears the search query and resets to all schedules.
     */
    fun clearSearch() {
        searchSchedules("")
    }

    /**
     * Resets all filters to their default values.
     */
    fun clearFilters() {
        applyFilters(ScheduleFilters())
    }

    /**
     * Clears any error message from the UI state.
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

/**
 * UI state for the Schedule List screen.
 * 
 * @property schedules All schedules from the database, sorted by date and time descending
 * @property filteredSchedules Schedules after applying search and filters
 * @property categories All available categories for filtering
 * @property searchQuery Current search query string
 * @property filters Current filter settings
 * @property isLoading Whether data is currently being loaded
 * @property error Error message to display, or null if no error
 */
data class ScheduleListUiState(
    val schedules: List<Schedule> = emptyList(),
    val filteredSchedules: List<Schedule> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val filters: ScheduleFilters = ScheduleFilters(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * Filter settings for the schedule list.
 * 
 * @property dateRange Optional date range filter (start date, end date)
 * @property priorities List of priorities to filter by (empty = no filter)
 * @property categories List of category IDs to filter by (empty = no filter)
 * @property completionStatus Filter by completion status (ALL, PENDING, or COMPLETED)
 */
data class ScheduleFilters(
    val dateRange: Pair<LocalDate, LocalDate>? = null,
    val priorities: List<Priority> = emptyList(),
    val categories: List<Long> = emptyList(),
    val completionStatus: CompletionStatus = CompletionStatus.ALL
)
