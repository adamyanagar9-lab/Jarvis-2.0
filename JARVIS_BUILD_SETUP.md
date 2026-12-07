# JARVIS / Panda Android build setup

## GitHub Actions debug APK

The workflow at `.github/workflows/android-debug.yml` builds a debug APK on pushes to
`main`, `master`, or `android-project`, on relevant pull requests, or when manually
started from the Actions tab.

It uses JDK 17, Android SDK 35, the Gradle wrapper, Gradle dependency/build caching,
and cancels older in-progress builds for the same branch. It builds only `assembleDebug`;
it does not increment the app version or run a release build.

## Firebase configuration (optional for compiling)

The workflow can build without any repository secrets. If `GOOGLE_SERVICES_JSON` is
provided, it uses the real Firebase configuration for package `com.blurr.voice`.
If the secret is absent, it generates a clearly marked build-only placeholder so
GitHub Actions can compile and package the APK without stopping at the Google Services
Gradle task.

**Important:** An APK built with the placeholder is for build/install testing only.
Firebase-backed sign-in, cloud memory/sync, Remote Config, analytics and other Firebase
features will not connect to your Firebase project until you add the real
`GOOGLE_SERVICES_JSON` repository secret. Never put private API keys in the repository.

Do not commit Firebase configuration or private API keys to the repository. Gemini,
Tavily, Mem0, Picovoice and other runtime credentials can be configured separately;
they are not required just to compile the APK.

## Downloading the APK

When the workflow succeeds, open that run in GitHub Actions, scroll to **Artifacts**,
and download `JARVIS-debug-apk`. The APK is a debug build for testing, not a signed
Play Store release.

## Build-time optimizations

- `gradle/actions/setup-gradle@v4` caches Gradle distributions and dependency artifacts.
- Gradle build cache and parallel task execution are enabled.
- The workflow only runs for app/build-related changes (or manual dispatch).
- Concurrent older builds for the same branch are cancelled.
- Debug builds do not trigger the existing release version-increment task.
