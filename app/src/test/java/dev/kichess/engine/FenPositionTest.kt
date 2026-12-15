package dev.kichess.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FenPositionTest {
    @Test
    fun parsesStartingPosition() {
        val result = FenPosition.parse(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        )

        assertTrue(result.isSuccess)
        assertEquals(SideToMove.WHITE, result.getOrThrow().sideToMove)
        assertEquals(1, result.getOrThrow().fullmoveNumber)
    }

    @Test
    fun rejectsMalformedBoardRank() {
        val result = FenPosition.parse(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBN w KQkq - 0 1"
        )

        assertFalse(result.isSuccess)
    }

    @Test
    fun convertsBlackToMoveScoreToWhitePerspective() {
        val score = UciScore(centipawns = 125)
        val converted = EvaluationFormatter.toWhitePerspective(score, SideToMove.BLACK)

        assertEquals(-125, converted.centipawns)
        assertEquals("-1.25", EvaluationFormatter.display(score, SideToMove.BLACK))
    }

    @Test
    fun flipsScoreBoundWhenPerspectiveIsInverted() {
        val lowerBound = UciScore(centipawns = 80, bound = ScoreBound.LOWER)
        val converted = EvaluationFormatter.toWhitePerspective(lowerBound, SideToMove.BLACK)

        assertEquals(-80, converted.centipawns)
        assertEquals(ScoreBound.UPPER, converted.bound)
    }

    @Test
    fun classifiesPlayedBestMoveAsBest() {
        val review = MoveReviewClassifier.classify(
            playedMove = "e2e4",
            bestMove = "e2e4",
            bestPositionScore = UciScore(centipawns = 25),
            afterPlayedMoveScore = UciScore(centipawns = -25)
        )

        assertEquals(MoveQuality.BEST, review?.quality)
        assertEquals(0, review?.centipawnLoss)
    }

    @Test
    fun classifiesCentipawnLoss() {
        val review = MoveReviewClassifier.classify(
            playedMove = "d2d4",
            bestMove = "e2e4",
            bestPositionScore = UciScore(centipawns = 30),
            afterPlayedMoveScore = UciScore(centipawns = 70)
        )

        assertEquals(100, review?.centipawnLoss)
        assertEquals(MoveQuality.INACCURACY, review?.quality)
    }

    @Test
    fun doesNotClassifyMateScoresAsCentipawnLoss() {
        val review = MoveReviewClassifier.classify(
            playedMove = "d2d4",
            bestMove = "e2e4",
            bestPositionScore = UciScore(mateIn = 3),
            afterPlayedMoveScore = UciScore(centipawns = 70)
        )

        assertEquals(null, review)
    }

    @Test
    fun formatsMateScore() {
        assertEquals(
            "M3",
            EvaluationFormatter.display(UciScore(mateIn = 3), SideToMove.WHITE)
        )
    }

    @Test
    fun rejectsPositionWithoutExactlyOneKingPerSide() {
        val result = FenPosition.parse(
            "rnbq1bnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        )
        assertFalse(result.isSuccess)
    }

    @Test
    fun rejectsAdjacentKings() {
        val result = FenPosition.parse("8/8/8/8/8/8/4k3/4K3 w - - 0 1")
        assertFalse(result.isSuccess)
    }

    @Test
    fun rejectsPawnsOnPromotionRanks() {
        val result = FenPosition.parse("4k3/8/8/8/8/8/8/P3K3 w - - 0 1")
        assertFalse(result.isSuccess)
    }

    @Test
    fun rejectsEnPassantSquareForWrongSideToMove() {
        val result = FenPosition.parse(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq e3 0 1"
        )
        assertFalse(result.isSuccess)
    }
}
