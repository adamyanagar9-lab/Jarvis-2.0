# JARVIS Study Mode — Social App Blocking 02

## Added
- User-selectable blocking for installed supported apps: Instagram, YouTube, Facebook, Snapchat, X, Reddit, and Discord.
- App blocking is OFF by default and must be explicitly enabled from Study Mode.
- The app checks that the user has enabled JARVIS Accessibility in Android Settings before enabling blocking.
- The existing accessibility service checks foreground app changes and opens a JARVIS focus screen only for packages the user selected.
- The focus screen offers a route back to Study Mode and an immediate **End Focus and Unblock** action.
- Selected packages and the enabled state are stored locally in app-private preferences.

## Safety and limits
- This does not uninstall, disable, or modify other apps; it interrupts opening them while enabled.
- Android Accessibility access is powerful. The user must enable it manually, and app blocking remains separately OFF until explicitly switched on.
- The initial supported-app list is fixed to common social apps. Apps not in that list are not blocked in this update.
- Android/MIUI background-activity restrictions may affect how reliably the block screen appears; device testing is required.
- This is not a tamper-proof parental-control system. The user can stop blocking from the focus screen or Study Mode.

## Verification
- AndroidManifest.xml and accessibility_service_config.xml parsed successfully.
- Gradle/Kotlin compilation was attempted with the wrapper, but the required Gradle 8.11.1 distribution was unavailable because services.gradle.org could not be reached. Compilation and device behavior are therefore unverified.
