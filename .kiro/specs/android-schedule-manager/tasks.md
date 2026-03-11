# Implementation Plan: Android Schedule Manager

## Overview

This implementation plan breaks down the Android Schedule Manager application into discrete coding tasks following MVVM architecture with Jetpack Compose, Room database, and Material Design 3. The application will be built incrementally, starting with core infrastructure, then data layer, UI components, and finally advanced features like notifications and data import/export.

## Tasks

- [x] 1. Set up project structure and dependencies
  - Create Android project with Kotlin and Jetpack Compose
  - Configure build.gradle files with all required dependencies (Compose, Room, Hilt, WorkManager, Navigation)
  - Set minSdkVersion to 24 and targetSdkVersion to 34
  - Configure Hilt for dependency injection
  - Set up package structure following MVVM architecture
  - _Requirements: 17.1, 17.2, 19.1_

- [ ] 2. Implement data models and database layer
  - [x] 2.1 Create domain models and enums
    - Implement Schedule, Category, Priority, RecurrencePattern data classes
    - Create CompletionStatus and ThemeMode enums
    - _Requirements: 1.1, 1.6, 1.7, 10.2, 11.1, 12.1_

  - [x] 2.2 Create Room database entities
    - Implement ScheduleEntity with all fields and foreign key relationships
    - Implement CategoryEntity with color support
    - Create TypeConverters for LocalDate and LocalTime
    - _Requirements: 16.2, 16.3, 16.5_

  - [x] 2.3 Create DAOs with query methods
    - Implement ScheduleDao with CRUD operations and filtering queries
    - Implement CategoryDao with CRUD operations
    - Add queries for date-based filtering, search, and recurring schedule management
    - _Requirements: 3.3, 3.4, 8.2, 12.5, 12.6, 16.1_

  - [x] 2.4 Create AppDatabase and configure Room
    - Implement AppDatabase class with entity declarations
    - Configure database builder with type converters
    - _Requirements: 16.1, 16.4_

- [ ] 3. Implement repository layer
  - [x] 3.1 Create ScheduleRepository implementation
    - Implement all schedule CRUD operations
    - Add filtering, search, and date range query methods
    - Implement recurring schedule generation logic (up to 1 year or end date)
    - Add methods for marking schedules complete
    - _Requirements: 1.8, 3.1, 3.4, 5.3, 6.2, 7.2, 8.2, 12.3, 12.4_

  - [x] 3.2 Create CategoryRepository implementation
    - Implement category CRUD operations
    - Add method to uncategorize schedules when category is deleted
    - _Requirements: 10.2, 10.3, 10.4, 10.5, 10.6_

  - [x] 3.3 Create PreferencesRepository for app settings
    - Implement DataStore for theme preference storage
    - Add methods to save and retrieve theme mode
    - _Requirements: 11.2, 11.4_

- [x] 4. Set up dependency injection with Hilt
  - Create DatabaseModule providing AppDatabase, DAOs
  - Create RepositoryModule providing repository implementations
  - Configure Application class with @HiltAndroidApp
  - _Requirements: 19.5_

- [ ] 5. Implement Material Design 3 theme
  - [x] 5.1 Create theme configuration
    - Implement Color.kt with Material You dynamic color scheme
    - Implement Type.kt with Material Design 3 typography scale
    - Create Theme.kt with light and dark theme support
    - _Requirements: 11.3, 11.5, 18.1, 18.2, 18.4_

  - [x] 5.2 Create reusable UI components
    - Implement ScheduleCard composable with priority indicator and category color
    - Implement CategoryChip composable
    - Implement PriorityIndicator composable
    - _Requirements: 2.4, 2.5, 3.5, 18.3_

- [ ] 6. Implement Dashboard screen
  - [x] 6.1 Create DashboardViewModel
    - Implement UI state management with StateFlow
    - Add method to load today's schedules filtered by current date
    - Add methods for marking schedules complete and deleting schedules
    - _Requirements: 2.1, 2.2, 2.3, 7.2_

  - [x] 6.2 Create DashboardScreen composable
    - Implement UI displaying today's schedules sorted by time
    - Add schedule cards with title, time, priority, and category
    - Implement checkbox for marking schedules complete
    - Add swipe-to-delete or delete button functionality
    - Add FAB for creating new schedules
    - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.5, 7.1, 7.3, 15.4, 15.5_

  - [x] 6.3 Write unit tests for DashboardViewModel
    - Test loading today's schedules
    - Test marking schedules complete
    - Test delete functionality
    - _Requirements: 2.2, 7.2_

- [ ] 7. Implement Schedule List screen
  - [x] 7.1 Create ScheduleListViewModel
    - Implement UI state with schedules, filters, and search query
    - Add method to load all schedules
    - Implement search functionality with real-time filtering
    - Implement filter logic for date range, priority, category, and completion status
    - _Requirements: 3.1, 3.3, 3.4, 8.2, 8.4_

  - [x] 7.2 Create ScheduleListScreen composable
    - Implement RecyclerView/LazyColumn displaying all schedules
    - Add search bar with real-time filtering
    - Implement filter UI with chips for priority, category, and status
    - Add date range picker for filtering
    - Display schedule cards with all attributes
    - Add FAB for creating new schedules
    - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 8.1, 8.3, 8.4, 8.5, 15.4, 15.5_

  - [x] 7.3 Write unit tests for ScheduleListViewModel
    - Test search functionality
    - Test filter combinations
    - Test real-time updates
    - _Requirements: 3.4, 8.2, 8.4_

- [ ] 8. Implement Calendar View screen
  - [x] 8.1 Create CalendarViewModel
    - Implement UI state with current month, selected date, and schedules
    - Add method to load schedules for a month
    - Add method to get dates with schedules for visual indicators
    - Implement date selection logic
    - _Requirements: 4.1, 4.2, 4.3_

  - [x] 8.2 Create CalendarScreen composable
    - Implement CalendarView component with month navigation
    - Add visual indicators for dates containing schedules
    - Highlight current date
    - Display schedules for selected date below calendar
    - Add FAB for creating new schedules
    - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 15.4, 15.5_

  - [x] 8.3 Write unit tests for CalendarViewModel
    - Test month loading
    - Test date selection
    - Test schedule filtering by date
    - _Requirements: 4.3_

- [ ] 9. Implement Schedule Form screen
  - [x] 9.1 Create ScheduleFormViewModel
    - Implement UI state with all schedule fields and validation errors
    - Add methods to update each field (title, description, date, time, priority, category)
    - Implement form validation (title required, max lengths, date/time validation)
    - Add save method that inserts or updates schedule
    - Implement recurring schedule logic with end date
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.8, 1.9, 1.10, 5.2, 5.3, 12.1, 12.2, 12.3_

  - [x] 9.2 Create ScheduleFormScreen composable
    - Implement form UI with text fields for title and description
    - Add date picker dialog for date selection
    - Add time picker dialog for time selection
    - Implement priority selection dropdown or radio buttons
    - Implement category selection dropdown
    - Add recurrence pattern selection with end date picker
    - Display validation errors inline
    - Add save and cancel buttons
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.9, 5.1, 5.2, 5.4, 12.1, 12.2_

  - [x] 9.3 Implement edit mode for existing schedules
    - Load schedule data when scheduleId is provided
    - Pre-fill form fields with existing data
    - Handle recurring schedule edit options (this instance, all future, all instances)
    - _Requirements: 5.1, 5.2, 5.3, 5.4, 12.5_

  - [x] 9.4 Write unit tests for ScheduleFormViewModel
    - Test form validation logic
    - Test save functionality
    - Test recurring schedule generation
    - _Requirements: 1.9, 1.10, 12.3_

- [ ] 10. Implement Settings screen with category management
  - [x] 10.1 Create SettingsViewModel
    - Implement UI state with theme mode and categories
    - Add methods to load and update theme preference
    - Add methods for category CRUD operations
    - Implement export and import functionality
    - _Requirements: 10.1, 10.2, 10.3, 10.4, 10.5, 11.1, 11.2, 13.1, 14.1_

  - [x] 10.2 Create SettingsScreen composable
    - Implement theme selection UI (light, dark, system)
    - Create category management section with list of categories
    - Add dialog for creating/editing categories with name and color picker
    - Implement 12 predefined color options for categories
    - Add delete confirmation dialog for categories
    - Add export data button with success/error messaging
    - Add import data button with file picker
    - _Requirements: 10.1, 10.2, 10.4, 10.5, 10.6, 10.7, 11.1, 13.1, 13.5, 14.1, 14.2_

  - [x] 10.3 Write unit tests for SettingsViewModel
    - Test theme preference persistence
    - Test category CRUD operations
    - Test category deletion with schedule uncategorization
    - _Requirements: 10.6, 11.4_

- [ ] 11. Implement navigation and main activity
  - [x] 11.1 Create MainActivity with navigation setup
    - Configure Jetpack Navigation Component
    - Implement Bottom Navigation with 4 tabs (Dashboard, Schedules, Calendar, Settings)
    - Set up navigation graph with all screens
    - Handle deep linking for notification taps
    - _Requirements: 15.1, 15.2, 15.3, 19.2_

  - [x] 11.2 Implement theme switching logic
    - Observe theme preference from PreferencesRepository
    - Apply theme dynamically based on user selection
    - Handle system theme changes when in system mode
    - _Requirements: 11.2, 11.3_

- [ ] 12. Implement notification system
  - [x] 12.1 Create NotificationHelper
    - Implement notification channel creation
    - Add method to build and show notifications
    - Configure notification with schedule title and time
    - Add tap action to open app and navigate to schedule details
    - _Requirements: 9.3, 9.4_

  - [x] 12.2 Create NotificationWorker
    - Implement CoroutineWorker to handle notification display
    - Retrieve schedule data from input parameters
    - Call NotificationHelper to show notification
    - _Requirements: 9.2_

  - [x] 12.3 Create NotificationScheduler
    - Implement method to schedule notification using WorkManager
    - Calculate notification time (15 minutes before schedule)
    - Create OneTimeWorkRequest with schedule data
    - Implement cancel notification method
    - Implement reschedule notification method
    - _Requirements: 9.1, 9.2, 9.5, 9.6_

  - [x] 12.4 Integrate notifications with schedule operations
    - Schedule notification when creating new schedule
    - Cancel notification when deleting schedule
    - Reschedule notification when updating schedule time
    - _Requirements: 9.1, 9.5, 9.6_

  - [x] 12.5 Write unit tests for notification scheduling
    - Test notification time calculation
    - Test work request creation
    - Test cancellation logic
    - _Requirements: 9.2_

- [ ] 13. Implement data export functionality
  - [x] 13.1 Create ExportService
    - Implement method to collect all schedules and categories
    - Create ExportData model with version and timestamp
    - Serialize data to JSON format
    - Generate filename with timestamp (schedules_backup_YYYYMMDD_HHMMSS.json)
    - Save file to Downloads folder
    - Return file path or error
    - _Requirements: 13.1, 13.2, 13.3, 13.4, 13.5, 13.6_

  - [x] 13.2 Integrate export with SettingsViewModel
    - Call ExportService when user initiates export
    - Update UI state with export status (loading, success, error)
    - Display success message with file location
    - Display error message on failure
    - _Requirements: 13.1, 13.5, 13.6_

  - [x] 13.3 Write unit tests for ExportService
    - Test JSON serialization
    - Test filename generation
    - Test error handling
    - _Requirements: 13.2, 13.4_

- [ ] 14. Implement data import functionality
  - [x] 14.1 Create ImportService
    - Implement method to read JSON from URI
    - Validate JSON format and structure
    - Parse ExportData from JSON
    - Check for duplicate schedules (by title, date, time)
    - Insert categories and schedules into database
    - Return ImportSummary with counts
    - _Requirements: 14.2, 14.3, 14.4, 14.5, 14.6, 14.7_

  - [x] 14.2 Integrate import with SettingsViewModel
    - Open file picker when user initiates import
    - Call ImportService with selected file URI
    - Update UI state with import status
    - Display summary message with imported counts
    - Display error message for invalid files
    - _Requirements: 14.1, 14.2, 14.3, 14.4, 14.7_

  - [x] 14.3 Write unit tests for ImportService
    - Test JSON parsing
    - Test duplicate detection
    - Test error handling for invalid files
    - _Requirements: 14.3, 14.4, 14.6_

- [x] 15. Implement delete confirmation dialogs
  - Create reusable ConfirmationDialog composable
  - Integrate with schedule deletion in Dashboard, List, and Calendar screens
  - Integrate with category deletion in Settings screen
  - Handle recurring schedule deletion options (this instance, all future, all instances)
  - _Requirements: 6.1, 6.2, 6.3, 10.5, 12.6_

- [x] 16. Add completion status visual styling
  - Implement strikethrough or dimmed styling for completed schedules
  - Apply styling in ScheduleCard component
  - Ensure styling is consistent across all views
  - _Requirements: 7.3, 7.4_

- [x] 17. Configure APK build and signing
  - Create keystore for release signing
  - Configure signing config in build.gradle
  - Set up release build variant with ProGuard rules
  - Create README.md with build instructions and prerequisites
  - Test APK generation and installation
  - _Requirements: 17.1, 17.3, 17.4, 17.5_

- [x] 18. Final integration and testing checkpoint
  - Ensure all screens are properly connected via navigation
  - Verify theme switching works across all screens
  - Test complete user flows (create, edit, delete, complete schedules)
  - Test recurring schedule creation and editing
  - Test notification scheduling and display
  - Test data export and import
  - Test search and filtering
  - Verify Material Design 3 compliance
  - Ensure all tests pass, ask the user if questions arise

## Notes

- Tasks marked with `*` are optional and can be skipped for faster MVP
- Each task references specific requirements for traceability
- The implementation follows MVVM architecture with clear separation of concerns
- Jetpack Compose is used for all UI components
- Room database provides local data persistence
- Hilt manages dependency injection
- WorkManager handles notification scheduling
- All database operations are asynchronous using Kotlin Coroutines and Flow
