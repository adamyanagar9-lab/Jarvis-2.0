# JARVIS Gaming Mode — Update 01

## Included
- A Gaming Mode entry on the main screen.
- Detects installed launcher apps that Android marks as games.
- Lets the user select and remember a game locally.
- Launches the selected game directly.
- Provides an optional shortcut to Android's game settings when the device exposes them.
- Explains realistic performance limits and safe manual optimizations.

## Android limitations
A regular third-party Android app cannot force-stop every other app or guarantee extra CPU/GPU performance. This update does not pretend to do either. The user can close unused apps manually and use any OEM-provided Game Turbo/Game Space feature.

## Verification
ZIP archive integrity and XML parsing are checked when packaging. Android compilation/device behavior require a real Android Gradle build and device test.

## Movie Mode (included in this combined update)
- Adds a Movie Mode screen to the main dashboard.
- Requests Android notification-policy access explicitly.
- Enables Do Not Disturb only after the user grants access.
- Saves the previous interruption filter and offers a restore action.
- Clearly warns that Android DND may silence calls, alarms, and other alerts depending on the user's system configuration.
