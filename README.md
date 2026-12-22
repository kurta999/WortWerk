# WortWerk 🇭🇺 → 🇩🇪

**Basic German for Hungarian speakers — at work, in the workshop and around the table.**

WortWerk is a native Android app for Hungarian speakers learning German. It includes 500 illustrated vocabulary cards, bilingual example sentences, matching exercises and 24 A2–B1 reading texts with audio and word-by-word Hungarian translations. It is built with Java and Android framework views.

## Screenshots

Real screenshots from WortWerk 1.2.0 running on an Android 16 emulator.

| Home and learning modes | Compact vocabulary card |
| :---: | :---: |
| <img src="docs/screenshots/01-categories.png" width="280" alt="Home screen with the new readings section and vocabulary categories"> | <img src="docs/screenshots/02-vocabulary.png" width="280" alt="Compact German vocabulary card with Hungarian translation, example sentence and side-by-side navigation buttons"> |
| **Choose a reading** | **Read and listen in German** |
| <img src="docs/screenshots/05-readings.png" width="280" alt="List of A2 and B1 reading topics"> | <img src="docs/screenshots/06-reading.png" width="280" alt="German reading with text-to-speech playback and stop buttons"> |
| **Tap a word for its Hungarian meaning** | **Choose a vocabulary card** |
| <img src="docs/screenshots/07-translation.png" width="280" alt="Hungarian translation popup after tapping a German word in a reading"> | <img src="docs/screenshots/08-word-picker.png" width="280" alt="Vocabulary word picker for selecting an individual flashcard"> |
| **Match Hungarian and German** | **See your result** |
| <img src="docs/screenshots/03-matching.png" width="280" alt="Five Hungarian and German words in a matching exercise"> | <img src="docs/screenshots/04-results.png" width="280" alt="Completed matching exercise with accuracy and attempts"> |

## What you can learn

| Category | Hungarian | Words |
| --- | --- | ---: |
| Software engineering | Szoftverfejlesztés | 100 |
| Welding | Hegesztés | 100 |
| Electrical engineering | Elektrotechnika | 100 |
| Cooking | Főzés | 100 |
| Ordering food and drinks | Rendelés | 100 |

Each of the **500 entries** includes an emoji icon, a German word (with its article for nouns), a Hungarian meaning and an example sentence in both languages.

- Listen to German words and sentences through Android text-to-speech.
- Mark words as learned, track progress and jump directly to any card using the word picker.
- Swipe left for the next flashcard and right for the previous one in any category.
- Read 24 A2–B1 German texts about everyday life and work. Listen to the full text or tap any German word to see its contextual Hungarian translation.
- Practice all 100 words in each category in 20 five-pair rounds; completed words do not repeat until the category cycle is finished.
- Get immediate feedback, accuracy, a saved personal best and saved practice coverage.
- Continue the current card or exercise after screen rotation.
- Use the vocabulary, readings and exercises offline, without an account.

## German readings (A2–B1)

Open **Német olvasmányok** on the home screen and choose one of 24 topics. They cover daily routines, family, housing, shopping, cooking, restaurants, public transport, travel, work, job interviews, software development, welding, electrical engineering, and more.

- Use **Felolvasás** to hear the entire German text and **Leállítás** to stop playback.
- Tap any German word to see its contextual Hungarian meaning in a popup. You can also listen to that individual word.
- Read and look up words offline. Each text includes Hungarian meanings for its full vocabulary.

German pronunciation depends on the phone's TTS engine and installed German voice data. Install an offline German voice if you want offline pronunciation. Learning progress stays on the device; the app has no internet permission or analytics.

## Try it

Requires **Android 8.0 or newer**.

After a successful workflow run, open **Actions → Android CI and preview release → Artifacts → WortWerk-debug**, extract the APK and transfer it to your phone. Open the APK and allow installation from that source if prompted.

With a phone or emulator connected through ADB:

```sh
adb install -r app-debug.apk
adb shell am start -n hu.wortwerk/.MainActivity
```

These are debug builds. APKs signed with different debug keys cannot update one another; uninstalling an older build removes its local progress.

For a short Hungarian user guide, see [Getting started](docs/GETTING_STARTED.md).

## Build locally

Open this folder in Android Studio. Use JDK 17 or newer, Android SDK platform **36.1**, Android build tools **36.0.0**, and the included Gradle wrapper.

**Windows**
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

**macOS / Linux**
```sh
bash ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Android Studio can configure `local.properties` with your SDK path. Build dependencies need internet access the first time.

See [Development](docs/DEVELOPMENT.md) for project structure, vocabulary editing, tests and the Windows SDK-only fallback build.

## GitHub CI/CD

The included [workflow](.github/workflows/android.yml) runs on pushes, pull requests and manual dispatch:

1. Verify the Gradle wrapper checksum.
2. Run unit tests and Android lint.
3. Build and upload the debug APK.
4. Upload test and lint reports, including on failed checks.

Every successful push or manual build on the default branch automatically publishes a **GitHub prerelease** with the tested APK and its SHA-256 checksum. Each run gets a unique `preview-RUN_ID-ATTEMPT` tag pointing to the tested commit. Pushing a `v*` tag also publishes a prerelease under that version tag. Pull requests and other branches only run checks; they do not publish. No signing secrets are required. Play Store deployment and production signing are not configured.

The workflow uses pinned Action commits, read-only permissions for checks and write permission only for the prerelease job. Dependabot checks Action updates monthly.

See [GitHub setup and releases](docs/GITHUB.md) for the first push and version-tag workflow.

## Validation

- Fourteen vocabulary, matching, complete-category coverage, saved-ID and reading word-translation tests pass locally.
- The SDK-only debug build and APK signature/alignment checks pass.
- Version 1.2.0 screenshots show the updated home, compact vocabulary cards, readings, Hungarian word-translation popup, matching and a completed round.
- On the Android 16 emulator, swiping left advances one flashcard, swiping right returns to the previous one, and tapping `Käsebrot` in the first reading opens its Hungarian translation, `sajtos kenyeret`.
- The previous release was also tested for navigation to word 100 and persistence of practice coverage after restarting the app.
- Xiaomi 15T Pro hardware, HyperOS-specific behavior, speech and rotation have not been separately verified.

## About

Created by **[kurta999](https://github.com/kurta999)**.

Source code: **[kurta999/WortWerk](https://github.com/kurta999/WortWerk)**.

In the app, tap **Névjegy · kurta999** on the home screen to see the author and open the repository in your browser.

## License

No license has been selected yet. Add a `LICENSE` file before offering the project for reuse.
