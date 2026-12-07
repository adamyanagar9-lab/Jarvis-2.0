# JARVIS Voice Improvement 05 — British English voice profile

## Implemented
- Added British English Google Chirp 3 HD voice choices (Charon, Orus, Fenrir).
- Changed the default cloud voice for fresh installs to `en-GB-Chirp3-HD-Charon`.
- Changed the default TTS voice used when no preference is saved to the British English Charon voice.
- Set the Google TTS language code from the selected voice locale (`en-GB` for British voices).
- Added measured cloud speech pacing (`speakingRate: 0.96`) and a slightly lower pitch (`pitch: -1.0`).
- Improved the Android offline fallback to prefer an installed British-English voice, preferring a locally available voice over a network-required voice; falls back safely to the device voice if unavailable.
- Updated the settings voice-test sentence to identify JARVIS rather than Panda.

## Important limitations
- This is a composed British-English assistant voice profile, not a clone of the Iron Man film actor or an exact reproduction of the fictional character's voice.
- High-quality Chirp playback requires a valid Google Cloud Text-to-Speech API key and network access. If unavailable, Android's installed TTS engine is used; its quality and voice inventory vary by device.
- Existing users who already selected a voice keep their saved selection. They can choose one of the new UK voices in Settings.
- POCO C55 playback has not yet been tested on-device.

## Validation
- `bash -n gradlew`: passed.
- ZIP integrity: checked after packaging.
- Android Kotlin compilation: attempted but blocked because Gradle 8.11.1 could not be downloaded in this network-restricted environment (`UnknownHostException: services.gradle.org`).
