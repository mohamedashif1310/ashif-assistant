# Android Schedule Manager - Setup Guide

## Prerequisites

- Android Studio (any recent version)
- Java 8 or higher (Java 11+ recommended)
- Android SDK API 34

## Step 1: Configure Java Version in Android Studio

1. Open Android Studio
2. Go to **File → Project Structure**
3. Select **SDK Location** on the left
4. Under "JDK location", click the dropdown
5. Select your Java installation (Java 8 or higher)
6. Click **OK**

## Step 2: Sync Gradle

1. Open the project in Android Studio
2. Wait for initial indexing to complete
3. Click **File → Sync Project with Gradle Files**
4. Wait for sync to complete (may take 2-5 minutes)

## Step 3: Fix Gradle Issues (if any)

If you see Gradle errors:

1. Click **File → Invalidate Caches**
2. Select "Invalidate and Restart"
3. Android Studio will restart
4. Wait for re-indexing

## Step 4: Set Up Emulator or Device

### Option A: Android Emulator
1. Click **Device Manager** (phone icon in toolbar)
2. Click **Create Device**
3. Select "Pixel 6" or similar
4. Choose **Android 14 (API 34)**
5. Click **Finish**
6. Click the green play button to start emulator

### Option B: Physical Device
1. Connect Android phone via USB
2. Enable Developer Mode: Settings → About → tap Build Number 7 times
3. Enable USB Debugging: Settings → Developer Options → USB Debugging
4. Allow USB debugging when prompted on phone

## Step 5: Run the App

1. Click the green **Run ▶️** button in the toolbar
2. Select your device/emulator
3. Click **OK**
4. Wait for build and installation (2-3 minutes first time)
5. App launches automatically

## Troubleshooting

### "Gradle sync failed"
- File → Invalidate Caches → Restart
- Delete `.gradle` folder in project root
- Try sync again

### "No devices found"
- Start the emulator first
- Or connect USB device and enable USB debugging

### "Build failed - Java version"
- Ensure Java 8+ is installed
- File → Project Structure → SDK Location → set correct JDK path

### "App crashes on launch"
- Check Logcat: View → Tool Windows → Logcat
- Look for red error messages
- Common issues: missing permissions, database errors

### "Gradle daemon error"
- Open Terminal in Android Studio
- Run: `./gradlew clean build`
- Wait for completion

## Features to Test

Once app is running:

1. **Dashboard** - View today's schedules
2. **Add Schedule** - Click FAB to create new schedule
3. **Schedule List** - View all schedules with search/filter
4. **Calendar** - View schedules by date
5. **Settings** - Change theme, manage categories
6. **Export/Import** - Backup and restore data

## Build APK for Distribution

To create a release APK:

```bash
./gradlew assembleRelease
```

APK location: `app/build/outputs/apk/release/app-release.apk`

## Support

If issues persist:
1. Check Android Studio version (should be 2023.1 or later)
2. Ensure SDK API 34 is installed
3. Try creating a new emulator with Android 14
4. Restart Android Studio completely
