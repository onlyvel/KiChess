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
