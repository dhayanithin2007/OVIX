# OVIX roadmap

## Implemented in source
- [x] Native Android / Jetpack Compose shell
- [x] Tap-to-talk speech recognition and text-to-speech
- [x] Offline command routing for time/date/battery/settings/help
- [x] Optional OpenAI-compatible chat endpoint
- [x] API key stored with Android encrypted preferences
- [x] Room conversation persistence
- [x] Local reminder receiver
- [x] Permission-gated flashlight on/off voice commands
- [x] GitHub Actions debug APK build and artifact upload workflow

## Still open — do not advertise as complete
- [ ] Always-on wake word: requires an on-device wake-word engine, opt-in foreground service, persistent notification, battery/privacy testing, and device validation
- [ ] Memory UI, search, retention controls, and summarization (database storage exists, user-facing controls do not)
- [ ] Accessibility automation service with explicit user enablement, visible status, a narrow allowlist, and confirmation gates
- [ ] Research agent with live web retrieval, source verification, and citations
- [ ] File agent using Android Storage Access Framework, with explicit user-selected files and safe operation boundaries
- [ ] Instrumentation and unit tests on supported Android versions and vendor devices
- [ ] Signed release build and distribution review

## Verification policy
A source change is not the same as a verified feature. Flashlight commands and the CI workflow are implemented in source, but still require a successful CI build and physical-device testing. A feature is complete only after its behavior is tested on supported devices. Never claim that an APK is ready until a successful build artifact exists.
