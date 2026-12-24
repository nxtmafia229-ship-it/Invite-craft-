# InviteCraft

InviteCraft is an Android invitation-card maker built with Kotlin and Jetpack Compose. It provides occasion-based templates, an editable invitation canvas, local drafts, and image export/sharing.

## Current product scope
- Browse invitation templates by occasion and preview a design.
- Enter event details and edit invitation text on the canvas.
- Work with editable text layers and typography controls.
- Save drafts locally, reopen them, and continue editing.
- Export invitation images as PNG or JPEG.
- Share an exported invitation through Android's native share sheet.
- Support Hindi and English template content.

The repository represents an actively developed app, not a published Play Store release. Validate feature behavior on physical devices before release.

## Tech stack
- Kotlin, Android Gradle Plugin, Gradle Kotlin DSL
- Jetpack Compose and Material 3
- Navigation Compose
- Room for local draft persistence
- Kotlin coroutines
- JUnit, Robolectric, and Compose UI testing

## Requirements
- Android Studio with a compatible Android SDK.
- JDK 17 for the Gradle build.
- Android SDK Platform 37 (as configured by the current project).
- An Android device or emulator for manual validation.

Current minSdk is 24 and targetSdk is 37. The Gradle wrapper uses Gradle 9.3.1.

## Build and test

macOS/Linux:
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Windows:
```bat
gradlew.bat :app:testDebugUnitTest
gradlew.bat :app:assembleDebug
```

The debug APK is normally produced at app/build/outputs/apk/debug/app-debug.apk.

## Android application ID

The current application ID is com.aistudio.invitecraft.vrmqtx. Treat it as provisional until the owner confirms the final Play Store identity. Changing it after publishing creates a different Android app identity and affects update continuity.

## Configuration and secrets

The Google Services Gradle plugin is configured to warn when google-services.json is absent. Firebase dependencies are declared in the version catalog, but the current app module does not enable Firebase product dependencies. Do not commit credentials or API keys.

The root .env.example contains only a commented Gemini key placeholder. It is not evidence that Gemini API functionality is implemented.

## Project status

- The project owner has exercised V1 flows and core editing/export/draft functionality.
- The owner has reported a successful AI Studio test/build run; TASK.md distinguishes owner-reported results from independently verified results.
- GitHub Actions CI is configured to run unit tests and assemble the debug APK on pushes to main and pull requests targeting main.

## Contributing

Keep changes focused, add or update tests for behavior changes, and run the build/test commands above. Do not commit signing keys, generated APKs, API credentials, or local environment files.
