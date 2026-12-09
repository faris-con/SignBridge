# SignBridge

An Android prototype for practicing American Sign Language (ASL) fingerspelling. SignBridge recognizes static hand poses and helps users learn and practice the letters A–Z.

[English](#english) · [العربية](#العربية)

## English

### Features

- Live, on-device hand-pose recognition through the camera.
- Lessons and practice for the ASL fingerspelling alphabet.
- Camera-based quizzes and a letter-by-letter message composer.
- Text-to-speech, saved messages, theme, speech-language, and recognition settings.

### Recognition pipeline

CameraX supplies camera frames, MediaPipe Hand Landmarker extracts 21 hand landmarks, and the bundled Random Forest model predicts a class on the device. The model files are in `app/src/main/assets/`.

### Requirements

- Android Studio with Android Gradle Plugin 8.5.2 support.
- JDK 17.
- Android SDK Platform 34.

Open the repository root in Android Studio and sync the project, or build from a terminal:

```shell
# macOS / Linux
./gradlew assembleDebug

# Windows PowerShell
.\gradlew.bat assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To run the local unit tests, use `./gradlew testDebugUnitTest` (or `gradlew.bat testDebugUnitTest` on Windows).

Release signing is intentionally not configured with a debug key. Configure a private release key through your local Gradle setup or CI secrets before distributing a release build; never commit signing keys or passwords.

### Project structure

```text
app/                  Android application source, resources, and model assets
gradle/wrapper/       Gradle Wrapper configuration and JAR
build.gradle.kts      Root plugin versions
settings.gradle.kts   Project and dependency repositories
gradle.properties    Shared Gradle and Android build settings
```

The Gradle build files, wrapper scripts, wrapper JAR, source code, and model assets belong in version control. Machine-specific files such as `local.properties`, IDE state, and generated build output are excluded by `.gitignore`.

### Privacy and scope

- Camera recognition and model inference run on-device. The app manifest removes Internet and network-state permissions.
- The display name, preferences, and recent messages are stored locally in the app's private preferences.
- SignBridge is a static fingerspelling prototype. It recognizes individual hand poses and is not a motion-sign or continuous sign-language translator.

## العربية

SignBridge تطبيق Android تجريبي للتدرّب على تهجئة الحروف بلغة الإشارة الأمريكية (ASL). يتعرّف على وضعيات اليد الثابتة لحروف A–Z، ويضم دروسًا وتدريبًا واختبارات ومكوّنًا لكتابة الرسائل حرفًا بحرف مع تحويل النص إلى كلام.

### المتطلبات والبناء

- Android Studio يدعم Android Gradle Plugin 8.5.2.
- JDK 17 وAndroid SDK Platform 34.
- افتح المجلد الرئيسي للمشروع في Android Studio، أو شغّل `gradlew.bat assembleDebug` على Windows. ملف APK التجريبي يظهر في `app/build/outputs/apk/debug/app-debug.apk`.

ملفات Gradle وGradle Wrapper وكود التطبيق وملفات النماذج أُدرجت في الريبو. أما `local.properties` ومجلدات البناء وملفات إعدادات Android Studio المحلية فتُستبعد تلقائيًا عبر `.gitignore`. لا تُرفع مفاتيح توقيع التطبيق أو كلمات مرورها؛ إعداد توقيع نسخة النشر يكون محليًا أو عبر أسرار CI.

تتم معالجة الكاميرا والتعرّف على الجهاز، وتُحفظ التفضيلات والرسائل محليًا. التطبيق نموذج أولي لتهجئة الحروف الثابتة، وليس مترجمًا للحركات أو للغة الإشارة المتصلة.
