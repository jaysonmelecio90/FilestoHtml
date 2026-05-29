# CLAUDE.md

Guidance for Claude Code (and other AI assistants) working in this repository.

## Project Overview

**Files to HTML** is an Android app (Kotlin) that converts a file into a single,
self-contained HTML document — intended to be opened in a browser or uploaded to
Claude. All content is inlined (images become base64 data URIs) so the output
`.html` has no external dependencies.

The conversion logic is intentionally dependency-free (no Markdown/CSV libraries):
everything is implemented by hand in `FileToHtmlConverter`.

## Repository Structure

```
.
├── app/
│   ├── build.gradle                          # app module: SDK levels, deps
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml           # activity + SEND/VIEW filters + FileProvider
│       │   ├── java/com/filestohtml/
│       │   │   ├── MainActivity.kt           # UI; SAF pick, save, share; incoming intents
│       │   │   └── FileToHtmlConverter.kt    # pure conversion logic (the core)
│       │   └── res/
│       │       ├── layout/activity_main.xml
│       │       ├── values/ (strings, colors, themes)
│       │       ├── drawable/ + mipmap-anydpi-v26/  # adaptive launcher icon
│       │       └── xml/file_paths.xml        # FileProvider paths (cacheDir/shared)
│       └── test/java/com/filestohtml/
│           └── FileToHtmlConverterTest.kt    # JVM unit tests for conversion
├── .github/workflows/android.yml             # CI: unit tests + debug APK artifact
├── build.gradle, settings.gradle, gradle.properties
└── gradlew, gradle/wrapper/                   # Gradle wrapper 8.7
```

## Development Workflow

| Task                | Command                                  |
| ------------------- | ---------------------------------------- |
| Run unit tests      | `./gradlew test`                         |
| Build debug APK     | `./gradlew assembleDebug`                |
| Build release APK   | `./gradlew assembleRelease`              |
| Lint (Android)      | `./gradlew lint`                         |

Outputs land in `app/build/outputs/apk/`.

### Important environment note

Building the APK requires the **Android SDK** (`ANDROID_HOME` / `sdk.dir`), which
is **not** installed in the Claude Code web execution environment, and the Google
Maven repository may be network-restricted there. Practical consequences:

- Do **not** assume `./gradlew assembleDebug` will succeed in the web sandbox.
- The unit tests (`FileToHtmlConverterTest`) cover the pure-Kotlin logic and are
  the primary local verification target, but they still need the Android SDK to
  resolve the AGP plugin via Gradle.
- The **GitHub Actions workflow** (`.github/workflows/android.yml`) is the source
  of truth for "does it build": it installs the SDK, runs tests, and uploads the
  debug APK as the artifact `files-to-html-debug-apk`. Verify changes there.

## Key Conventions

- **Language / build**: Kotlin, Android Gradle Plugin 8.5.2, Kotlin 1.9.24,
  Gradle 8.7 (wrapper), JDK 17. minSdk 24, targetSdk/compileSdk 34.
- **ViewBinding** is enabled; access views via `ActivityMainBinding`, not
  `findViewById`.
- **Conversion logic lives in `FileToHtmlConverter`** and must stay free of
  Android framework dependencies *except* `android.util.Base64` (used only for
  the image path). Keep new text-format logic framework-free so it remains
  unit-testable on the JVM. If you add a path that touches the framework, cover
  it with an instrumented test rather than a JVM unit test.
- **Always HTML-escape** untrusted file content (`escape()`); the `.html`
  passthrough is the only deliberately unescaped path.
- **Output must remain self-contained** (no external CSS/JS/image references) so
  the file is portable and uploadable to Claude.
- When adding a new supported input format: extend the `when` in
  `convert()`, add a body builder, update the support table in `README.md`, and
  add a unit test in `FileToHtmlConverterTest`.

## Git Workflow

- Branch from the default branch; do not commit directly to it.
- Write clear, descriptive commit messages.
- Open a pull request for review.

## Notes for AI Assistants

- The fastest verification loop is `./gradlew test` for conversion logic, but it
  needs the Android SDK — prefer relying on CI when working in the web sandbox.
- Keep this file in sync: if you change the module layout, build versions, or
  conventions above, update CLAUDE.md in the same change.
