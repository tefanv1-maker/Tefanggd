package com.example

import com.example.engine.CircuitGenerator
import com.example.model.GameMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitGeneratorTest {

    @Test
    fun `generated puzzles are solvable and have anchors from level 3`() {
        for (level in 1..10) {
            val board = CircuitGenerator.generate(GameMode.RELAX, level, seed = level.toLong() * 31L)
            assertEquals(25, board.tiles.size)
            assertFalse("Board should not start already solved at level $level", board.solved)

            val anchorCount = board.tiles.count { it.isAnchor }
            if (level < 3) {
                assertEquals(0, anchorCount)
            } else {
                assertTrue("Level $level should have locked anchors", anchorCount > 0)
            }
            assertTrue("Should have bonus energy node", board.totalBonusNodes >= 1)

            // Solve every tile to its solutionRotation and confirm 0 leaks and 100% powered
            val solvedTiles = board.tiles.map { tile ->
                tile.copy(rotation = tile.solutionRotation)
            }
            val solvedEval = CircuitGenerator.evaluateBoard(board.copy(tiles = solvedTiles))
            assertTrue("Level $level must be 100% solvable", solvedEval.solved)
            assertEquals(0, solvedEval.leakCount)
            assertEquals(25, solvedEval.poweredCount)
        }
    }

    @Test
    fun `challenge 7x7 puzzle and hints work cleanly`() {
        val board = CircuitGenerator.generate(GameMode.CHALLENGE, level = 5, seed = 999L)
        assertEquals(49, board.tiles.size)
        assertEquals(2, board.hintsRemaining)

        val afterHint = CircuitGenerator.applyHint(board)
        assertNotNull(afterHint)
        assertEquals(1, afterHint!!.hintsRemaining)

        // Solving all tiles produces 49 powered and 0 leaks
        val solvedTiles = afterHint.tiles.map { it.copy(rotation = it.solutionRotation) }
        val solved = CircuitGenerator.evaluateBoard(afterHint.copy(tiles = solvedTiles))
        assertTrue(solved.solved)
        assertEquals(0, solved.leakCount)
        assertEquals(49, solved.poweredCount)
    }
}
