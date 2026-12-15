package dev.kichess.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

/** UCI process wrapper. The executable must be a real Android-compatible Stockfish binary. */
class UciEngine(private val executable: File) {
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    val isRunning: Boolean get() = process?.isAlive == true

    suspend fun start(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(executable.isFile) { "Stockfish binary not found: ${executable.absolutePath}" }
            check(executable.canExecute()) { "Stockfish binary is not executable" }
            val child = ProcessBuilder(executable.absolutePath).redirectErrorStream(true).start()
            process = child
            writer = BufferedWriter(OutputStreamWriter(child.outputStream))
            reader = BufferedReader(InputStreamReader(child.inputStream))
            send("uci")
            await("uciok", 10)
            send("isready")
            await("readyok", 10)
        }.onFailure { stop() }
    }

    suspend fun analyze(fen: String, depth: Int = 15): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(fen.isNotBlank()) { "FEN must not be blank" }
            require(depth in 1..40) { "Depth must be between 1 and 40" }
            check(isRunning) { "Engine is not running" }
            send("position fen $fen")
            send("go depth $depth")
            val result = mutableListOf<String>()
            while (true) {
                val line = checkNotNull(reader).readLine() ?: error("Engine process ended unexpectedly")
                result += line
                if (line.startsWith("bestmove ")) break
            }
            result.joinToString("\n")
        }
    }

    suspend fun stop() = withContext(Dispatchers.IO) {
        runCatching { send("quit") }
        process?.let { child ->
            if (!child.waitFor(700, TimeUnit.MILLISECONDS)) {
                child.destroy()
                if (!child.waitFor(300, TimeUnit.MILLISECONDS)) child.destroyForcibly()
            }
        }
        process = null
        writer = null
        reader = null
    }

    private fun send(command: String) {
        val sink = checkNotNull(writer) { "Engine input is unavailable" }
        sink.write(command)
        sink.newLine()
        sink.flush()
    }

    private fun await(expected: String, timeoutSeconds: Long) {
        val source = checkNotNull(reader)
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds)
        while (System.nanoTime() < deadline) {
            check(process?.isAlive == true) { "Stockfish stopped during startup" }
            if (source.ready()) {
                if (source.readLine()?.trim() == expected) return
            } else Thread.sleep(10)
        }
        error("Timed out waiting for UCI response: $expected")
    }
}
