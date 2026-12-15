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

Every APK distributed by KiChess is signed. Android checks the APK's embedded cryptographic signature during installation; the `apksigner` program is a build-time tool and does not need to be installed inside KiChess or on the phone.

The CI workflow now explicitly runs Android SDK Build Tools' `apksigner` to sign the distributable APK and then verify its signature, package metadata, archive integrity, and SHA-256 checksum.

### Persistent signing identity

For updates to install over an existing KiChess installation, every release must use the same private signing key. Configure these GitHub Actions repository secrets:

- `KICHESS_KEYSTORE_BASE64`: Base64-encoded Java keystore (.jks or .keystore).
- `KICHESS_KEYSTORE_PASSWORD`: keystore password.
- `KICHESS_KEY_ALIAS`: signing key alias.
- `KICHESS_KEY_PASSWORD`: signing key password.

Create or choose the release keystore once, keep a secure offline backup, and never regenerate it for later releases. To encode it before adding the secret, use `base64 -w 0 kichess-release.jks` on Linux, or an equivalent Base64 encoder. Add the resulting value and the three passwords/alias under **GitHub → KiChess → Settings → Secrets and variables → Actions → New repository secret**.

The workflow uses this same keystore on every future build when all four secrets are present. If the secrets are not configured, CI deliberately falls back to the automatically debug-signed APK. That fallback is installable, but it does not provide a stable release identity and may not install as an update over an APK signed by a different debug key.

Never commit the keystore or its passwords to this public repository. Losing the release keystore means future builds cannot update installations signed with that key.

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
