# Reliability, Privacy & Performance 01

Added a local Reliability Center accessible from the main screen.

- Displays app/Android version, battery level, available system RAM, app heap use, and available internal storage.
- Reports network transport and key permission states (microphone, notifications, overlay, accessibility, notification listener).
- Refreshes when opened/resumed; no continuous background monitoring.
- Optional Android share sheet exports a deliberately limited diagnostic report. It does not include account identifiers, location, contacts, messages, saved memories, or API keys, and it is never uploaded automatically.
- Adds ACCESS_NETWORK_STATE for the connection-type check.

The screen is informational. It does not claim to clear other apps, boost CPU/GPU performance, or bypass Android background limits.

Validation performed: ZIP integrity, manifest/layout XML parsing, and Gradle wrapper shell syntax. Android compilation/device testing remain unverified.
