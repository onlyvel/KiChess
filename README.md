# KiChess

KiChess is an offline-first Android chess analysis app built around the official Stockfish 19 engine.

> Early development. The app foundation, UCI process wrapper, and UCI output parser are present. GitHub Actions builds the Stockfish 19 Android executable for arm64 and packages it into the debug APK. Full in-app board analysis is still being integrated.

## Core features in development

- Local Stockfish 19 analysis through UCI
- Best move and MultiPV variations
- Move arrows and position evaluation
- Tactical threat inspection
- Player move review and move-quality labels
- FEN position input and validation

## Technology

- Kotlin and native Android
- Jetpack Compose
- Gradle Kotlin DSL
- Stockfish 19, built from the official `sf_19` source tag

## Requirements

- Android 9.0 (API 28) or newer
- ARM64 Android device (`arm64-v8a`) for the current engine build

## Engine packaging

The Android CI workflow checks out the official Stockfish 19 source, downloads its NNUE network, and compiles an Android arm64 executable with the Android NDK. The resulting executable is packaged as:

```
app/src/main/jniLibs/arm64-v8a/libstockfish.so
```

Android extracts this library into the app's native library directory. `StockfishRuntime` resolves the executable from that directory for the UCI process wrapper.

The current build targets Android API 28 and arm64 only. Other ABIs are not packaged yet.

## Build

GitHub Actions builds the debug APK and uploads it as the `KiChess-Android-arm64-debug` workflow artifact.

For a local build, open the repository in Android Studio and build the app configuration. Android Gradle Plugin 8.13.2 and Kotlin 2.2.20 are configured.

## License

KiChess is licensed under GPL-3.0. Stockfish is also distributed under GPL-3.0. The official Stockfish source is checked out at the `sf_19` release tag during CI. Include the corresponding license and required source/code notices when distributing builds containing Stockfish.
