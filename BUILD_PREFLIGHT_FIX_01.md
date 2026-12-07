# Build Preflight & Android Service Fix 01

This update fixes a Kotlin Gradle plugin version mismatch: the serialization plugin now matches the Kotlin Android plugin version from the version catalog (2.0.21).

The GitHub Actions workflow now runs a dependency-free project preflight before Gradle, runs unit tests, and then assembles the debug APK. The existing JDK 17, Android SDK 35, Gradle wrapper and Gradle cache setup remain in place. A build-only Firebase placeholder is still used only when no `GOOGLE_SERVICES_JSON` repository secret is configured; Firebase-backed runtime features require the real Firebase configuration.

Android 14+ special-use foreground services now declare their required subtype properties. The agent service is promoted to foreground immediately after a normal start request, uses `ContextCompat.startForegroundService`, and no longer remains sticky when it receives no task.

## Verification performed

- Python project preflight and Android XML parsing.
- Gradle wrapper shell syntax.
- ZIP integrity after packaging.

## Not verified here

A real Gradle compilation, unit-test execution, APK installation, microphone/background restrictions, and device behavior still require GitHub Actions and an Android device. The local environment could not download Gradle because `services.gradle.org` was unreachable.
