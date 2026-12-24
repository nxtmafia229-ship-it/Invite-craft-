# InviteCraft — Engineering Memory

This file records stable repository facts and decisions. Update it when architecture or build configuration changes. Never store credentials, signing passwords, API keys, or personal data here.

## Repository identity
- Repository: nxtmafia229-ship-it/Invite-craft-
- Root Gradle project: InviteCraft
- Android module: :app
- Kotlin namespace: com.example
- Current application ID: com.aistudio.invitecraft.vrmqtx (provisional; do not change without an explicit product/release decision).

## Build configuration
- Android Gradle Plugin: 9.1.1
- Gradle wrapper: 9.3.1
- Kotlin: 2.4.21
- Compile SDK: 37
- Target SDK: 37
- Minimum SDK: 24
- Java source/target compatibility: 11
- CI runtime: JDK 17
- App version: code 1, name 1.0
- Compose UI test resources are included in local unit tests through Android resource-enabled test options.

Primary commands:
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Architecture map
- com.example.ui: Compose application shell, navigation, screens, reusable components, and studio session UI.
- com.example.model: invitation template, occasion, editable text-layer, and date/time formatting models.
- com.example.data: template repository and local draft persistence.
- com.example.data.local: Room database, DAO, entity, repository, JSON codec, and migration.
- com.example.export: bitmap renderer and Android MediaStore/FileProvider export/share implementation.

## Persistence
Room database: invitecraft_studio.db.
- Entity/table: DraftEntity / invitation_drafts.
- Current database version: 2.
- Migration present: MIGRATION_1_2.
- Drafts store template/occasion identifiers, title, language code, serialized text layers, timestamps, and event date/time settings.
- Draft listing is ordered by most recently updated.

## Export and sharing
- PNG/JPEG output is rendered through InvitationBitmapRenderer.
- Gallery export writes through MediaStore; API 24–28 uses the legacy external-storage permission path.
- Sharing uses cached files exposed through AndroidX FileProvider and a native ACTION_SEND chooser.
- Keep temporary share-file cleanup and MediaStore pending-row cleanup behavior covered by tests.

## Build caveats and constraints
- The Google Services plugin uses MissingGoogleServicesStrategy.WARN; the repository currently has no google-services.json. The app module does not currently enable Firebase product dependencies. Do not add a fake configuration file merely to silence the warning.
- The Secrets Gradle plugin reads .env and .env.example; keep real .env values out of version control.
- Release minification is currently disabled.
- Release signing reads the keystore path/passwords from environment configuration, with a default keystore path under the project root. Never commit the keystore or secret values.
- Do not change the application ID, SDK levels, signing configuration, or Gradle/Kotlin toolchain as part of documentation/CI-only maintenance without a separate review.
