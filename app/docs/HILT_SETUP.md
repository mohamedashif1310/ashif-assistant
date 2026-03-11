# Hilt Dependency Injection Setup

## Overview

This document describes the Hilt dependency injection configuration for the Android Schedule Manager application. Hilt is fully configured and ready to use throughout the application.

## Configuration Files

### 1. Application Class

**File**: `app/src/main/java/com/schedulemanager/ScheduleManagerApplication.kt`

```kotlin
@HiltAndroidApp
class ScheduleManagerApplication : Application()
```

The application class is annotated with `@HiltAndroidApp`, which triggers Hilt's code generation and sets up the application-level dependency container.

**Registered in**: `app/src/main/AndroidManifest.xml`
```xml
<application android:name=".ScheduleManagerApplication" ...>
```

### 2. Database Module

**File**: `app/src/main/java/com/schedulemanager/di/DatabaseModule.kt`

Provides:
- `AppDatabase` - Room database instance (Singleton)
- `ScheduleDao` - Data access object for schedules
- `CategoryDao` - Data access object for categories

All database-related dependencies are scoped as Singletons to ensure a single instance throughout the app lifecycle.

### 3. Repository Module

**File**: `app/src/main/java/com/schedulemanager/di/RepositoryModule.kt`

Binds repository interfaces to their implementations:
- `ScheduleRepository` → `ScheduleRepositoryImpl`
- `CategoryRepository` → `CategoryRepositoryImpl`
- `PreferencesRepository` → `PreferencesRepositoryImpl`

Uses `@Binds` annotation for efficient binding of interfaces to implementations.

## Repository Implementations

All repository implementations use constructor injection with `@Inject`:

1. **ScheduleRepositoryImpl**: Injects `ScheduleDao` and `CategoryDao`
2. **CategoryRepositoryImpl**: Injects `CategoryDao`
3. **PreferencesRepositoryImpl**: Injects `@ApplicationContext Context` (Singleton)

## Build Configuration

### Project-level build.gradle.kts

```kotlin
plugins {
    id("com.google.dagger.hilt.android") version "2.48" apply false
    id("com.google.devtools.ksp") version "1.9.20-1.0.14" apply false
}
```

### App-level build.gradle.kts

```kotlin
plugins {
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

dependencies {
    // Hilt
    implementation("com.google.dagger:hilt-android:2.48")
    ksp("com.google.dagger:hilt-android-compiler:2.48")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")
    
    // Hilt Testing
    androidTestImplementation("com.google.dagger:hilt-android-testing:2.48")
    kspAndroidTest("com.google.dagger:hilt-android-compiler:2.48")
}
```

## Testing Setup

### Custom Test Runner

**File**: `app/src/androidTest/java/com/schedulemanager/HiltTestRunner.kt`

A custom test runner that replaces the application with `HiltTestApplication` for instrumented tests.

**Configured in**: `app/build.gradle.kts`
```kotlin
defaultConfig {
    testInstrumentationRunner = "com.schedulemanager.HiltTestRunner"
}
```

### Hilt Dependency Injection Test

**File**: `app/src/androidTest/java/com/schedulemanager/di/HiltDependencyInjectionTest.kt`

Instrumented test that verifies:
- AppDatabase injection
- DAO accessibility through database
- Repository injection (all three repositories)
- Application context availability

## Usage in ViewModels

To use Hilt in ViewModels, annotate the ViewModel class with `@HiltViewModel` and use constructor injection:

```kotlin
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {
    // ViewModel implementation
}
```

## Usage in Composables

To inject ViewModels in Composable functions:

```kotlin
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel()
) {
    // Composable implementation
}
```

## Verification

All Hilt configuration files have been verified:
- ✅ No compilation errors
- ✅ Application class properly annotated
- ✅ Modules correctly configured
- ✅ Repository implementations use constructor injection
- ✅ Test infrastructure in place

## Requirements Satisfied

This implementation satisfies **Requirement 19.5**:
- Dependency injection configured for ViewModel creation
- Repository interfaces bound to implementations
- Database and DAO instances provided as singletons
- Application class configured with @HiltAndroidApp

## Next Steps

The Hilt setup is complete and ready for use. ViewModels can now be created with `@HiltViewModel` annotation and will automatically receive their dependencies through constructor injection.
