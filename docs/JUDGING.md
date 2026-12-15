# Read Rover — Round 1 judging brief

## The pitch

Read Rover is a short reading check that helps a parent or teacher see whether a child is struggling to read the words, understand the story, or both. The child reads aloud, retells the story after it is hidden, and receives a result with evidence and one practical next step.

## Evidence by rubric category

| Category | Evidence to look for | Proof |
| --- | --- | --- |
| **Innovation** | **Separates reading accuracy and comprehension.** Pause-resilient listening and a word-by-word trace make the reading score inspectable; retell elements include transcript evidence. | [Reading engine](../android/app/src/main/java/com/vaaniread/app/ReadingEngine.kt), [retell and diagnosis](../android/app/src/main/java/com/vaaniread/app/RetellAndDiagnosis.kt) |
| **Mobile relevance** | **Native Android and installable PWA for a shared phone.** Content includes English, Hindi, and Malayalam; the app includes visual comfort and focus supports. | [Android project](../android/app/), [web app](../ReadRover-Web/), [architecture](ARCHITECTURE.md) |
| **Feasibility** | **Live demo, 7 passing unit tests, reproducible Android build, and CI debug APK.** Reading data is designed for device-local use without requiring an account. | [Live demo](https://chimerical-pegasus-88ec77.netlify.app), [build workflow](../.github/workflows/build-apk.yml), [test source](../android/app/src/test/java/com/vaaniread/app/VaaniEngineTest.kt) |
| **Real-world impact** | The app turns a reading and retell into **one likely need and one activity for home or class**. **Impact remains to be validated in real classrooms and homes.** | [ASER 2024 report](https://asercentre.org/wp-content/uploads/2022/12/ASER_2024_Final-Report_25_1_24.pdf#page=188) |

## Suggested 90-second demo

1. Open the [live app](https://chimerical-pegasus-88ec77.netlify.app) and show the language and visual comfort choices.
2. Select a short passage and demonstrate a reading session. Use demo mode if a microphone is unavailable or the venue is noisy.
3. Show the **word trace**—correct, substituted, skipped, and unreached words—and note that **pauses are separate from active speaking time**.
4. Hide the story, complete a retell, and show the **six story elements, transcript evidence, and suggested practice step**.
5. Close with the limits: **the result is not a diagnosis**, and classroom impact and measurement quality still need field validation.

## Feasibility and product boundaries

- Android requires JDK 17 and Android SDK 34; the minimum supported Android version is API 26.
- `cd android && ./gradlew assembleDebug testDebugUnitTest` builds the debug APK and runs the 7 unit tests.
- The GitHub Actions workflow builds from `android/` and uploads `android/app/build/outputs/apk/debug/app-debug.apk`.
- The web service worker caches the app shell and supports an offline page fallback. Live speech recognition depends on browser and device support and may require connectivity.
- Android requests offline speech recognition when supported by the installed speech service. Availability and behavior vary by device.
- Norms used for comparison are reference norms, not Indian benchmarks. Retell is one comprehension signal, not a diagnosis.
- The CI APK is a debug build. Release signing and field evaluation remain future work.
