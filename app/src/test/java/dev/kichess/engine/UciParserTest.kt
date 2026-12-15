package dev.kichess.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UciParserTest {
    @Test
    fun parsesCentipawnInfoAndPrincipalVariation() {
        val parsed = UciParser.parseInfo(
            "info depth 18 seldepth 25 multipv 1 score cp 34 nodes 120000 nps 800000 time 150 pv e2e4 e7e5 g1f3"
        )

        assertEquals(18, parsed?.depth)
        assertEquals(25, parsed?.selectiveDepth)
        assertEquals(1, parsed?.multiPv)
        assertEquals(34, parsed?.score?.centipawns)
        assertEquals(120000L, parsed?.nodes)
        assertEquals(800000L, parsed?.nodesPerSecond)
        assertEquals(150L, parsed?.timeMs)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), parsed?.principalVariation)
    }

    @Test
    fun parsesMateScoreAndBounds() {
        val parsed = UciParser.parseInfo("info depth 20 multipv 2 score mate -3 upperbound pv a1a8")
        assertEquals(2, parsed?.multiPv)
        assertEquals(-3, parsed?.score?.mateIn)
        assertEquals(ScoreBound.UPPER, parsed?.score?.bound)
    }

    @Test
    fun parsesBestMoveAndPonder() {
        val parsed = UciParser.parseBestMove("bestmove e2e4 ponder e7e5")
        assertEquals("e2e4", parsed?.move)
        assertEquals("e7e5", parsed?.ponder)
    }

    @Test
    fun ignoresUnrelatedLines() {
        assertNull(UciParser.parseInfo("uciok"))
        assertNull(UciParser.parseBestMove("info depth 10"))
    }
}
