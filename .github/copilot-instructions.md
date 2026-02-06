# hiNorthstar Android Project - Copilot Instructions

## Project Overview

This is an Android application project built with Kotlin and AndroidX. It provides a foundation for mobile app development with modern Android best practices.

## Key Project Details

- **Language**: Kotlin
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34 (Android 14)
- **Build System**: Gradle 8.1.1
- **IDE**: Android Studio / VS Code with extensions

## Project Structure

- `app/` - Main application module with all source code and resources
- `gradle/` - Gradle wrapper configuration
- `settings.gradle` - Root project settings
- `build.gradle` - Root build configuration
- `app/build.gradle` - App module build configuration

## Development Workflow

### Building
```bash
./gradlew build
```

### Running
```bash
./gradlew installDebug
```

### Cleaning
```bash
./gradlew clean
```

## Important Files

- `app/src/main/AndroidManifest.xml` - App manifest with activities and permissions
- `app/src/main/java/com/example/hinorthstar/MainActivity.kt` - Main activity
- `app/src/main/res/layout/activity_main.xml` - Main activity layout
- `app/src/main/res/values/` - Resources (strings, colors, dimensions)
- `app/build.gradle` - Dependencies and build configuration

## Dependencies

All dependencies are managed in `app/build.gradle`. Key libraries include:

- AndroidX Core KTX
- AppCompat
- Material Design
- Constraint Layout
- Compose (optional)

## Testing

Tests are located in:
- Unit tests: `app/src/test/`
- Instrumented tests: `app/src/androidTest/`

## Notes for Development

1. Always keep `app/build.gradle` synchronized with your dependencies
2. Resources (strings, colors) should be defined in `app/src/main/res/values/`
3. Use ViewBinding for activities (already configured)
4. Follow Kotlin naming conventions and Android best practices
5. Ensure minimum SDK compatibility (API 24+)

## Useful Gradle Commands

- `./gradlew tasks` - List all available tasks
- `./gradlew build --info` - Build with detailed output
- `./gradlew assemble` - Build APK
- `./gradlew lint` - Run Android lint

## VS Code Extensions Recommended

- Android Tools (mobile app development)
- Kotlin Language Support
- Gradle Extension Pack
- Debugger for Java

---

For questions or issues, refer to the Android Developer Documentation: https://developer.android.com/
