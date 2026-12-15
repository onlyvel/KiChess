# KiChess

KiChess is an offline-first Android chess analysis app built around Stockfish 19.

> Early development. The Android project scaffold, UCI process wrapper, and UCI output parser are present. A Stockfish Android executable is not bundled yet, so engine analysis is not operational.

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
- Stockfish 19 engine runtime (integration in progress)

## Requirements

- Android 9.0 (API 28) or newer
- Android-compatible Stockfish 19 executable for each supported ABI

## Engine integration status

The UciEngine wrapper expects an executable Stockfish binary supplied by the engine packaging layer. Desktop binaries cannot run on Android. ABI compatibility, binary provenance, executable permissions, and GPLv3 notices must be verified before distribution.

## Build

Open the repository in Android Studio and build the app configuration. Android Gradle Plugin 8.13.2 and Kotlin 2.2.20 are configured.

## License

KiChess is licensed under GPL-3.0. Stockfish is also distributed under GPL-3.0. Include the corresponding license and required source/code notices when bundling Stockfish.
