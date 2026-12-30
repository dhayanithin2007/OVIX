# OVIX — Omni Virtual Intelligence X

Android-first, JARVIS-inspired assistant MVP built with Kotlin and Jetpack Compose.

## Included in this source version
- Futuristic dashboard and voice/chat interface
- Android SpeechRecognizer tap-to-talk and Android TextToSpeech replies
- Offline commands for time, date, battery, Android Settings, greetings and help
- Optional OpenAI-compatible cloud chat endpoint, configured inside Setup
- API key stored with AndroidX EncryptedSharedPreferences backed by Android Keystore
- Room database for local conversation persistence
- Basic local reminder scheduling and notification receiver
- GitHub Actions workflow to attempt a debug APK build

## Build
1. Install Android Studio and JDK 17.
2. Open this repository as an Android project.
3. Allow Gradle to download dependencies and sync.
4. Run on an Android 8.0+ device (API 26+).

## Configure cloud AI
Open **SETUP**, enter an OpenAI-compatible API base URL (default `https://api.openai.com/v1`), model name, and your own API key. No API key is included in this repository. Cloud prompts are sent to the provider you configure. Never commit your key.

## Current limitations
- Always-on “Hey OVIX” is not implemented. Speech recognition is tap-to-talk only.
- Room persistence is present, but memory search and summarization are not exposed in the UI.
- Reminder notification behavior and exact-alarm permissions need device testing.
- Flashlight control, accessibility automation, research agent and file agent are not implemented.
- This source has not yet been compiled or device-tested. The Actions workflow is intended to run a build; no successful build is claimed.
- No signed release APK is included.

## Privacy and safety
OVIX does not silently send messages, place calls, access private files, or operate other apps. Cloud AI is optional. Sensitive device actions should require explicit confirmation.
