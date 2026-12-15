# Read Rover

**A three-minute reading check that tells you whether your child's problem is the words or the meaning.**

**Live app:** https://chimerical-pegasus-88ec77.netlify.app

**Submission:** iQOO Builders Cup — Smart Education track.

---

## The problem

In rural India, **48.8% of Std V children could read at least a Std II level text** in ASER 2024, up from 42.8% in 2022. The survey reached 649,491 children across 17,997 villages in 605 rural districts. There has been improvement, and still **just over half of Std V children did not reach that reading level**. See the [ASER 2024 report](https://asercentre.org/wp-content/uploads/2022/12/ASER_2024_Final-Report_25_1_24.pdf#page=188).

But the number hides a second, quieter problem.

Many children who read the words correctly still cannot tell you what the story was about. They can sound out the sentence and turn the page, and if you ask them "so what happened?" they have nothing to say. Teachers have a name for these children: **word callers**. They look like readers and they are not.

A parent cannot see this. A parent hears their child read a page fluently and concludes that reading is fine. The child moves up a class, the text gets harder, and one day the report card says "cannot comprehend" — with no explanation of when it started or what went wrong.

And the tools that exist do not help:

- Reading apps tell you how fast your child reads. They give you a score and a streak, not an answer.
- School assessments measure a whole class and give the school a dashboard. The parent gets nothing.
- A teacher with forty children cannot sit and listen to each one read for a minute. There is no time in the day.

So the parent is left holding a number, with no idea what it means and nothing to do tonight.

## What we built

Read Rover is a three-minute reading check for one child, on one phone.

The parent picks a story. The child reads it aloud for one minute. Then the story is hidden, and the child tells it back in their own words.

In three minutes, the parent gets three things:

1. **How well the child read** — words read correctly per minute, and accuracy, shown next to what other children in the same class usually reach.
2. **What the child understood** — a simple story map with six parts: who was in it, where it happened, what the problem was, what happened, how it ended, and why. Each part shows a line the child actually said, so the parent is reading evidence, not our opinion.
3. **What to do tonight** — one likely reason for the gap, written in plain language, and one five-minute activity.

No account. No login. No name required.

## Project overview

Read Rover combines **a pause-resilient word trace**, **a six-part retell with transcript evidence**, and **one practical practice suggestion** in a short reading check. The result is an educational observation, not a diagnosis; classroom and home impact still need field validation.

See the [architecture and build guide](docs/ARCHITECTURE.md), the [demo guide](docs/DEMO_GUIDE.md), the [Android unit tests](android/app/src/test/java/com/vaaniread/app/VaaniEngineTest.kt), and the [Android build workflow](.github/workflows/build-apk.yml).

## The idea

Reading has two parts: reading the words, and understanding them. Reading comprehension is what happens when both work. If either one is weak, comprehension fails — but it fails in different ways, and the fix is different.

A single score cannot tell you which part is weak. So Read Rover measures both, separately, and puts them together.

Three children can all "score 60", and need three different things tomorrow:

| What the app sees | What it tells the parent |
| --- | --- |
| Low accuracy, thin retell | **The words are the hard part.** Read easier text, hear it read first, repeat the same story. |
| Accurate and understands, but slow | **Only speed is left.** Read the same story again; familiar text builds pace. |
| Fluent reading, thin retell | **Reads the words, misses the meaning.** Ask "why?" and "how do you know?" after every story. |
| Reads well, misses the facts | **Fast but not careful.** Point back at the line that answers the question. |

That distinction — words or meaning — is the product's core idea: **show whether the difficulty is decoding, comprehension, or both, then give one practical next step.** The trace and retell provide evidence for the likely gap; the result is **not a diagnosis**.

## Project evidence at a glance

The criteria and related project evidence are collected here after the problem, solution, and core idea.

| Criterion | Read Rover evidence | Where to explore |
| --- | --- | --- |
| **Innovation** | **Separates decoding from comprehension** with pause-resilient word tracing, a six-part retell with transcript evidence, and a practical next step. | [Reading engine](android/app/src/main/java/com/vaaniread/app/ReadingEngine.kt), [retell and diagnosis](android/app/src/main/java/com/vaaniread/app/RetellAndDiagnosis.kt), [live app](https://chimerical-pegasus-88ec77.netlify.app) |
| **Mobile relevance** | **Native Android app and installable web app** for use on a phone, with English, Hindi, and Malayalam content plus visual comfort and focus tools. | [Android app](android/app/), [web app](ReadRover-Web/), [architecture guide](docs/ARCHITECTURE.md) |
| **Feasibility** | **Working demo, 20 engine unit tests, and a repeatable Android build.** GitHub Actions runs the tests and builds a debug APK. | [Test source](android/app/src/test/java/com/vaaniread/app/VaaniEngineTest.kt), [build workflow](.github/workflows/build-apk.yml), [passing CI run](https://github.com/MathewsV-Manoj/read-rover/actions/runs/49543317871), [demo guide](docs/DEMO_GUIDE.md) |
| **Real-world impact** | A short check is designed to give a parent or teacher **a likely reading need and a practice activity**. Field impact and usability still need validation. | [ASER 2024 report](https://asercentre.org/wp-content/uploads/2022/12/ASER_2024_Final-Report_25_1_24.pdf#page=188), [live app](https://chimerical-pegasus-88ec77.netlify.app) |

## What the parent actually sees

- **Words per minute and accuracy**, with the class target next to it, so the number means something.
- **A story map** — six boxes, filled or empty, each with a sentence the child said.
- **A likely reason**, in one plain sentence, never a label and never a diagnosis.
- **One thing to do tonight**, five minutes, read and retell and ask.
- **A weekly chart**, so a single bad day does not look like a trend.
- **The reading itself, word by word** — green for read correctly, amber for a different word, red for skipped, grey for never reached — with the exact word where the child stopped, and a tap-to-hear for any word.

## How the reading is scored

The spoken reading is aligned word by word against the passage the child was given. Each word of the passage is marked correct, different, or skipped.

A word counts as correct if it matches, or if it differs by at most one character on a four-letter word and two characters on a longer one. That tolerance exists for an honest reason: a phone's speech recogniser returns "mina" for "Meena" and "role" for "rolled". Scored strictly, one wrong letter would cost a whole word, and a perfect reading would land in the sixties — the score would be measuring the recogniser rather than the child.

Words read correctly, divided by the time taken, gives words correct per minute. That is compared against published class norms, and labelled as a reference band rather than an Indian benchmark, because the published norms are largely US data.

## How the understanding is scored

The retell is scored against six story elements — who, where, problem, events, ending, and why — each worth 0, 1 or 2, for a total out of 12.

Matching is on meaning, not exact words. If the story key says "crow" and the child says "the bird", that counts. Every element that is credited carries a quote taken directly from the transcript, so a parent can always see what the child actually said.

A developing retell is never reported as "on track", and a child who says almost nothing is asked to try again rather than being marked as failing.

## Listening that survives a pause

This sounds like a detail. It is the difference between a working check and a broken one.

A phone's speech recogniser ends its session at every silence. A child who stops to think — which is exactly what a struggling reader does — gets cut off mid-sentence. Everything after that pause is never heard, and because unheard words count as missed, the score collapses. A perfect reading truncated at 22 of 35 words scores about 60%.

So the app restarts the recogniser after every pause and stitches the pieces back together, removing the words that get repeated at each restart. Silence has three states — listening, waiting, still listening — and only twenty seconds of continuous silence ends the session. The time limit starts when the child starts speaking, not when the screen opens, so a child who stares at the page for fifteen seconds has not used up their minute.

Pauses are measured separately, and the app reports both the standard rate (which includes pauses, and is what the class norms are built on) and the rate excluding pauses, so a thoughtful reader is not mistaken for a slow one.

## Accessible by design

Reading is harder for some children than others, and the app should not add to that.

- **Six colour themes**, including calmer options with wider letter, word and line spacing, and a high-contrast theme for bright rooms.
- **A focus ruler** that highlights one line at a time for children who lose their place.
- **Questions that can be read aloud**, so a child who struggles to decode is not blocked from answering a comprehension question by the question itself.
- **Non-colour cues** on the word trace — underline and strikethrough — so the reading report still works for colour-blind parents and children.

## Languages

English, Hindi and Malayalam, with graded stories across Classes 1 to 7 in English and Classes 1 to 5 in Hindi and Malayalam. Indic text is handled with proper matra normalisation, so scoring does not break on Devanagari or Malayalam script.

Teachers and parents can also paste or upload their own passage — a textbook paragraph, a worksheet — and the app builds a story key for it, so the same retell scoring works on material the child is actually reading at school.

## Privacy

- A parent, guardian or teacher must agree before the microphone is ever used.
- The app does not save microphone audio as a reading record. **Android requests offline speech recognition, but its installed speech service may ignore that request.** In supported browsers, web microphone mode requires on-device recognition and does not fall back to remote recognition; a local language pack may need to be downloaded. Use Demo Mode if local recognition is unavailable.
- The app does not create audio recordings. Android stores transcripts and results in app-private storage; the web app stores them in browser storage. A host that provides the optional `./api/state` endpoint can also receive web-app state.
- No account, no login, no name, no school, no phone number.
- **Delete everything** removes the profile, every reading and every result, in one tap.
- Android backup is disabled, and the release variant is non-debuggable. The CI artifact is a debug APK; configure release signing before distributing a production build.

## The evidence behind it

- **ASER 2024** ([full report](https://asercentre.org/wp-content/uploads/2022/12/ASER_2024_Final-Report_25_1_24.pdf), [national findings](https://asercentre.org/wp-content/uploads/2022/12/ASER-2024-National-findings.pdf)): 48.8% of Std V children could read a Std II level text; 649,491 children were surveyed in 605 rural districts.
- **Hasbrouck & Tindal (2017)**, [*An Update to Compiled ORF Norms*](https://files.eric.ed.gov/fulltext/ED594994.pdf), Technical Report No. 1702, University of Oregon — reference norms used for comparison; these are not Indian norms.
- **Cao & Kim (2021)**, [*Is Retell a Valid Measure of Reading Comprehension?*](https://pmc.ncbi.nlm.nih.gov/articles/PMC7806198/): a meta-analysis of 23 studies found a moderate relationship (r = .46), so Read Rover uses retell as one signal rather than a diagnosis or a sole measure.
- **US National Reading Panel** — guided repeated oral reading has a consistent positive effect on word recognition, fluency and comprehension, which is why the app always offers "read it again" and "hear it read first".

## What is in this repository

```
docs/                   architecture/build guide and demo guide
ReadRover-Web/           the web app that is submitted (index.html, manifest.json, sw.js)
android/                 the same engine as a native Android app in Kotlin
  app/src/main/java/com/vaaniread/app/
    MainActivity.kt          all screens and navigation, built in code
    ReadingEngine.kt         word alignment, words per minute, accuracy, stitching
    RetellAndDiagnosis.kt    six-element retell scoring, stars, diagnosis rules
    SpeechController.kt      the listening session that survives pauses
    LocalStore.kt            local storage for profiles and readings
    ContentBank.kt           the graded story bank
    Models.kt                shared data types
    CustomViews.kt           the hand-drawn charts and gauges
  app/src/test/java/com/vaaniread/app/
    VaaniEngineTest.kt       engine unit tests
```

The submitted product is the web app linked at the top. This Android project is where the engine was built and tested, and it runs the same logic on a phone.

## Technical documentation

See [Architecture and Build Guide](docs/ARCHITECTURE.md) for the current app structure, scoring flow, data storage, local development, and APK workflow.

## Running it

**Web app:** open the live link on a phone or in Chrome. The app shell and saved records are available locally after installation. Live microphone reading requires a browser with on-device speech recognition and a local language pack; otherwise use Demo Mode. A language pack may need an internet connection for its initial download.

**Android:**

```
cd android
./gradlew assembleDebug     # build the APK
./gradlew test              # run the engine unit tests
```

Requires JDK 17, Gradle 8.7, and Android SDK 34. Minimum device: Android 8.0 (API 26).
