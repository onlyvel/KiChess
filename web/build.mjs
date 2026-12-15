import { cp, mkdir, readdir, copyFile } from "node:fs/promises";
import path from "node:path";

const root = process.cwd();
const output = path.join(root, "dist");
await mkdir(output, { recursive: true });

for (const entry of await readdir(root, { withFileTypes: true })) {
  if (["node_modules", "dist", "package.json", "package-lock.json", "build.mjs", "README.md"].includes(entry.name)) continue;
  const source = path.join(root, entry.name);
  const target = path.join(output, entry.name);
  if (entry.isDirectory()) await cp(source, target, { recursive: true });
  else await copyFile(source, target);
}

const stockfish = path.join(root, "node_modules/stockfish/bin");
const chess = path.join(root, "node_modules/chess.js");
await mkdir(path.join(output, "engine"), { recursive: true });
await mkdir(path.join(output, "vendor"), { recursive: true });
await copyFile(path.join(stockfish, "stockfish-19-lite-single.js"), path.join(output, "engine/stockfish-19-lite-single.js"));
await copyFile(path.join(stockfish, "stockfish-19-lite-single.wasm"), path.join(output, "engine/stockfish-19-lite-single.wasm"));
await copyFile(path.join(root, "node_modules/stockfish/Copying.txt"), path.join(output, "engine/Stockfish-COPYING.txt"));
await cp(path.join(chess, "dist/esm"), path.join(output, "vendor"), { recursive: true });
await copyFile(path.join(chess, "LICENSE"), path.join(output, "vendor/CHESS-LICENSE.txt"));

for (const required of [
  "index.html",
  "manifest.webmanifest",
  "sw.js",
  "app.js",
  "vendor/chess.js",
  "engine/stockfish-19-lite-single.js",
  "engine/stockfish-19-lite-single.wasm"
]) {
  const { stat } = await import("node:fs/promises");
  const info = await stat(path.join(output, required));
  if (!info.isFile() || info.size === 0) throw new Error("Missing build output: " + required);
}
console.log("KiChess PWA built successfully:", output);
