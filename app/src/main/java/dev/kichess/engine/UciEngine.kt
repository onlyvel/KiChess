package dev.kichess.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

/** UCI process wrapper for a real Android-compatible Stockfish executable. */
class UciEngine(private val executable: File) {
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    val isRunning: Boolean
        get() = process?.isAlive == true

    suspend fun start(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(executable.isFile) { "Stockfish binary not found: ${executable.absolutePath}" }
            check(executable.canExecute()) { "Stockfish binary is not executable" }

            val child = ProcessBuilder(executable.absolutePath)
                .redirectErrorStream(true)
                .start()

            process = child
            writer = BufferedWriter(OutputStreamWriter(child.outputStream))
            reader = BufferedReader(InputStreamReader(child.inputStream))

            send("uci")
            await("uciok", 15)

            // Conservative mobile tuning: keep memory and sustained CPU use modest.
            send("setoption name Threads value 2")
            send("setoption name Hash value 128")
            send("isready")
            await("readyok", 15)
        }.onFailure {
            stop()
        }
    }

    /** Compatibility method that returns the raw UCI output. */
    suspend fun analyze(fen: String, depth: Int = 15): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                validateAnalysisRequest(fen, depth)
                check(isRunning) { "Engine is not running" }

                send("setoption name MultiPV value 1")
                send("position fen $fen")
                send("go depth $depth")
                readUntilBestMove().joinToString("\n")
            }
        }

    /** Runs a MultiPV search and returns parsed evaluation lines plus the best move. */
    suspend fun analyzeDetailed(
        fen: String,
        depth: Int = 15,
        multiPv: Int = 3
    ): Result<EngineAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            validateAnalysisRequest(fen, depth)
            require(multiPv in 1..5) { "MultiPV must be between 1 and 5" }
            check(isRunning) { "Engine is not running" }

            send("setoption name MultiPV value $multiPv")
            send("position fen $fen")
            send("go depth $depth")
            readDetailedResult()
        }
    }

    /** Finds the opponent's strongest reply after a candidate move. */
    suspend fun analyzeAfterMove(
        fen: String,
        move: String,
        depth: Int = 12
    ): Result<UciBestMove?> = analyzeAfterMoveDetailed(fen, move, depth).map { it.bestMove }

    /** Also returns the evaluation after the candidate move for move-quality review. */
    suspend fun analyzeAfterMoveDetailed(
        fen: String,
        move: String,
        depth: Int = 12
    ): Result<EngineAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            validateAnalysisRequest(fen, depth)
            require(Regex("^[a-h][1-8][a-h][1-8][qrbn]?$").matches(move)) {
                "Move must be in UCI coordinate notation"
            }
            check(isRunning) { "Engine is not running" }

            send("setoption name MultiPV value 1")
            send("position fen $fen moves $move")
            send("go depth $depth")
            readDetailedResult()
        }
    }

    /** Requests the current UCI search to finish and return its bestmove. */
    suspend fun stopAnalysis() = withContext(Dispatchers.IO) {
        if (isRunning) runCatching { send("stop") }
    }

    suspend fun stop() = withContext(Dispatchers.IO) {
        runCatching { send("quit") }
        process?.let { child ->
            if (!child.waitFor(700, TimeUnit.MILLISECONDS)) {
                child.destroy()
                if (!child.waitFor(300, TimeUnit.MILLISECONDS)) {
                    child.destroyForcibly()
                }
            }
        }
        process = null
        writer = null
        reader = null
    }

    private fun readDetailedResult(): EngineAnalysis {
        val latestLines = linkedMapOf<Int, UciAnalysisLine>()
        var bestMove: UciBestMove? = null

        while (bestMove == null) {
            val line = checkNotNull(reader).readLine()
                ?: error("Engine process ended unexpectedly")

            UciParser.parseInfo(line)?.let { parsed ->
                val previous = latestLines[parsed.multiPv]
                if (previous == null || (parsed.depth ?: 0) >= (previous.depth ?: 0)) {
                    latestLines[parsed.multiPv] = parsed
                }
            }

            if (line.startsWith("bestmove ")) {
                bestMove = UciParser.parseBestMove(line)
            }
        }

        return EngineAnalysis(
            bestMove = bestMove,
            lines = latestLines.values.sortedBy { it.multiPv }
        )
    }

    private fun validateAnalysisRequest(fen: String, depth: Int) {
        require(fen.isNotBlank()) { "FEN must not be blank" }
        require(depth in 1..40) { "Depth must be between 1 and 40" }
    }

    private fun readUntilBestMove(): List<String> {
        val output = mutableListOf<String>()
        while (true) {
            val line = checkNotNull(reader).readLine()
                ?: error("Engine process ended unexpectedly")
            output += line
            if (line.startsWith("bestmove ")) return output
        }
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
            } else {
                Thread.sleep(10)
            }
        }

        error("Timed out waiting for UCI response: $expected")
    }
}
