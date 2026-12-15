package dev.kichess.engine

enum class ScoreBound {
    EXACT,
    LOWER,
    UPPER
}

data class UciScore(
    val centipawns: Int? = null,
    val mateIn: Int? = null,
    val bound: ScoreBound = ScoreBound.EXACT
)

data class UciAnalysisLine(
    val depth: Int? = null,
    val selectiveDepth: Int? = null,
    val multiPv: Int = 1,
    val score: UciScore? = null,
    val nodes: Long? = null,
    val nodesPerSecond: Long? = null,
    val timeMs: Long? = null,
    val principalVariation: List<String> = emptyList()
)

data class UciBestMove(
    val move: String,
    val ponder: String? = null
)

/**
 * Parses the useful, stable subset of Stockfish's UCI output.
 * Scores are kept in UCI's reported perspective; callers must convert them
 * to the board's chosen perspective before displaying them.
 */
object UciParser {
    fun parseInfo(line: String): UciAnalysisLine? {
        if (!line.startsWith("info ")) return null

        val tokens = line.trim().split(Regex("\\s+"))
        var depth: Int? = null
        var selectiveDepth: Int? = null
        var multiPv = 1
        var score: UciScore? = null
        var nodes: Long? = null
        var nps: Long? = null
        var time: Long? = null
        var pv: List<String> = emptyList()
        var index = 1

        while (index < tokens.size) {
            when (tokens[index]) {
                "depth" -> depth = tokens.getOrNull(index + 1)?.toIntOrNull().also { index++ }
                "seldepth" -> selectiveDepth = tokens.getOrNull(index + 1)?.toIntOrNull().also { index++ }
                "multipv" -> multiPv = tokens.getOrNull(index + 1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1.also { index++ }
                "nodes" -> nodes = tokens.getOrNull(index + 1)?.toLongOrNull().also { index++ }
                "nps" -> nps = tokens.getOrNull(index + 1)?.toLongOrNull().also { index++ }
                "time" -> time = tokens.getOrNull(index + 1)?.toLongOrNull().also { index++ }
                "score" -> {
                    val kind = tokens.getOrNull(index + 1)
                    val value = tokens.getOrNull(index + 2)?.toIntOrNull()
                    if (kind == "cp" && value != null) score = UciScore(centipawns = value)
                    if (kind == "mate" && value != null) score = UciScore(mateIn = value)
                    index += 2
                    val bound = tokens.getOrNull(index + 1)
                    if (bound == "lowerbound") {
                        score = score?.copy(bound = ScoreBound.LOWER)
                        index++
                    } else if (bound == "upperbound") {
                        score = score?.copy(bound = ScoreBound.UPPER)
                        index++
                    }
                }
                "pv" -> {
                    pv = tokens.drop(index + 1).filter { it.isNotBlank() }
                    break
                }
            }
            index++
        }

        return UciAnalysisLine(
            depth = depth,
            selectiveDepth = selectiveDepth,
            multiPv = multiPv,
            score = score,
            nodes = nodes,
            nodesPerSecond = nps,
            timeMs = time,
            principalVariation = pv
        )
    }

    fun parseBestMove(line: String): UciBestMove? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.size < 2 || tokens[0] != "bestmove") return null
        val move = tokens[1]
        if (move == "(none)" || move == "0000") return UciBestMove(move)
        val ponderIndex = tokens.indexOf("ponder")
        val ponder = tokens.getOrNull(ponderIndex + 1).takeIf { ponderIndex >= 0 }
        return UciBestMove(move = move, ponder = ponder)
    }
}
