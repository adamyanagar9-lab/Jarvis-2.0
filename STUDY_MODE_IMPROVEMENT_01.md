# JARVIS Study Mode — Improvement 01

Added a dedicated Study Mode screen reachable from the home screen.

## Included
- Offline 25-minute focus timer with pause, resume, reset, and completion notice.
- Flowchart creation using a title and one step per line.
- Local persistence for saved flowcharts using app-private preferences.
- Read-only flowchart viewing with numbered steps.
- Study assistant guidance to use the existing JARVIS chat for explanations, revision notes, and question help.

## Not included yet
- Blocking selected social-media apps. Android requires explicit user-approved access and a carefully designed interruption/exit flow; this update does not claim to block apps.
- Direct AI chat integration inside this screen.

## Verification
- AndroidManifest.xml and activity_main_content.xml parsed successfully.
- Gradle/Kotlin compilation could not run because the Gradle distribution was not cached and network access to services.gradle.org was unavailable.
- Device testing remains pending.
