<div align="center">

# SignBridge

**American Sign Language fingerspelling, read from the camera and spoken out loud.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![minSdk](https://img.shields.io/badge/minSdk-24-3DDC84)](https://developer.android.com/studio)
[![targetSdk](https://img.shields.io/badge/targetSdk-34-3DDC84)](https://developer.android.com/studio)
[![MediaPipe](https://img.shields.io/badge/MediaPipe-0.10.14-0097A7)](https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker)
[![License](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

[![Android CI](https://github.com/faris-con/SignBridge/actions/workflows/android.yml/badge.svg)](https://github.com/faris-con/SignBridge/actions/workflows/android.yml)

</div>

**[Download the latest APK](https://github.com/faris-con/SignBridge/releases/latest)** · arm64-v8a, Android 7.0+

An Android app that watches your hand through the camera, recognises the ASL letter you are signing, and builds it into a sentence you can hear. The whole recognition pipeline runs on the phone, so it works with no internet connection at all.

Deaf and hard-of-hearing users who fingerspell have no easy way to turn that spelling into text for someone who does not sign. SignBridge does that translation on the spot: **21 hand landmarks → 42 features → a RandomForest classifier → a letter → a sentence → text-to-speech**.

| | |
|---|---|
| **Platform** | Android, Kotlin |
| **Min SDK** | 24 (Android 7.0) |
| **Target SDK** | 34 (Android 14) |
| **Version** | 1.2 (versionCode 3) |
| **Model** | RandomForest, 38 classes (A–Z, 0–9, space, del), 12.8 MB |
| **Accounts** | Supabase Auth + Postgres with Row Level Security |

## Features

| Feature | What it does |
|---|---|
| **Live letter recognition** | CameraX frames go to MediaPipe, and the classifier names the letter in real time, fully offline. |
| **Stable-letter logic** | A letter is committed only after it holds steady for 15 frames, so a shaky hand does not spam the sentence. The count is configurable in Settings. |
| **Sentence building** | Space, Delete and Clear buttons plus a Speak button that reads the sentence aloud with Android TTS. |
| **Learn** | Every letter A–Z with a description of the hand shape and a Practice button that opens the camera. |
| **Quiz** | Five questions; the app asks for a letter and checks it against what you actually sign. |
| **Saved messages** | Every spoken sentence is stored per account in Postgres, or on the device when signed in as Guest. |
| **Real accounts** | Sign up and log in with Supabase Auth; the session survives closing the app and refreshes itself. |
| **Settings** | Light / Dark / System theme, TTS language (English / Arabic), and the frame count. |

## App screens

| Home | Recognize | Learn |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-home.png" width="210" alt="Home"> | <img src="docs/screenshots/02-recognize.png" width="210" alt="Recognize"> | <img src="docs/screenshots/03-learn.png" width="210" alt="Learn"> |
| **Quiz** | **Messages** | **Settings** |
| <img src="docs/screenshots/04-quiz.png" width="210" alt="Quiz"> | <img src="docs/screenshots/05-messages.png" width="210" alt="Messages"> | <img src="docs/screenshots/06-settings.png" width="210" alt="Settings"> |

## How it works

```
  CameraX preview frame
          │
          ▼
  MediaPipe HandLandmarker          hand_landmarker.task, bundled in assets
          │  21 landmarks (x, y)
          ▼
  HandFeatures.kt                   21 × (x, y), shifted to the bounding box and scaled to 0–1
          │  42 floats
          ▼
  ForestModel.kt                    walks the trees inside hand_forest.bin
          │  class probabilities over 38 classes
          ▼
  LetterAccumulator.kt              letter is committed after 15 stable frames
          │
          ├──▶ sentence on screen ──▶ Speaker.kt (TTS)
          └──▶ MessagesRepository ──▶ Supabase (signed in) or local storage (Guest)
```

The model is not TensorFlow Lite. A RandomForest is a set of decision trees, not a neural network, so it is exported to a compact custom binary (`hand_forest.bin`, magic `SBF1`: feature index, threshold, left, right and leaf probabilities per node) and read directly in Kotlin. That keeps the app small and the inference instant, with no native runtime to ship.

## Architecture

![Architecture diagram: navigation and auth, learning and practice, the recognition pipeline, and messages and settings](docs/architecture.png)

Every screen is a fragment under one `MainActivity`, grouped into four areas. **Navigation and auth** is the entry path: Welcome, How it works, the Auth choice, the sign-up form, and Home. **Learning and practice** is the Learn and Quiz branch, which reads letter data from `AslData` and never touches the camera. **Recognition pipeline** is the core: `RecognizeFragment` takes landmarks from `CameraRecognizer`, `HandFeatures` turns them into 42 numbers, `ForestModel` classifies them, and `LetterAccumulator` decides when a letter is committed. **Messages and settings** are the leaves: the sentence goes to `Speaker` for text-to-speech, to `MessagesRepository` to be saved, and `Prefs` holds the local settings.

## Tech stack

| Area | Technology | Version |
|---|---|---|
| **Language** | Kotlin | 1.9.24 |
| **SDK** | compileSdk / targetSdk / minSdk | 34 / 34 / 24 |
| **UI** | Android Views, Fragments, Material Components | 1.12.0 |
| **AndroidX** | AppCompat, Core KTX, ConstraintLayout, RecyclerView, Lifecycle | 1.7.0 / 1.13.1 / 2.1.4 / 1.3.2 / 2.8.4 |
| **Camera** | CameraX (core, camera2, lifecycle, view) | 1.3.4 |
| **Hand tracking** | MediaPipe Tasks Vision | 0.10.14 |
| **Classifier** | scikit-learn RandomForest, exported to `hand_forest.bin` | 1.3+ |
| **Training pipeline** | Python, MediaPipe, OpenCV, NumPy, scikit-learn | 0.10.9+ / 4.8+ / 1.24+ / 1.3+ |
| **Speech** | Android TextToSpeech | platform |
| **Backend** | Supabase: GoTrue Auth, Postgres, Row Level Security | hosted |
| **Networking** | `HttpURLConnection` with a JSON body builder | platform |
| **Build** | Gradle, Android Gradle Plugin, JDK | 9.6 wrapper / 8.5.2 / 17 |
| **Testing** | JUnit 4, Robolectric, AndroidX Test Core | 4.13.2 / 4.12.2 / 1.5.0 |

## Project structure

```
SignBridge/
├── app/
│   ├── build.gradle.kts                    app module: SDK levels, ABIs, BuildConfig, dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         camera and internet permissions, single activity
│       │   ├── assets/
│       │   │   ├── hand_forest.bin         the trained RandomForest (12.8 MB)
│       │   │   └── hand_landmarker.task    MediaPipe hand model (7.8 MB)
│       │   ├── java/com/signbridge/app/
│       │   │   ├── MainActivity.kt         entry point, hosts and switches the screens
│       │   │   ├── WelcomeFragment.kt      first screen
│       │   │   ├── AuthFragment.kt         choose an account or Guest
│       │   │   ├── AuthFormFragment.kt     sign-up and login form
│       │   │   ├── HomeFragment.kt         main screen
│       │   │   ├── HowFragment.kt          explains how the app works
│       │   │   ├── RecognizeFragment.kt    camera screen, sentence and its buttons
│       │   │   ├── CameraRecognizer.kt     CameraX + MediaPipe + prediction loop
│       │   │   ├── HandFeatures.kt         21 landmarks → 42 normalized features
│       │   │   ├── ForestModel.kt          loads hand_forest.bin and walks the trees
│       │   │   ├── LetterAccumulator.kt    counts stable frames before committing a letter
│       │   │   ├── LearnFragment.kt        list of letters
│       │   │   ├── LetterFragment.kt       one letter: shape, description, practice
│       │   │   ├── QuizFragment.kt         quiz questions and camera check
│       │   │   ├── ResultFragment.kt       quiz result
│       │   │   ├── MessagesFragment.kt     saved sentences
│       │   │   ├── Speaker.kt              text-to-speech wrapper
│       │   │   ├── SettingsFragment.kt     theme, TTS language, frame count
│       │   │   ├── Prefs.kt                local preferences
│       │   │   ├── AslData.kt              letter data and descriptions
│       │   │   ├── LandmarkView.kt         draws landmarks over the camera preview
│       │   │   └── data/
│       │   │       ├── SupabaseConfig.kt   reads BuildConfig values at build time
│       │   │       ├── SupabaseAuth.kt     sign-up, login, token refresh
│       │   │       ├── Session.kt          current session and tokens
│       │   │       ├── AccountManager.kt   binds the account to the UI
│       │   │       ├── MessagesRepository.kt  read and write saved sentences
│       │   │       ├── Http.kt             network calls
│       │   │       ├── AuthRules.kt        email and password validation
│       │   │       ├── AppError.kt         error types and messages
│       │   │       └── IsoTime.kt          ISO-8601 parsing
│       │   └── res/                        layouts, drawables, fonts, light and dark themes
│       └── test/
│           ├── java/com/signbridge/app/    unit tests (see Tests below)
│           └── resources/                  model fixtures: test_features.f32, test_expected.txt
├── docs/
│   ├── architecture.png                    navigation and pipeline diagram
│   ├── UI-SignBridge.html                  the original UI mockup
│   └── screenshots/                        the six app screens
├── supabase/
│   └── schema.sql                          tables, RLS policies, profile trigger
├── gradle/wrapper/                         Gradle wrapper
├── supabase.properties.example             template for the Supabase keys
├── build.gradle.kts, settings.gradle.kts   project-level build configuration
└── .github/workflows/android.yml           CI: unit tests and a debug APK on every push
```

## Getting started

**You need:** Android Studio (JDK 17), Android SDK 34, and a Supabase project. Without Supabase the app still runs in Guest mode with accounts disabled.

```bash
git clone https://github.com/faris-con/SignBridge.git
cd SignBridge
```

1. **Add your Supabase settings.** The URL and anon key are read at build time from a file that is never committed:

   ```bash
   cp supabase.properties.example supabase.properties
   ```

   ```
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_ANON_KEY=your-anon-public-key
   ```

   Copy both from Supabase → Project Settings → API. The `service_role` key must never go here or anywhere in the app.

2. **Create the tables.** Run `supabase/schema.sql` once in the Supabase SQL Editor. It creates `profiles` and `messages`, the RLS policies and the trigger that gives every new user a profile row.

3. **Turn off email confirmation.** In Supabase → Authentication → Sign In / Providers → Email, disable **Confirm email**. While it is on, a new account cannot log in before confirming, and the confirmation link points at `localhost`, so it can never be clicked.

4. **Run it.** Open the project root in Android Studio and run on a real phone. The camera does not work on the emulator.

## Model

The classifier is a RandomForest trained on hand landmarks from my own ASL alphabet dataset: one class per letter, one per digit, plus `space` and `del`.

| | |
|---|---|
| Classes | 38 (A–Z, 0–9, space, del) |
| Training data | 102,828 landmark samples across the 38 classes |
| Trees | 100 |
| Input | 42 features: 21 landmarks × (x, y), normalised to the hand's bounding box |
| Output | `hand_forest.bin`, 12.8 MB, read directly in Kotlin |
| Accuracy | 96.72% top-1 on a held-out split of my own dataset, macro F1 0.965 |
| Export check | 0 mismatches between the exported `hand_forest.bin` and the scikit-learn model |

Those figures come from a held-out split of my own dataset, so they describe how the model does on images from the same collection, not on a public benchmark.

The app does no training and needs no network: it loads the trees from `hand_forest.bin` and walks them per frame.

To retrain, export the forest to the same `SBF1` binary format and drop it in at `app/src/main/assets/hand_forest.bin`. The class names travel inside the file, so a model with a different class list needs no code change.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

| Test | Covers |
|---|---|
| `SupabaseAuthTest` | sign-up, login, refresh and error mapping against a fake transport |
| `AccountManagerTest`, `AccountScreensTest` | account state and screen behaviour |
| `AuthRulesTest` | email and password validation |
| `MessagesRepositoryTest` | saving and reading sentences |
| `ForestParityTest` | the Kotlin forest matches the Python model on the stored fixtures |
| `HandFeaturesTest` | landmark → feature maths |
| `LetterAccumulatorTest` | the stable-frame logic |
| `IsoTimeTest` | timestamp parsing |
| `ScreenshotTest` | renders every screen to `app/build/screenshots/` |

## Building an APK

```bash
./gradlew :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. The project splits per ABI (`arm64-v8a`, `armeabi-v7a`).

## Known limitations

- **Static letters only.** One hand, one fixed hand shape, no motion. Continuous signing is out of scope.
- **N and M** are sometimes confused, and a few U/X and W/`del` pairs.
- `space` and `del` are recognised as their own classes, not as gestures.
- The `release` build type is signed with the debug keystore, so it is not fit for Google Play.
- The session token sits in SharedPreferences unencrypted, and `allowBackup="true"` is on.
- UI strings live in the layouts rather than `strings.xml`, so the app is not ready for translation yet.

## What I'd build next

- **Motion signs.** Fingerspelling is the first step; the next is recognising a whole word from a short sequence of landmarks instead of one frame.
- **Tighter N/M separation.** The two shapes differ by a single finger, so they are the first place to look when accuracy drops.
- **A model built in CI.** Train from a pushed dataset snapshot and attach the exported `hand_forest.bin` to the workflow, so the APK and the model cannot drift apart.
- **Real release signing.** A proper keystore and a Play-ready build instead of the debug key.
- **Strings in `strings.xml`.** So the interface can be translated, Arabic first.

## License

MIT, see [LICENSE](LICENSE).

<div align="center">

Built by **Faris Nabil** · [@faris-con](https://github.com/faris-con) · [LinkedIn](https://www.linkedin.com/in/faris-nabil-934545354)

</div>
