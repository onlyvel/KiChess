package dev.kichess.engine

data class EngineAnalysis(
    val bestMove: UciBestMove?,
    val lines: List<UciAnalysisLine>
) {
    val primaryLine: UciAnalysisLine?
        get() = lines.firstOrNull { it.multiPv == 1 } ?: lines.firstOrNull()

    val evaluation: UciScore?
        get() = primaryLine?.score
}

enum class MoveQuality(val label: String) {
    BEST("Best"),
    EXCELLENT("Excellent"),
    GOOD("Good"),
    INACCURACY("Inaccuracy"),
    MISTAKE("Mistake"),
    BLUNDER("Blunder")
}

data class MoveReviewResult(
    val playedMove: String,
    val bestMove: String,
    val centipawnLoss: Int,
    val quality: MoveQuality
)

/**
 * Compares the root score (player-to-move perspective) with the score after
 * the played move (opponent-to-move perspective).
 */
object MoveReviewClassifier {
    fun classify(
        playedMove: String,
        bestMove: String,
        bestPositionScore: UciScore?,
        afterPlayedMoveScore: UciScore?
    ): MoveReviewResult? {
        if (playedMove.isBlank() || bestMove.isBlank()) return null
        val before = bestPositionScore ?: return null
        val after = afterPlayedMoveScore ?: return null

        if (before.centipawns == null || after.centipawns == null) return null
        if (before.bound != ScoreBound.EXACT || after.bound != ScoreBound.EXACT) return null

        val loss = if (playedMove == bestMove) {
            0
        } else {
            (before.centipawns + after.centipawns).coerceAtLeast(0)
        }

        val quality = when {
            loss <= 10 -> MoveQuality.BEST
            loss <= 30 -> MoveQuality.EXCELLENT
            loss <= 70 -> MoveQuality.GOOD
            loss <= 150 -> MoveQuality.INACCURACY
            loss <= 300 -> MoveQuality.MISTAKE
            else -> MoveQuality.BLUNDER
        }

        return MoveReviewResult(
            playedMove = playedMove,
            bestMove = bestMove,
            centipawnLoss = loss,
            quality = quality
        )
    }
}
