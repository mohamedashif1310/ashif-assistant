package com.schedulemanager.ui.calendar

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
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val schedulesForSelectedDate: List<Schedule> = emptyList(),
    val datesWithSchedules: Set<LocalDate> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        loadMonth(YearMonth.now())
        selectDate(LocalDate.now())
    }

    fun loadMonth(yearMonth: YearMonth) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                currentMonth = yearMonth,
                isLoading = true,
                error = null
            )

            val startDate = yearMonth.atDay(1)
            val endDate = yearMonth.atEndOfMonth()

            scheduleRepository.getSchedulesByDateRange(startDate, endDate)
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load schedules"
                    )
                }
                .collect { schedules ->
                    val datesWithSchedules = schedules.map { it.date }.toSet()
                    _uiState.value = _uiState.value.copy(
                        datesWithSchedules = datesWithSchedules,
                        isLoading = false
                    )
                }
        }
    }

    fun selectDate(date: LocalDate) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedDate = date,
                isLoading = true
            )

            scheduleRepository.getSchedulesByDate(date)
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load schedules for selected date"
                    )
                }
                .collect { schedules ->
                    _uiState.value = _uiState.value.copy(
                        schedulesForSelectedDate = schedules,
                        isLoading = false
                    )
                }
        }
    }

    fun getSchedulesForDate(date: LocalDate): List<Schedule> {
        return _uiState.value.schedulesForSelectedDate.filter { it.date == date }
    }
}
