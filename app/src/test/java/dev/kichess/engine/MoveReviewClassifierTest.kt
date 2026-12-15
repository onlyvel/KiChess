package dev.kichess.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoveReviewClassifierTest {
    @Test
    fun combinesScoresFromOppositeSideToMovePerspectives() {
        val result = MoveReviewClassifier.classify(
            playedMove = "g1f3",
            bestMove = "e2e4",
            bestPositionScore = UciScore(centipawns = 100),
            afterPlayedMoveScore = UciScore(centipawns = -30)
        )

        assertEquals(70, result?.centipawnLoss)
        assertEquals(MoveQuality.GOOD, result?.quality)
    }

    @Test
    fun bestMoveHasNoCentipawnLoss() {
        val result = MoveReviewClassifier.classify(
            playedMove = "e2e4",
            bestMove = "e2e4",
            bestPositionScore = UciScore(centipawns = 45),
            afterPlayedMoveScore = UciScore(centipawns = -20)
        )

        assertEquals(0, result?.centipawnLoss)
        assertEquals(MoveQuality.BEST, result?.quality)
    }

    @Test
    fun doesNotClassifyMateScoresOrBoundedScores() {
        assertNull(
            MoveReviewClassifier.classify(
                "g1f3", "e2e4",
                UciScore(mateIn = 3),
                UciScore(centipawns = -20)
            )
        )
        assertNull(
            MoveReviewClassifier.classify(
                "g1f3", "e2e4",
                UciScore(centipawns = 80, bound = ScoreBound.LOWER),
                UciScore(centipawns = -20)
            )
        )
    }
}
