# OVIX — Omni Virtual Intelligence X

Android-first, JARVIS-inspired assistant MVP built with Kotlin and Jetpack Compose for VEXORIANT.

## Included
- Futuristic dashboard and voice/chat interface
- Android SpeechRecognizer tap-to-talk and Android TextToSpeech replies
- Offline commands for time, date, battery, Android Settings, greetings and help
- Permission-gated flashlight on/off voice commands
- Optional OpenAI-compatible cloud chat endpoint, configured inside Setup
- API key stored with AndroidX EncryptedSharedPreferences backed by Android Keystore
- Room database for local conversation persistence
- Basic local reminder scheduling and notification receiver
- GitHub Actions workflow to build and upload a debug APK artifact

## Build
1. Install Android Studio and JDK 17.
2. Open this repository as an Android project.
3. Allow Gradle to download dependencies and sync.
4. Run on an Android 8.0+ device (API 26+).

## Configure cloud AI
Open **SETUP**, enter an OpenAI-compatible API base URL (default `https://api.openai.com/v1`), model name, and your own API key. No API key is included in this repository. Cloud prompts are sent to the provider you configure. Never commit your key.

## Current limitations
- Always-on “Hey OVIX” is not implemented. Speech recognition is tap-to-talk only.
- Room persistence is present, but memory search, summarization, and retention controls are not exposed in the UI.
- Flashlight commands are implemented but need permission-flow and physical-device testing.
- Reminder notification behavior and exact-alarm permissions need device testing.
- Accessibility automation, live research agent, and file agent are not implemented.
- CI is configured to build a debug APK and upload it as an artifact; a successful build is not claimed until the workflow passes.
- No signed release APK is included.

## Privacy and safety
OVIX does not silently send messages, place calls, access private files, or operate other apps. Cloud AI is optional. Sensitive device actions should require explicit confirmation. File access should be user-selected through Android's document picker.
