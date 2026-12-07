# Voice Feature Navigation 01

Added a narrow local command router to `ConversationalAgentService` for explicit module-opening phrases. Supported forms include `open`, `show`, `launch`, `go to`, and `start` followed by a module name.

Supported modules: Study Mode, Gaming Mode, Movie Mode, Memory Vault, Automation Routines, Tools Hub, Custom Skills, Reliability & Privacy, and Permissions.

The router intentionally requires an explicit navigation verb and known destination. Requests such as “help me study” are not intercepted. Navigation is handled locally and does not consume an AI request. The app still relies on Android's activity-start policy; if the OS blocks a background activity launch, the service reports that the screen can be opened from the home screen.

No new permissions, paid APIs, or APK build steps were added.
