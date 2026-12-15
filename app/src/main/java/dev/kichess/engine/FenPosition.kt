package dev.kichess.engine

import java.util.Locale
import kotlin.math.abs

enum class SideToMove {
    WHITE,
    BLACK
}

data class FenPosition(
    val board: String,
    val sideToMove: SideToMove,
    val castling: String,
    val enPassant: String,
    val halfmoveClock: Int,
    val fullmoveNumber: Int
) {
    companion object {
        fun parse(fen: String): Result<FenPosition> = runCatching {
            val fields = fen.trim().split(Regex("\\s+"))
            require(fields.size == 6) { "FEN must contain exactly six fields" }

            val ranks = fields[0].split("/")
            require(ranks.size == 8) { "FEN board must contain eight ranks" }

            val expandedRanks = ranks.mapIndexed { index, rank ->
                var squares = 0
                val expanded = buildList {
                    rank.forEach { symbol ->
                        when {
                            symbol in '1'..'8' -> {
                                val count = symbol.digitToInt()
                                squares += count
                                repeat(count) { add(' ') }
                            }
                            symbol in "pnbrqkPNBRQK" -> {
                                squares += 1
                                add(symbol)
                            }
                            else -> error("Invalid piece placement in rank ${8 - index}")
                        }
                    }
                }
                require(squares == 8) {
                    "Each FEN rank must describe exactly eight squares"
                }
                expanded
            }

            val pieces = expandedRanks.flatten()
            require(pieces.count { it == 'K' } == 1) {
                "FEN must contain exactly one white king"
            }
            require(pieces.count { it == 'k' } == 1) {
                "FEN must contain exactly one black king"
            }
            require(expandedRanks.first().none { it == 'P' || it == 'p' } &&
                expandedRanks.last().none { it == 'P' || it == 'p' }) {
                "Pawns cannot be placed on the first or eighth rank"
            }

            val whiteKing = pieces.indexOf('K')
            val blackKing = pieces.indexOf('k')
            val whiteFile = whiteKing % 8
            val whiteRank = whiteKing / 8
            val blackFile = blackKing % 8
            val blackRank = blackKing / 8
            require(
                maxOf(abs(whiteFile - blackFile), abs(whiteRank - blackRank)) > 1
            ) { "Kings cannot occupy adjacent squares" }

            val side = when (fields[1]) {
                "w" -> SideToMove.WHITE
                "b" -> SideToMove.BLACK
                else -> error("FEN active color must be 'w' or 'b'")
            }

            val castling = fields[2]
            require(
                castling == "-" ||
                    (castling.all { it in "KQkq" } &&
                        castling.toSet().size == castling.length)
            ) { "Invalid FEN castling field" }

            val enPassant = fields[3]
            require(
                enPassant == "-" ||
                    (Regex("^[a-h][36]$").matches(enPassant) &&
                        ((side == SideToMove.WHITE && enPassant.endsWith("6")) ||
                            (side == SideToMove.BLACK && enPassant.endsWith("3"))))
            ) { "Invalid FEN en-passant square for the active color" }

            val halfmove = fields[4].toIntOrNull()
                ?: error("Invalid FEN halfmove clock")
            val fullmove = fields[5].toIntOrNull()
                ?: error("Invalid FEN fullmove number")
            require(halfmove >= 0) { "FEN halfmove clock cannot be negative" }
            require(fullmove >= 1) { "FEN fullmove number must be at least 1" }

            FenPosition(
                board = fields[0],
                sideToMove = side,
                castling = castling,
                enPassant = enPassant,
                halfmoveClock = halfmove,
                fullmoveNumber = fullmove
            )
        }
    }
}

/** UCI scores are reported from the side-to-move perspective. */
object EvaluationFormatter {
    fun toWhitePerspective(score: UciScore, sideToMove: SideToMove): UciScore {
        if (sideToMove == SideToMove.WHITE) return score

        val invertedBound = when (score.bound) {
            ScoreBound.EXACT -> ScoreBound.EXACT
            ScoreBound.LOWER -> ScoreBound.UPPER
            ScoreBound.UPPER -> ScoreBound.LOWER
        }

        return score.copy(
            centipawns = score.centipawns?.unaryMinus(),
            mateIn = score.mateIn?.unaryMinus(),
            bound = invertedBound
        )
    }

    fun pawns(score: UciScore, sideToMove: SideToMove): Double? {
        val whiteScore = toWhitePerspective(score, sideToMove)
        return whiteScore.centipawns?.div(100.0)
    }

    fun display(score: UciScore, sideToMove: SideToMove): String {
        val whiteScore = toWhitePerspective(score, sideToMove)
        return when {
            whiteScore.mateIn != null -> {
                val mate = whiteScore.mateIn
                if (mate > 0) "M$mate" else "-M${kotlin.math.abs(mate)}"
            }
            whiteScore.centipawns != null -> {
                val value = whiteScore.centipawns / 100.0
                when {
                    value > 0 -> "+${String.format(Locale.US, "%.2f", value)}"
                    value < 0 -> String.format(Locale.US, "%.2f", value)
                    else -> "0.00"
                }
            }
            else -> "—"
        }
    }
}
