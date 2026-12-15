# KiChess Browser PWA

KiChess PWA runs Stockfish 19 locally in a browser Web Worker using WebAssembly. It does not send positions to an engine server and does not need an API key.

## Engine build

The GitHub Actions workflow downloads the published Stockfish.js 19.0.2 **lite single-threaded** browser build. The JS worker and its matching WASM file are packaged together under `engine/`. This smaller single-threaded build works on ordinary HTTPS static hosting without SharedArrayBuffer or cross-origin isolation headers.

The app shell and engine files are precached by the service worker. The first visit requires internet to download the site and engine; after successful installation/cache, the PWA can be reopened offline.

## Build

Open **Actions → KiChess Web PWA** and wait for the workflow to finish. Download the `kichess-pwa-site` artifact and extract it. Publish the extracted contents as the website root on an HTTPS static host.

## Current features

- Responsive mobile-first KiChess interface.
- FEN position input and visual board.
- Stockfish 19 local WASM engine.
- Depth and MultiPV settings.
- Best move, evaluation, principal variations, elapsed engine time.
- Stop analysis and reset position.
- Offline app shell and cached engine.

## Current limitations

This is an initial study/review build. The board is currently a FEN visualizer, not a complete legal-move editor. Automatic screen capture, automatic board recognition, and PGN import are not implemented. Analysis time depends on device performance and is not guaranteed to finish within one second.

## License

Stockfish.js is distributed under GPL-3.0. The corresponding license is included at `engine/Stockfish-COPYING.txt`.
