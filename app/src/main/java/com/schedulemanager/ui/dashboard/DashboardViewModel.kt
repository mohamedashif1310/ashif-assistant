package com.schedulemanager.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * ViewModel for the Dashboard screen.
 * Manages UI state and handles user actions for today's schedules.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadTodaySchedules()
    }

    /**
     * Loads schedules for the current date.
     * Schedules are automatically sorted by time in ascending order.
     */
    fun loadTodaySchedules() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            scheduleRepository.getSchedulesByDate(_uiState.value.currentDate)
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = exception.message ?: "Failed to load schedules"
                    )
                }
                .collect { schedules ->
                    // Sort schedules by time in ascending order
                    val sortedSchedules = schedules.sortedBy { it.time }
                    _uiState.value = _uiState.value.copy(
                        schedules = sortedSchedules,
                        isLoading = false,
                        error = null
                    )
                }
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
     * Clears any error message from the UI state.
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

/**
 * UI state for the Dashboard screen.
 * 
 * @property schedules List of schedules for the current date, sorted by time
 * @property currentDate The date being displayed (defaults to today)
 * @property isLoading Whether data is currently being loaded
 * @property error Error message to display, or null if no error
 */
data class DashboardUiState(
    val schedules: List<Schedule> = emptyList(),
    val currentDate: LocalDate = LocalDate.now(),
    val isLoading: Boolean = false,
    val error: String? = null
)
