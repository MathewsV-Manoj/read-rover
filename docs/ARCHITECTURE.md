# Read Rover architecture and build guide

This guide describes the code currently in this repository. The source files are the authoritative implementation; older source listings may not match the current tree.

## Repository layout

| Path | Purpose |
| --- | --- |
| `ReadRover-Web/index.html` | Browser app UI, reading flow, scoring, reports, and charts |
| `ReadRover-Web/manifest.json` | Installable web app metadata |
| `ReadRover-Web/sw.js` | Asset caching and offline navigation fallback |
| `android/app/src/main/java/com/vaaniread/app/` | Native Android app and reading engine |
| `android/app/src/test/java/com/vaaniread/app/VaaniEngineTest.kt` | Android engine unit tests |
| `.github/workflows/build-apk.yml` | Android APK build workflow |
| `android/gradlew` | Gradle 8.7 wrapper for local builds |

## Application structure

### Browser app

The PWA is implemented as a single HTML file with embedded CSS and JavaScript. It uses browser speech synthesis for spoken prompts. For microphone reading, it requires the on-device Web Speech API, checks that a local language pack is available (and offers installation when needed), and sets `processLocally = true`. It does not fall back to remote recognition. Browsers without these APIs or languages must use Demo Mode. The Web Audio API measures microphone activity locally for optional speech-pattern observations.

The manifest supports installation. The service worker precaches the app shell, caches fetched GET responses, skips `/api/` requests, falls back to the cached app page when a network request fails, and removes older caches during activation.

Student profiles, readings, and custom passages are saved in browser `localStorage`. The static repository contains no backend service. The app has optional `./api/state` requests for hosts that provide that endpoint; when it is unavailable, local browser storage remains the usable store. Existing browser data under the previous storage key is migrated when the app first loads after the update.

### Android app

The Android application uses the package and application ID `com.vaaniread.app`, compile and target SDK 34, and minimum SDK 26. `MainActivity.kt` builds the screens and navigation in code. `SpeechController.kt` wraps Android speech recognition and text-to-speech. `LocalStore.kt` stores consent, preferences, students, passages, and readings in app-private `SharedPreferences` as JSON or primitive values. CSV reports are shared through the configured `FileProvider`.

The Android speech controller requests offline recognition where the installed speech service supports it. Android documents this as a preference that a recognizer implementation may ignore, so local-only recognition is not guaranteed there. Recognition availability and behavior depend on the device's speech service. The app does not save microphone audio as a reading record; reading transcripts and results are saved in app-private storage.

## Reading and comprehension flow

1. The adult selects a grade, language, and passage. A parent/guardian consent step precedes microphone use.
2. The child reads aloud. The recognizer may return several segments as it pauses and restarts.
3. The stitcher compares up to six trailing words with the next segment's leading words and removes matching overlap.
4. The scorer normalizes words, including Indic combining marks and number words, aligns the spoken words against the passage, and marks correct, substituted, skipped, and unreached words. Short words are compared strictly; longer words allow limited edit distance to tolerate speech-recognition noise.
5. Correct words per minute is reported both over total wall time and over active speaking time, so pauses can be seen separately.
6. The passage is hidden for the retell. The retell scorer checks six story elements—who, where, problem, events, ending, and why—on a 0–2 scale per element and stores quote evidence from the transcript.
7. The diagnosis rules combine decoding, retell, and literal/inference question results into a likely learning need and a practice suggestion. These are educational observations, not a clinical diagnosis.

The web app's optional observation indices also use repeated words, reading errors, and local acoustic measures. They exclude demo sessions, clips shorter than 12 words, and noisy sessions from scoring; the app waits for multiple clean live sessions before showing a multi-session observation. These indices should not be interpreted as medical screening or diagnosis.

## Accessibility and reporting

Both targets include visual comfort settings and reading support. The web app provides multiple palettes, spacing controls, a focus ruler, spoken prompts, word-level trace, charts, print/PDF reports, CSV export, and sticker rewards. Android provides the corresponding reading flow and local reports with native controls.

## Run and build

### Run the web app locally

From the repository root, start a local static server:

```bash
python3 -m http.server 8000 --directory ReadRover-Web
```

Open `http://localhost:8000` in a browser that supports the on-device Web Speech APIs and has a local language pack for the selected language. The browser may need an internet connection to download a pack the first time; microphone mode is unavailable if local recognition cannot be established. Microphone access is subject to browser permissions. Demo Mode remains available.

### Build and test Android

Requires JDK 17 and Android SDK 34. From the repository root:

```bash
cd android
./gradlew assembleDebug testDebugUnitTest
```

The debug APK is created at `android/app/build/outputs/apk/debug/app-debug.apk`. Build output, local SDK configuration, signing keys, and APK files are ignored by Git.

### GitHub Actions

The workflow at `.github/workflows/build-apk.yml` runs on pushes to the repository. It sets up JDK 17 and Gradle 8.7, runs `testDebugUnitTest`, builds from the `android/` directory, and uploads `ReadRover-debug-apk` from `android/app/build/outputs/apk/debug/app-debug.apk`.
