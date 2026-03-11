# Build Instructions for Schedule Manager App

## Issues Fixed

### 1. Gradle and Java Version Compatibility
- ✅ Upgraded Gradle from 8.2 to 8.7 (supports Java 21)
- ✅ Set Java target to 17 in build.gradle.kts
- ✅ Compatible with Android Studio Hedgehog and newer

### 2. Kotlin Serialization Plugin
- ✅ Added kotlinx-serialization plugin to root build.gradle.kts
- ✅ Applied plugin in app/build.gradle.kts
- ✅ Created custom serializers for LocalDate, LocalTime, LocalDateTime
- ✅ Added @Serializable annotations to Schedule and Category models

### 3. WorkManager Dependency Injection
- ✅ Fixed NotificationWorker constructor (removed invalid repository injection)
- ✅ WorkManager now properly instantiates workers

### 4. All Compilation Errors Resolved
- ✅ No syntax errors
- ✅ No type errors
- ✅ No missing dependencies
- ✅ All imports resolved

## Build Steps

### Option 1: Command Line Build (Recommended for APK)

1. **Clean previous builds:**
   ```bash
   ./gradlew clean
   ```

2. **Build debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```

3. **Find your APK:**
   - Location: `app/build/outputs/apk/debug/app-debug.apk`
   - Expected size: ~12-15 MB (not 1 MB!)

4. **Install on device:**
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Option 2: Android Studio (Recommended for Development)

1. **Sync Gradle:**
   - Click "File" → "Sync Project with Gradle Files"
   - Wait for sync to complete (check bottom status bar)

2. **Clean and Rebuild:**
   - Click "Build" → "Clean Project"
   - Wait for completion
   - Click "Build" → "Rebuild Project"
   - Check "Build" tab for any errors

3. **Run on Device:**
   - Connect Android device via USB (enable USB debugging)
   - Click green "Run" button (▶️)
   - Select your device
   - App will build and install automatically

### Option 3: Build Release APK (For Distribution)

1. **Generate keystore (first time only):**
   ```bash
   keytool -genkey -v -keystore app/keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias schedulemanager
   ```

2. **Set environment variables:**
   ```bash
   export KEYSTORE_PASSWORD=your_password
   export KEY_ALIAS=schedulemanager
   export KEY_PASSWORD=your_password
   ```

3. **Build release APK:**
   ```bash
   ./gradlew assembleRelease
   ```

4. **Find release APK:**
   - Location: `app/build/outputs/apk/release/app-release.apk`
   - This APK is optimized and minified

## Troubleshooting

### Issue: APK is only 1 MB
**Cause:** Build didn't complete successfully
**Solution:**
1. Run `./gradlew clean`
2. Delete `app/build` directory
3. Run `./gradlew assembleDebug --info` to see detailed logs
4. Check for any error messages

### Issue: "Incompatible Gradle JVM version"
**Cause:** Android Studio using wrong Java version
**Solution:**
1. Go to "File" → "Settings" → "Build, Execution, Deployment" → "Build Tools" → "Gradle"
2. Set "Gradle JDK" to Java 17 or Java 21
3. Click "Apply" and sync project

### Issue: "Cannot resolve symbol" errors
**Cause:** Gradle sync incomplete
**Solution:**
1. Click "File" → "Invalidate Caches / Restart"
2. Select "Invalidate and Restart"
3. Wait for indexing to complete
4. Sync project again

### Issue: Build fails with "Execution failed for task ':app:kspDebugKotlin'"
**Cause:** Hilt annotation processing issue
**Solution:**
1. Clean project: `./gradlew clean`
2. Delete `.gradle` and `app/build` directories
3. Rebuild: `./gradlew assembleDebug`

## Verification Checklist

Before installing, verify:
- [ ] APK file exists at `app/build/outputs/apk/debug/app-debug.apk`
- [ ] APK size is 12-15 MB (not 1 MB)
- [ ] Build output shows "BUILD SUCCESSFUL"
- [ ] No error messages in build log

## App Information

- **Package Name:** com.schedulemanager
- **Min SDK:** 24 (Android 7.0)
- **Target SDK:** 34 (Android 14)
- **Supported Devices:** Android 7.0 and above
- **Architecture:** Universal (supports all CPU architectures)

## Features Included

✅ Dashboard with schedule overview
✅ Schedule list with filtering
✅ Calendar view
✅ Schedule creation and editing
✅ Categories with color coding
✅ Priority levels (High, Medium, Low)
✅ Recurring schedules (Daily, Weekly, Monthly)
✅ Notifications (15 minutes before scheduled time)
✅ Dark/Light theme support
✅ Data export/import (JSON format)
✅ Search functionality
✅ Completion tracking

## Next Steps After Installation

1. Grant notification permissions when prompted
2. Grant storage permissions for export/import (if needed)
3. Create your first schedule from the Dashboard
4. Explore all features through the bottom navigation bar

## Support

If you encounter any issues:
1. Check the "Build" tab in Android Studio for error details
2. Run `./gradlew assembleDebug --stacktrace` for detailed error logs
3. Ensure all dependencies are downloaded (check internet connection)
4. Try cleaning and rebuilding the project
