package com.schedulemanager.ui.schedulelist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.schedulemanager.data.model.CompletionStatus
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.ui.components.ScheduleCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Schedule List screen displaying all schedules with search and filter capabilities.
 * Shows schedules in a LazyColumn with real-time search, filter chips, and date range picker.
 * Includes a FAB for creating new schedules.
 *
 * @param onNavigateToScheduleForm Callback to navigate to the schedule form screen
 * @param viewModel The ViewModel managing the schedule list state
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleListScreen(
    onNavigateToScheduleForm: () -> Unit,
    viewModel: ScheduleListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSection by remember { mutableStateOf(false) }

    // Show error messages in snackbar
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "All Schedules",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(onClick = { showFilterSection = !showFilterSection }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Toggle filters"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToScheduleForm,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create new schedule"
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        ScheduleListContent(
            uiState = uiState,
            showFilterSection = showFilterSection,
            onSearchQueryChange = { query ->
                viewModel.searchSchedules(query)
            },
            onClearSearch = {
                viewModel.clearSearch()
            },
            onFilterChange = { filters ->
                viewModel.applyFilters(filters)
            },
            onClearFilters = {
                viewModel.clearFilters()
            },
            onScheduleCheckedChange = { scheduleId, isChecked ->
                viewModel.markScheduleComplete(scheduleId, isChecked)
            },
            onDeleteSchedule = { schedule ->
                viewModel.deleteSchedule(schedule)
            },
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/**
 * Content of the schedule list screen showing search, filters, and schedule list.
 */
@Composable
private fun ScheduleListContent(
    uiState: ScheduleListUiState,
    showFilterSection: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onFilterChange: (ScheduleFilters) -> Unit,
    onClearFilters: () -> Unit,
    onScheduleCheckedChange: (Long, Boolean) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Search bar
        SearchBar(
            searchQuery = uiState.searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            onClearSearch = onClearSearch,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Filter section (collapsible)
        if (showFilterSection) {
            FilterSection(
                filters = uiState.filters,
                categories = uiState.categories,
                onFilterChange = onFilterChange,
                onClearFilters = onClearFilters,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Schedule list
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.filteredSchedules.isEmpty() -> {
                    EmptyState(
                        hasFilters = uiState.searchQuery.isNotBlank() || 
                                    uiState.filters != ScheduleFilters(),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    ScheduleList(
                        schedules = uiState.filteredSchedules,
                        onScheduleCheckedChange = onScheduleCheckedChange,
                        onDeleteSchedule = onDeleteSchedule
                    )
                }
            }
        }
    }
}

/**
 * Search bar with real-time filtering.
 */
@Composable
private fun SearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = modifier,
        placeholder = {
            Text("Search schedules...")
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search"
            )
        },
        trailingIcon = {
            if (searchQuery.isNotBlank()) {
                IconButton(onClick = onClearSearch) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search"
                    )
                }
            }
        },
        singleLine = true
    )
}

/**
 * Filter section with chips for priority, category, status, and date range.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSection(
    filters: ScheduleFilters,
    categories: List<com.schedulemanager.data.model.Category>,
    onFilterChange: (ScheduleFilters) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDateRangePicker by remember { mutableStateOf(false) }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header with clear button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filters",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onClearFilters) {
                    Text("Clear All")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Priority filters
            Text(
                text = "Priority",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(Priority.values()) { priority ->
                    FilterChip(
                        selected = priority in filters.priorities,
                        onClick = {
                            val newPriorities = if (priority in filters.priorities) {
                                filters.priorities - priority
                            } else {
                                filters.priorities + priority
                            }
                            onFilterChange(filters.copy(priorities = newPriorities))
                        },
                        label = { Text(priority.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category filters
            if (categories.isNotEmpty()) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        FilterChip(
                            selected = category.id in filters.categories,
                            onClick = {
                                val newCategories = if (category.id in filters.categories) {
                                    filters.categories - category.id
                                } else {
                                    filters.categories + category.id
                                }
                                onFilterChange(filters.copy(categories = newCategories))
                            },
                            label = { Text(category.name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Completion status filters
            Text(
                text = "Status",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CompletionStatus.values()) { status ->
                    FilterChip(
                        selected = filters.completionStatus == status,
                        onClick = {
                            onFilterChange(filters.copy(completionStatus = status))
                        },
                        label = { Text(status.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Date range filter
            Text(
                text = "Date Range",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filters.dateRange != null) {
                    val (startDate, endDate) = filters.dateRange
                    Text(
                        text = "${startDate.format(DateTimeFormatter.ofPattern("MMM d"))} - ${endDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = {
                            onFilterChange(filters.copy(dateRange = null))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear date range"
                        )
                    }
                } else {
                    TextButton(
                        onClick = { showDateRangePicker = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Select Date Range")
                    }
                }
            }
        }
    }

    // Date range picker dialog (simplified version)
    if (showDateRangePicker) {
        SimpleDateRangePickerDialog(
            onDismiss = { showDateRangePicker = false },
            onDateRangeSelected = { startDate, endDate ->
                onFilterChange(filters.copy(dateRange = Pair(startDate, endDate)))
                showDateRangePicker = false
            }
        )
    }
}

/**
 * Simplified date range picker dialog.
 * Note: In a production app, you would use Material3 DateRangePicker or a custom implementation.
 */
@Composable
private fun SimpleDateRangePickerDialog(
    onDismiss: () -> Unit,
    onDateRangeSelected: (LocalDate, LocalDate) -> Unit
) {
    // For now, provide quick date range options
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Date Range") },
        text = {
            Column {
                Text("Quick Options:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))
                
                TextButton(
                    onClick = {
                        val today = LocalDate.now()
                        onDateRangeSelected(today, today.plusDays(7))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Next 7 Days")
                }
                
                TextButton(
                    onClick = {
                        val today = LocalDate.now()
                        onDateRangeSelected(today, today.plusDays(30))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Next 30 Days")
                }
                
                TextButton(
                    onClick = {
                        val today = LocalDate.now()
                        onDateRangeSelected(today.minusDays(30), today)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Last 30 Days")
                }
                
                TextButton(
                    onClick = {
                        val today = LocalDate.now()
                        val startOfMonth = today.withDayOfMonth(1)
                        val endOfMonth = today.withDayOfMonth(today.lengthOfMonth())
                        onDateRangeSelected(startOfMonth, endOfMonth)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("This Month")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * List of schedules displayed in a LazyColumn.
 */
@Composable
private fun ScheduleList(
    schedules: List<Schedule>,
    onScheduleCheckedChange: (Long, Boolean) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = schedules,
            key = { schedule -> schedule.id }
        ) { schedule ->
            ScheduleItemCard(
                schedule = schedule,
                onCheckedChange = { isChecked ->
                    onScheduleCheckedChange(schedule.id, isChecked)
                },
                onDelete = {
                    onDeleteSchedule(schedule)
                }
            )
        }
    }
}

/**
 * Individual schedule item card with checkbox, schedule details, and delete button.
 */
@Composable
private fun ScheduleItemCard(
    schedule: Schedule,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (schedule.isCompleted) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox for completion status
            Checkbox(
                checked = schedule.isCompleted,
                onCheckedChange = onCheckedChange
            )

            // Schedule card content with date and completed styling
            Box(
                modifier = Modifier.weight(1f)
            ) {
                Column {
                    // Date display
                    Text(
                        text = schedule.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy")),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Schedule card with completed styling
                    if (schedule.isCompleted) {
                        CompletedScheduleCard(schedule = schedule)
                    } else {
                        ScheduleCard(schedule = schedule)
                    }
                }
            }

            // Delete button
            IconButton(
                onClick = onDelete
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete schedule",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Wrapper for completed schedules with strikethrough styling.
 */
@Composable
private fun CompletedScheduleCard(
    schedule: Schedule,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Title with strikethrough
            Text(
                text = schedule.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Time with strikethrough
            Text(
                text = schedule.time.format(DateTimeFormatter.ofPattern("hh:mm a")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textDecoration = TextDecoration.LineThrough
            )
            
            // Description (if not empty)
            if (schedule.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = schedule.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    textDecoration = TextDecoration.LineThrough
                )
            }
        }
    }
}

/**
 * Empty state displayed when there are no schedules or no results match filters.
 */
@Composable
private fun EmptyState(
    hasFilters: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasFilters) "No schedules found" else "No schedules yet",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasFilters) {
                "Try adjusting your search or filters"
            } else {
                "Tap the + button to create a new schedule"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
