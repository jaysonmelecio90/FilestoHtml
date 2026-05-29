# Files to HTML (Android)

A small Android app that converts a file into a single, **self-contained HTML
document** — ready to open in any browser or upload to [Claude](https://claude.ai).

Pick a file (or share one into the app from another app), and it produces one
`.html` file with all content inlined (images are embedded as base64 data URIs,
so there are no external dependencies).

## Supported inputs

| Input type                         | Output                                              |
| ---------------------------------- | --------------------------------------------------- |
| `.txt`, `.log`, code, unknown text | Escaped, wrapped in `<pre>`                         |
| `.md`, `.markdown`                 | Lightweight Markdown → HTML (headings, bold, italic, code, lists, links) |
| `.csv`, `.tsv`                     | An HTML `<table>` (handles quoted fields)           |
| `.json`                            | Escaped `<pre>` block (verbatim)                    |
| `.html`, `.htm`                    | Passed through unchanged                            |
| Images (`png/jpg/gif/webp/bmp/svg`)| Embedded `<img>` with a base64 data URI             |

## How to use

1. Launch the app and tap **Pick a file to convert**, or use Android's *Share* /
   *Open with* on a file in another app.
2. Review the preview.
3. Tap **Save HTML** to write the `.html` file anywhere via the system file
   picker, or **Share HTML** to send it to another app (email, Drive, Claude, …).

## Building the APK

This repository contains the full Android Studio project source. Building
requires the **Android SDK** (it is not bundled here).

### Option A — locally / Android Studio

```bash
# Requires JDK 17 and the Android SDK (set ANDROID_HOME / sdk.dir).
./gradlew assembleDebug      # debug APK -> app/build/outputs/apk/debug/
./gradlew test               # run unit tests
```

Or just open the project in Android Studio and press **Run**.

### Option B — GitHub Actions (no local SDK needed)

Every push and PR triggers `.github/workflows/android.yml`, which runs the unit
tests, builds the debug APK, and uploads it as a downloadable build artifact
named **`files-to-html-debug-apk`**. You can also trigger it manually from the
**Actions** tab via *Run workflow*.

## Project layout

```
.
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/filestohtml/
│       │   │   ├── MainActivity.kt          # UI, file picking, save/share
│       │   │   └── FileToHtmlConverter.kt   # pure conversion logic
│       │   └── res/                          # layout, theme, icon, file_paths
│       └── test/java/com/filestohtml/
│           └── FileToHtmlConverterTest.kt    # JVM unit tests
├── .github/workflows/android.yml            # CI: test + build APK artifact
├── build.gradle / settings.gradle           # Gradle config
└── gradlew, gradle/wrapper/                  # Gradle wrapper (8.7)
```

## Requirements

- **minSdk 24** (Android 7.0) / **targetSdk 34**
- JDK 17, Android Gradle Plugin 8.5.2, Kotlin 1.9.24
