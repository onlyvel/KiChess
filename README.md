# KiChess

KiChess is an offline-first Android chess analysis app powered by the official Stockfish 19 engine.

> Prototype stage. The Stockfish engine and analysis screen are implemented. The floating launcher is now included, while full live board capture, automatic piece recognition, and full game editing remain planned work. Physical-device testing is still required.

## Current features

- Local Stockfish 19 analysis through UCI
- Best-move recommendation with a board arrow
- MultiPV candidate lines
- Evaluation normalized to White's perspective
- FEN position input and syntax validation
- Opponent's strongest reply after the recommended or entered move
- Optional player-move review using centipawn-loss heuristics
- Configurable search depth (12, 16, 20, 24)
- Configurable candidate lines (MultiPV 1, 3, 5)
- Stop control for an active Stockfish search
- Mobile engine tuning: 2 Stockfish threads and 128 MB hash memory
- Parsed engine depth, nodes, NPS, search time, and principal variation
- User-enabled draggable floating launcher and compact panel
- Android overlay permission flow and persistent foreground notification
- CI verification of APK signature, package metadata, archive integrity, and SHA-256

## Technology

- Kotlin and native Android
- Jetpack Compose
- Gradle Kotlin DSL
- Stockfish 19 from the official `sf_19` source tag

## Requirements

- Android 9.0 (API 28) or newer
- ARM64 Android device (`arm64-v8a`) for the current engine build

## Floating launcher

1. Open KiChess.
2. Tap **Enable floating**.
3. Allow KiChess to display over other apps in Android settings.
4. Return to KiChess and tap **Enable floating** again.
5. Drag the knight button to reposition it. Tap it to open the compact panel.
6. Use **Close floating** in the panel to stop the service.

The floating launcher is a quick-access overlay. It does not capture, inspect, or read the content of other apps. Board capture and automatic position recognition are not implemented yet.

## Using the analysis prototype

1. Paste a position in FEN notation, or keep the default starting position.
2. Optionally enter your move in UCI coordinate notation, for example `e2e4`.
3. Select **Analyze position**.
4. Review the engine's best move, evaluation, candidate lines, and opponent reply.

Move-review labels are heuristic estimates based on centipawn loss. They are not official Chess.com classifications and can be unavailable in positions with mate scores or non-exact engine bounds.

## Current limitations

- The board is currently a visual analysis board, not a fully interactive legal-move editor.
- Positions are loaded through FEN; PGN import and move-history navigation are not implemented yet.
- Move review accepts one UCI coordinate move at a time.
- Threat Detection and automatic tactical motif recognition are not implemented yet.
- Floating mode currently provides a draggable quick-access bubble and panel, not live Stockfish analysis controls.
- Board selection, screen capture, and automatic piece recognition are not implemented.
- Only Android arm64 is packaged. Other ABIs are not included.
- The executable has been compiled and packaged in CI, but launch and analysis still require on-device testing.

## APK signing, verification, and downloads

Every APK distributed by KiChess must be signed. The Android Gradle debug build automatically signs the APK with its debug key, so no custom keystore or GitHub signing secrets are required.

CI verifies the APK signature with Android SDK `apksigner`, checks package metadata and archive integrity, and calculates a SHA-256 checksum before publishing the direct APK asset.

This is a convenient test-build setup, not a permanent release signing identity. If a future build uses a different debug key, Android may refuse to install it over the currently installed copy. In that case, uninstall the old KiChess first, then install the new APK. Uninstalling removes the app's local data.

Download the direct APK asset from the latest successful [GitHub Actions run](https://github.com/onlyvel/KiChess/actions). No ZIP extraction is needed.

## Mobile engine configuration

Stockfish starts with 2 search threads and a 128 MB hash table to balance analysis speed, memory use, and sustained CPU load on Android phones. Longer or deeper searches can still increase battery use and device temperature.

## Engine packaging

The Android CI workflow checks out the official Stockfish 19 source, downloads its NNUE networks, and compiles an Android arm64 executable with the Android NDK. The executable is packaged as:

```
app/src/main/jniLibs/arm64-v8a/libstockfish.so
```

Android extracts this executable into the app's native library directory. `StockfishRuntime` resolves it for the UCI process wrapper.

## Build

For a local build, open the repository in Android Studio and build the app configuration. Android Gradle Plugin 8.13.2 and Kotlin 2.2.20 are configured.

## License

KiChess is licensed under GPL-3.0. Stockfish is also distributed under GPL-3.0. The official Stockfish source is checked out at the `sf_19` release tag during CI. Include the corresponding license and required source/code notices when distributing builds containing Stockfish.


## Browser PWA

KiChess also has a browser-based PWA in the `web/` directory. It is designed to run the official Stockfish 19 WebAssembly build locally in a browser worker. It does not send positions to an engine server and does not require an API key.

The **KiChess Web PWA** workflow builds the Stockfish 19 WASM engine and packages the complete static website as the `kichess-pwa-site` Actions artifact. Download and extract that artifact, then publish its contents as the site root on an HTTPS static host. The included service worker caches the app shell and same-origin engine files for later offline use.

The first browser version includes FEN position loading, a visual board, depth and MultiPV controls, and local engine analysis. Automatic board capture/recognition, PGN import, and a full legal-move editor are not included yet. Browser analysis speed depends on the phone and is not guaranteed to finish within one second.


## KiChess Browser PWA

A separate browser PWA lives in `web/`. It uses Stockfish 19's lite single-threaded WebAssembly worker locally, plus chess.js for legal move entry and PGN review. The Android project remains intact.

Run **Actions → KiChess Web PWA**. When successful, download the `kichess-pwa-site` artifact and publish its extracted contents to an HTTPS static host. The service worker precaches the app, chess rules module, and engine files for offline use after the first successful load.

The current browser build supports legal board moves, undo/reset/flip, FEN loading, PGN import, and local Stockfish analysis. It is intended for practice and post-game review. Automatic screen capture and board recognition are not included.
