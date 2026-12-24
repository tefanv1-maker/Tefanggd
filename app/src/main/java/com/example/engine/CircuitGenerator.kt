package com.example.engine

import com.example.model.CircuitBoardState
import com.example.model.CircuitTile
import com.example.model.Direction
import com.example.model.GameMode
import com.example.model.rotateMaskClockwise
import kotlin.random.Random

object CircuitGenerator {

    /**
     * Generates a 100% solvable, leak-free circuit puzzle using a Randomized Spanning Tree
     * rooted near the center of the board.
     */
    fun generate(mode: GameMode, level: Int, seed: Long = System.nanoTime()): CircuitBoardState {
        val random = Random(seed)
        val size = mode.gridSize
        val sourceRow = size / 2
        val sourceCol = size / 2

        val masks = Array(size) { IntArray(size) }
        val visited = Array(size) { BooleanArray(size) }

        // Randomized Growing-Tree Spanning Tree from center power source
        val frontier = mutableListOf(sourceRow to sourceCol)
        visited[sourceRow][sourceCol] = true

        while (frontier.isNotEmpty()) {
            // Mix newest (70%) and random (30%) for winding, engaging circuit branches
            val idx = if (random.nextFloat() < 0.7f) frontier.lastIndex else random.nextInt(frontier.size)
            val (r, c) = frontier[idx]

            val unvisitedNeighbors = Direction.entries.mapNotNull { dir ->
                val nr = r + dir.dRow
                val nc = c + dir.dCol
                if (nr in 0 until size && nc in 0 until size && !visited[nr][nc]) {
                    Triple(nr, nc, dir)
                } else {
                    null
                }
            }

            if (unvisitedNeighbors.isEmpty()) {
                frontier.removeAt(idx)
            } else {
                val (nr, nc, dir) = unvisitedNeighbors[random.nextInt(unvisitedNeighbors.size)]
                masks[r][c] = masks[r][c] or dir.bit
                masks[nr][nc] = masks[nr][nc] or dir.opposite().bit
                visited[nr][nc] = true
                frontier.add(nr to nc)
            }
        }

        // Select locked anchor tiles from level 3+ (excluding source)
        val nonSourceCoords = buildList {
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (r != sourceRow || c != sourceCol) {
                        add(r to c)
                    }
                }
            }
        }.shuffled(random)

        val anchorCount = when {
            level < 3 -> 0
            level < 5 -> 1
            level < 8 -> 2
            else -> 3
        }.coerceAtMost((size * size) / 6)

        val anchorSet = nonSourceCoords
            .filter { (r, c) -> masks[r][c] != 0xF } // Prefer non-cross tiles for meaningful anchors
            .take(anchorCount)
            .toSet()

        // Select 1-2 Bonus Energy Nodes (+50 pts each), preferring non-source, non-anchor branch tips or nodes
        val bonusCount = if (size >= 7) 2 else if (level >= 2) 2 else 1
        val bonusCandidates = nonSourceCoords
            .filter { it !in anchorSet }
            .sortedBy { (r, c) -> Integer.bitCount(masks[r][c]) } // Prefer terminals / elbows first
        val bonusSet = bonusCandidates.take(bonusCount).toSet()

        // Build tiles and scramble non-anchor tiles
        val tiles = MutableList(size * size) { index ->
            val r = index / size
            val c = index % size
            val solutionMask = masks[r][c]
            val isSource = (r == sourceRow && c == sourceCol)
            val isAnchor = (r to c) in anchorSet
            val isBonus = (r to c) in bonusSet

            val scrambleSteps = if (isAnchor || solutionMask == 0xF) {
                0
            } else {
                // Random 1..3 steps clockwise so solution is hidden
                random.nextInt(1, 4)
            }

            // Since baseMask = solutionMask, solutionRotation = 0
            // We want starting rotation such that it needs rotation; rotate by scrambleSteps
            CircuitTile(
                row = r,
                col = c,
                baseMask = solutionMask,
                rotation = scrambleSteps,
                solutionRotation = 0,
                isSource = isSource,
                isAnchor = isAnchor,
                isBonusNode = isBonus,
                isPowered = false,
                isHinted = false,
                tapCount = scrambleSteps
            )
        }

        // Ensure board is not trivially solved at start
        var evaluated = evaluateBoard(
            CircuitBoardState(
                mode = mode,
                level = level,
                gridSize = size,
                tiles = tiles,
                sourceRow = sourceRow,
                sourceCol = sourceCol,
                poweredCount = 0,
                totalPipeCount = tiles.size,
                leakCount = 0,
                bonusNodesPowered = 0,
                totalBonusNodes = bonusSet.size,
                hintsRemaining = 2,
                moves = 0,
                solved = false
            )
        )

        if (evaluated.solved) {
            val idxToBreak = tiles.indexOfFirst { !it.isAnchor && !it.isSymmetricAllAround }
            if (idxToBreak >= 0) {
                val t = tiles[idxToBreak]
                val nextRot = (t.rotation + 1) % 4
                tiles[idxToBreak] = t.copy(rotation = nextRot, tapCount = nextRot)
                evaluated = evaluateBoard(evaluated.copy(tiles = tiles))
            }
        }

        return evaluated
    }

    /**
     * Rotates the tile at (row, col) 90 degrees clockwise if not locked.
     */
    fun rotateTile(state: CircuitBoardState, row: Int, col: Int): CircuitBoardState {
        if (state.solved) return state
        val index = row * state.gridSize + col
        val tile = state.tiles.getOrNull(index) ?: return state
        if (tile.isAnchor) return state

        val updatedTiles = state.tiles.toMutableList()
        updatedTiles[index] = tile.copy(
            rotation = (tile.rotation + 1) % 4,
            tapCount = tile.tapCount + 1
        )
        return evaluateBoard(
            state.copy(
                tiles = updatedTiles,
                moves = state.moves + 1
            )
        )
    }

    /**
     * Uses 1 hint to snap an incorrect unlocked tile into its solved orientation.
     */
    fun applyHint(state: CircuitBoardState): CircuitBoardState? {
        if (state.solved || state.hintsRemaining <= 0) return null

        // Prioritize unpowered or leaking unlocked tiles whose activeMask != solutionMask
        val candidateIndex = state.tiles.indexOfFirst { tile ->
            !tile.isAnchor && tile.activeMask != tile.solutionMask
        }
        if (candidateIndex < 0) return null

        val tile = state.tiles[candidateIndex]
        val delta = ((tile.solutionRotation - tile.rotation) % 4 + 4) % 4
        val updatedTiles = state.tiles.toMutableList()
        updatedTiles[candidateIndex] = tile.copy(
            rotation = tile.solutionRotation,
            tapCount = tile.tapCount + if (delta == 0) 4 else delta,
            isHinted = true
        )

        return evaluateBoard(
            state.copy(
                tiles = updatedTiles,
                hintsRemaining = state.hintsRemaining - 1,
                moves = state.moves + 1
            )
        )
    }

    /**
     * Runs Breadth-First Search (BFS) from the center power source and checks for any open leaks.
     */
    fun evaluateBoard(state: CircuitBoardState): CircuitBoardState {
        val size = state.gridSize
        val tiles = state.tiles
        val powered = BooleanArray(tiles.size)
        val queue = ArrayDeque<Int>()

        val startIndex = state.sourceRow * size + state.sourceCol
        if (startIndex in tiles.indices) {
            powered[startIndex] = true
            queue.addLast(startIndex)
        }

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val tile = tiles[idx]
            val mask = tile.activeMask

            for (dir in Direction.entries) {
                if ((mask and dir.bit) == 0) continue
                val nr = tile.row + dir.dRow
                val nc = tile.col + dir.dCol
                if (nr !in 0 until size || nc !in 0 until size) continue
                val nIdx = nr * size + nc
                if (powered[nIdx]) continue

                val neighbor = tiles[nIdx]
                if ((neighbor.activeMask and dir.opposite().bit) != 0) {
                    powered[nIdx] = true
                    queue.addLast(nIdx)
                }
            }
        }

        // Count open leaks across the entire board (any port pointing to wall or non-reciprocating tile)
        var leakCount = 0
        for (tile in tiles) {
            val mask = tile.activeMask
            for (dir in Direction.entries) {
                if ((mask and dir.bit) == 0) continue
                val nr = tile.row + dir.dRow
                val nc = tile.col + dir.dCol
                if (nr !in 0 until size || nc !in 0 until size) {
                    leakCount++
                } else {
                    val neighbor = tiles[nr * size + nc]
                    if ((neighbor.activeMask and dir.opposite().bit) == 0) {
                        leakCount++
                    }
                }
            }
        }

        var poweredCount = 0
        var bonusPowered = 0
        val updatedTiles = tiles.mapIndexed { idx, tile ->
            val isPow = powered[idx]
            if (isPow) {
                poweredCount++
                if (tile.isBonusNode) bonusPowered++
            }
            tile.copy(isPowered = isPow)
        }

        val solved = poweredCount == updatedTiles.size && leakCount == 0

        return state.copy(
            tiles = updatedTiles,
            poweredCount = poweredCount,
            totalPipeCount = updatedTiles.size,
            leakCount = leakCount,
            bonusNodesPowered = bonusPowered,
            solved = solved
        )
    }

    /**
     * Checks whether a single port of a tile is currently leaking (unmatched) for visual warning dot.
     */
    fun hasOpenPortLeak(state: CircuitBoardState, tile: CircuitTile, dir: Direction): Boolean {
        if ((tile.activeMask and dir.bit) == 0) return false
        val nr = tile.row + dir.dRow
        val nc = tile.col + dir.dCol
        if (nr !in 0 until state.gridSize || nc !in 0 until state.gridSize) return true
        val neighbor = state.tiles[nr * state.gridSize + nc]
        return (neighbor.activeMask and dir.opposite().bit) == 0
    }
}
