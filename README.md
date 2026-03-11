# Schedule Manager - Android Application

An Android schedule management application built with Kotlin, Jetpack Compose, and Material Design 3.

## Features

- Create, edit, and delete schedules with detailed information
- Multiple viewing modes: Dashboard, List view, and Calendar view
- Push notifications for upcoming schedules
- Recurring schedule support (daily, weekly, monthly)
- Category management with color coding
- Dark mode support with Material You theming
- Data export/import via JSON
- Local data persistence using Room database
- Search and filter capabilities

## Technology Stack

- **Language**: Kotlin
- **Minimum SDK**: API 24 (Android 7.0)
- **Target SDK**: API 34 (Android 14)
- **Architecture**: MVVM (Model-View-ViewModel)
- **UI Framework**: Jetpack Compose with Material Design 3
- **Database**: Room Persistence Library
- **Dependency Injection**: Hilt
- **Asynchronous Operations**: Kotlin Coroutines + Flow
- **Notifications**: WorkManager
- **Navigation**: Jetpack Navigation Component

## Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17 or later
- Android SDK with API 34
- Gradle 8.2 or later

## Build Instructions

### 1. Clone the repository

```bash
git clone <repository-url>
cd ScheduleManager
```

### 2. Open in Android Studio

- Launch Android Studio
- Select "Open an Existing Project"
- Navigate to the project directory and select it

### 3. Sync Gradle

Android Studio will automatically sync Gradle dependencies. If not, click:
- File → Sync Project with Gradle Files

### 4. Build the project

#### Debug Build
```bash
./gradlew assembleDebug
```

The APK will be generated at: `app/build/outputs/apk/debug/app-debug.apk`

#### Release Build
```bash
./gradlew assembleRelease
```

The APK will be generated at: `app/build/outputs/apk/release/app-release.apk`

### 5. Install on Device/Emulator

#### Via Android Studio
- Click the "Run" button (green play icon)
- Select your target device or emulator

#### Via ADB
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```
com.schedulemanager
├── data
│   ├── local
│   │   ├── entity       # Room database entities
│   │   ├── dao          # Data Access Objects
│   │   └── database     # Database configuration
│   ├── repository       # Repository implementations
│   └── model            # Domain models
├── ui
│   ├── dashboard        # Dashboard screen
│   ├── schedulelist     # Schedule list screen
│   ├── calendar         # Calendar view screen
│   ├── scheduleform     # Schedule form screen
│   ├── settings         # Settings screen
│   ├── components       # Reusable UI components
│   └── theme            # Material Design 3 theme
├── notification         # Notification components
├── util                 # Utility classes
└── di                   # Dependency injection modules
```

## Configuration

### Signing Configuration (for Release Builds)

To create a signed release APK:

1. Generate a keystore:
```bash
keytool -genkey -v -keystore schedule-manager.keystore -alias schedule-manager -keyalg RSA -keysize 2048 -validity 10000
```

2. Add signing configuration to `app/build.gradle.kts`:
```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("path/to/schedule-manager.keystore")
            storePassword = "your-store-password"
            keyAlias = "schedule-manager"
            keyPassword = "your-key-password"
        }
    }
    
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // ... other configurations
        }
    }
}
```

## Testing

### Run Unit Tests
```bash
./gradlew test
```

### Run Instrumented Tests
```bash
./gradlew connectedAndroidTest
```

## License

[Add your license information here]

## Contributing

[Add contribution guidelines here]
