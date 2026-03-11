package com.schedulemanager.ui.scheduleform

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormScreen(
    scheduleId: Long? = null,
    onNavigateBack: () -> Unit,
    viewModel: ScheduleFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(scheduleId) {
        viewModel.loadSchedule(scheduleId)
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            viewModel.resetSaveSuccess()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (scheduleId == null) "Create Schedule" else "Edit Schedule") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title field
            OutlinedTextField(
                value = uiState.title,
                onValueChange = { viewModel.updateTitle(it) },
                label = { Text("Title *") },
                isError = uiState.validationErrors.containsKey("title"),
                supportingText = {
                    uiState.validationErrors["title"]?.let { Text(it) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Description field
            OutlinedTextField(
                value = uiState.description,
                onValueChange = { viewModel.updateDescription(it) },
                label = { Text("Description") },
                isError = uiState.validationErrors.containsKey("description"),
                supportingText = {
                    uiState.validationErrors["description"]?.let { Text(it) }
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            // Date picker
            DatePickerField(
                label = "Date *",
                date = uiState.date,
                onDateSelected = { viewModel.updateDate(it) },
                error = uiState.validationErrors["date"]
            )

            // Time picker
            TimePickerField(
                label = "Time",
                time = uiState.time,
                onTimeSelected = { viewModel.updateTime(it) }
            )

            // Priority selector
            PrioritySelector(
                selectedPriority = uiState.priority,
                onPrioritySelected = { viewModel.updatePriority(it) }
            )

            // Category selector
            CategorySelector(
                categories = uiState.categories,
                selectedCategoryId = uiState.categoryId,
                onCategorySelected = { viewModel.updateCategory(it) }
            )

            // Recurrence selector
            RecurrenceSelector(
                selectedPattern = uiState.recurrencePattern,
                endDate = uiState.recurrenceEndDate,
                onPatternSelected = { pattern, endDate ->
                    viewModel.updateRecurrence(pattern, endDate)
                },
                error = uiState.validationErrors["recurrenceEndDate"]
            )

            // Recurring edit mode selector (only for editing recurring schedules)
            if (scheduleId != null && uiState.isRecurringInstance) {
                RecurringEditModeSelector(
                    selectedMode = uiState.recurringEditMode,
                    onModeSelected = { viewModel.updateRecurringEditMode(it) }
                )
            }

            // Error message
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Save button
            Button(
                onClick = { viewModel.saveSchedule() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
fun DatePickerField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    error: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")),
        onValueChange = {},
        label = { Text(label) },
        readOnly = true,
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            TextButton(onClick = { showDialog = true }) {
                Text("Select")
            }
        }
    )

    if (showDialog) {
        DatePickerDialog(
            initialDate = date,
            onDateSelected = {
                onDateSelected(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochDay() * 24 * 60 * 60 * 1000
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    val date = LocalDate.ofEpochDay(millis / (24 * 60 * 60 * 1000))
                    onDateSelected(date)
                }
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        text = {
            DatePicker(state = datePickerState)
        }
    )
}

@Composable
fun TimePickerField(
    label: String,
    time: LocalTime,
    onTimeSelected: (LocalTime) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = time.format(DateTimeFormatter.ofPattern("hh:mm a")),
        onValueChange = {},
        label = { Text(label) },
        readOnly = true,
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            TextButton(onClick = { showDialog = true }) {
                Text("Select")
            }
        }
    )

    if (showDialog) {
        TimePickerDialog(
            initialTime = time,
            onTimeSelected = {
                onTimeSelected(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val time = LocalTime.of(timePickerState.hour, timePickerState.minute)
                onTimeSelected(time)
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        text = {
            TimePicker(state = timePickerState)
        }
    )
}

@Composable
fun PrioritySelector(
    selectedPriority: Priority,
    onPrioritySelected: (Priority) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    @OptIn(ExperimentalMaterial3Api::class)
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selectedPriority.name,
            onValueChange = {},
            readOnly = true,
            label = { Text("Priority") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            Priority.values().forEach { priority ->
                DropdownMenuItem(
                    text = { Text(priority.name) },
                    onClick = {
                        onPrioritySelected(priority)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun CategorySelector(
    categories: List<com.schedulemanager.data.model.Category>,
    selectedCategoryId: Long?,
    onCategorySelected: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedCategory = categories.find { it.id == selectedCategoryId }

    @OptIn(ExperimentalMaterial3Api::class)
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selectedCategory?.name ?: "None",
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("None") },
                onClick = {
                    onCategorySelected(null)
                    expanded = false
                }
            )
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name) },
                    onClick = {
                        onCategorySelected(category.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun RecurrenceSelector(
    selectedPattern: RecurrencePattern,
    endDate: LocalDate?,
    onPatternSelected: (RecurrencePattern, LocalDate?) -> Unit,
    error: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    @OptIn(ExperimentalMaterial3Api::class)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = selectedPattern.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Recurrence") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                RecurrencePattern.values().forEach { pattern ->
                    DropdownMenuItem(
                        text = { Text(pattern.name) },
                        onClick = {
                            onPatternSelected(pattern, endDate)
                            expanded = false
                            if (pattern != RecurrencePattern.NONE && endDate == null) {
                                showEndDatePicker = true
                            }
                        }
                    )
                }
            }
        }

        if (selectedPattern != RecurrencePattern.NONE) {
            OutlinedTextField(
                value = endDate?.format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) ?: "",
                onValueChange = {},
                label = { Text("End Date *") },
                readOnly = true,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    TextButton(onClick = { showEndDatePicker = true }) {
                        Text("Select")
                    }
                }
            )
        }
    }

    if (showEndDatePicker) {
        DatePickerDialog(
            initialDate = endDate ?: LocalDate.now().plusMonths(1),
            onDateSelected = {
                onPatternSelected(selectedPattern, it)
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false }
        )
    }
}


@Composable
fun RecurringEditModeSelector(
    selectedMode: RecurringEditMode,
    onModeSelected: (RecurringEditMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Edit Recurring Schedule",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        RecurringEditMode.values().forEach { mode ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedMode == mode,
                    onClick = { onModeSelected(mode) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when (mode) {
                            RecurringEditMode.THIS_INSTANCE -> "This instance only"
                            RecurringEditMode.ALL_FUTURE -> "This and all future instances"
                            RecurringEditMode.ALL_INSTANCES -> "All instances"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = when (mode) {
                            RecurringEditMode.THIS_INSTANCE -> "Only this occurrence will be updated"
                            RecurringEditMode.ALL_FUTURE -> "This and future occurrences will be updated"
                            RecurringEditMode.ALL_INSTANCES -> "All occurrences will be updated"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
