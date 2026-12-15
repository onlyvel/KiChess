# KiChess

KiChess is an offline-first Android chess analysis app powered by the official Stockfish 19 engine.

> Prototype stage. The Stockfish 19 Android arm64 executable is built and packaged by GitHub Actions. The app now connects its analysis screen to the local UCI engine. Runtime behavior still needs to be verified on a physical Android device.

## Current features

- Local Stockfish 19 analysis through UCI
- Best-move recommendation with a board arrow
- MultiPV candidate lines
- Evaluation normalized to White's perspective
- FEN position input and syntax validation
- Opponent's strongest reply after the recommended or entered move
- Optional player-move review using centipawn-loss heuristics
- Parsed engine depth, nodes, NPS, search time, and principal variation

## Technology

- Kotlin and native Android
- Jetpack Compose
- Gradle Kotlin DSL
- Stockfish 19 from the official `sf_19` source tag

## Requirements

- Android 9.0 (API 28) or newer
- ARM64 Android device (`arm64-v8a`) for the current engine build

## Using the prototype

1. Paste a position in FEN notation, or keep the default starting position.
2. Optionally enter your move in UCI coordinate notation, for example `e2e4`.
3. Select **Analyze position**.
4. Review the engine's best move, evaluation, candidate lines, and opponent reply.

Move-review labels are heuristic estimates based on centipawn loss. They are not official Chess.com classifications and can be unavailable in positions with mate scores or non-exact engine bounds.

## Current limitations

- The board is currently a visual analysis board, not an interactive move editor.
- Positions are loaded through FEN; PGN import and move-history navigation are not implemented yet.
- Move review accepts one UCI coordinate move at a time.
- Only Android arm64 is packaged. Other ABIs are not included.
- The executable has been compiled and packaged in CI, but launch and analysis still require on-device testing.

## Engine packaging

The Android CI workflow checks out the official Stockfish 19 source, downloads its NNUE networks, and compiles an Android arm64 executable with the Android NDK. The executable is packaged as:

```
app/src/main/jniLibs/arm64-v8a/libstockfish.so
```

Android extracts this executable into the app's native library directory. `StockfishRuntime` resolves it for the UCI process wrapper.

The workflow caches the compiled Stockfish executable, runs unit tests, assembles the debug APK, and uploads it as the `KiChess-Android-arm64-debug` artifact.

## Build

For a local build, open the repository in Android Studio and build the app configuration. Android Gradle Plugin 8.13.2 and Kotlin 2.2.20 are configured.

## License

KiChess is licensed under GPL-3.0. Stockfish is also distributed under GPL-3.0. The official Stockfish source is checked out at the `sf_19` release tag during CI. Include the corresponding license and required source/code notices when distributing builds containing Stockfish.
