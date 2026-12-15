# Read Rover demo guide

Read Rover is a short reading check for a parent or teacher to explore whether a child is having difficulty reading the words, understanding the story, or both. A reading trace, story retell, and practical activity make the result inspectable. It is an educational observation, not a diagnosis.

## Suggested walkthrough

1. Open the [live app](https://chimerical-pegasus-88ec77.netlify.app) and show the language, theme, and reading comfort options.
2. Choose a passage and demonstrate a reading session. Use Demo Mode if the browser cannot provide on-device recognition for the selected language or if a microphone is unavailable.
3. Review the word trace: correct, substituted, skipped, and unreached words. Show how total pace and active speaking pace separate pauses from speaking time.
4. Hide the passage, complete a retell, and review the six story elements with transcript evidence and the suggested practice activity.
5. Show the progress view or Android build if time permits.

## Product and technical notes

- The app compares word reading and story understanding, then presents a likely learning need and a practice suggestion.
- Supported content includes English, Hindi, and Malayalam, with visual comfort settings and a focus ruler.
- Android requests offline recognition where the installed speech service supports it; the service can ignore that request.
- Browser microphone mode requires support for the on-device Web Speech API and a local language pack. It sets local processing explicitly and does not fall back to remote recognition. A language pack may require an initial download; if local support is unavailable, use Demo Mode.
- The web service worker caches the app shell, while browser records are stored in local storage; a host may also provide the optional `./api/state` endpoint. Android records are stored in app-private storage. The app does not save microphone audio as a reading record.
- The CI artifact is a debug APK. Release signing, classroom evaluation, and field validation remain future work.

## Build and tests

Requires JDK 17 and Android SDK 34. From the repository root:

```bash
cd android
./gradlew assembleDebug testDebugUnitTest
```

The tests cover engine behavior such as recognition segment stitching, pause tracking, word alignment and scoring, retell evidence, rewards, and diagnostic rule branches. They do not test live microphone recognition, browser-specific behavior, or classroom outcomes.
