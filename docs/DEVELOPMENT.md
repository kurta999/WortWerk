# Development

## Stack and layout

Native Java with Android framework views, minSdk 26, targetSdk 36, compile SDK 36.1, AGP 9.1.0, Gradle 9.3.1 and JUnit 4.13.2. There are no third-party runtime dependencies.

| File | Purpose |
| --- | --- |
| `app/src/main/java/hu/wortwerk/MainActivity.java` | Screens, navigation, TTS and local preferences |
| `app/src/main/java/hu/wortwerk/Vocabulary.java` | Vocabulary loader |
| `app/src/main/java/hu/wortwerk/Reading.java` | Reading loader and word-translation offsets |
| `app/src/main/java/hu/wortwerk/MatchingRound.java` | Matching and scoring state |
| `app/src/main/java/hu/wortwerk/PracticeDeck.java` | Select unseen words for each practice round |
| `app/src/main/assets/vocabulary.txt` | Bilingual content |
| `app/src/main/assets/readings.txt` | German A2–B1 texts and contextual Hungarian word translations |
| `app/src/test/java/hu/wortwerk/LearningTest.java` | Twelve data/behavior tests |
| `app/src/test/java/hu/wortwerk/ReadingTest.java` | Two reading and translation coverage tests |
| `.github/workflows/android.yml` | CI and automatic prerelease delivery |
| `docs/screenshots/` | Actual emulator screenshots |

## Edit vocabulary

UTF-8 text with pipe-separated fields:

```text
category-id|icon|Hungarian category name|Hungarian description
icon|German word|Hungarian meaning|German sample sentence|Hungarian sample sentence
```

Each category currently contains 100 words. Word IDs use the category ID and entry index; append words instead of reordering existing ones to preserve saved learning progress. The home-screen total is calculated from the vocabulary. If changing the number of entries, update the content-count assertions in the tests. Avoid pipe characters inside fields.

Use a noun's article in the German field. Keep Hungarian meanings unique within a category so matching exercises remain unambiguous.

## Edit readings

The UTF-8 `readings.txt` asset contains original German texts. Each reading starts with a Hungarian topic title and CEFR level. German words and their contextual Hungarian meanings are separated by a tilde. Use underscores for spaces inside a Hungarian translation and a blank line for a new paragraph.

```text
#Reggeli rutin|A2
Ich~én trinke~iszom einen~egy Kaffee.~kávét
```

The loader removes the annotations for the visible German text and text-to-speech. It retains a translation and character range for each word so it can be tapped independently. Run the reading tests after editing the asset.

## Tests

```sh
bash ./gradlew :app:testDebugUnitTest :app:lintDebug
```

Tests cover missing selections, wrong answers, duplicate matches, scoring, shuffled column integrity, 500-entry vocabulary completeness, malformed data, all-category practice coverage, resumed and restarted practice cycles, short remainders, legacy word IDs and complete translation coverage for all 24 readings.

Manual device checklist:
- Browse all categories and sample sentences.
- Swipe between word cards in both directions.
- Open a reading, tap a German word for its translation and try full-text speech and stop.
- Mark/unmark learned words and restart the app.
- Finish a round with correct and incorrect answers.
- Rotate during a round; selected/matched words and attempts should survive.
- Check speech with and without German voice data.
- Check large fonts, scrolling, system Back and HyperOS on a physical Xiaomi phone.

## Windows fallback build

On the development host, Gradle could not establish its Java loopback connection. The included fallback script uses Android SDK tools directly:

```powershell
.\build-local.ps1
.\build-local.ps1 -Sdk 'C:\path\to\Android\Sdk' -Jdk 'C:\path\to\jdk'
```

It requires build tools **36.1.0** and platform **android-36.1**. It compiles Java, runs D8, packages resources, aligns the APK and signs it. Output: `app/build/direct/WortWerk-debug.apk`.

The script does not run JUnit or lint. Standard Gradle builds and CI are the primary development path. Keep the generated debug key in the ignored build folder if you need to update an existing direct-build installation.

## Screenshots

Version 1.2.0 screenshots were captured at 1080 × 2400 on the `medium_phone` Android 16 emulator. The gallery includes the home screen, compact flashcard, word selector, readings list, reading controls, translation popup, matching exercise and result.

To replace a screenshot, navigate to the intended app screen, then:

```sh
adb shell screencap -p /sdcard/wortwerk.png
adb pull /sdcard/wortwerk.png docs/screenshots/01-categories.png
```

Review images before committing, particularly for personal notifications. The screenshot gallery is embedded with repository-relative paths so it works after you push to any repository.

## Prerelease automation tests

Run `bash scripts/test-prerelease.sh` to check default-branch and version-tag releases, draft recovery, existing published releases, missing APKs and upload failure handling. These six tests mock GitHub CLI and make no network requests. They also run in CI before the Android build.

Vocabulary spot checks: [Basilikum article](https://www.duden.de/rechtschreibung/Basilikum), [Niet article](https://www.duden.de/rechtschreibung/Niet), and [Fronius welding terminology](https://blog.fronius.com/welding/welding-knowhow/welcher-wig-brenner-wofur/). Examples and Hungarian translations were written for this app.
