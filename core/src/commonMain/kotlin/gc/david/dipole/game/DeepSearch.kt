/*
 * Copyright (c) 2026 David Aguiar Gonzalez
 *
 * Dipole, the game and its rules, was designed by Mark Steere
 * (Copyright (c) May 2007 by Mark Steere, https://www.marksteeregames.com).
 * This code, an implementation of the game, was developed by David Aguiar Gonzalez.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package gc.david.dipole.game

import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The search behind [Difficulty.Expert]: alpha-beta like [ComputerPlayer]'s, but looking much further
 * ahead in the same time.
 *
 * It plays on one mutable array instead of making a new [GameState] for every move, remembers the
 * positions it has already searched, and follows captures to their end before judging a position. For
 * that it has its own version of the move rules; `DeepSearchTest` checks that they match [DipoleRules].
 *
 * Squares are numbered row * 8 + column, and the board holds the size of each stack: positive for White,
 * negative for Black. A move is packed into one Int: see [pack]. Not safe to use from two threads at once.
 */
internal class DeepSearch(
    private val random: Random = Random.Default,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {

    private val board = IntArray(SQUARES)

    /** 1 when White is to move, -1 when Black is. */
    private var side = 1

    private var whiteCheckers = 0
    private var blackCheckers = 0

    /** Identifies the position, stacks and side to move, in the table. */
    private var hash = 0L

    private val tableKeys = LongArray(TABLE_SIZE)
    private val tableValues = LongArray(TABLE_SIZE)

    /** One list of moves for each ply, reused throughout the search. */
    private val moveLists = Array(MAX_PLY + 1) { IntArray(MAX_MOVES) }
    private val captured = IntArray(MAX_PLY + 1)
    private val passed = BooleanArray(MAX_PLY + 1)

    private var nodes = 0
    private var deadline: TimeMark? = null

    /** The best move for the side to move within [timeBudget], or null if it has none. */
    fun bestMove(state: GameState, timeBudget: Duration, maxDepth: Int = MAX_DEPTH): Move? {
        prepare(state)
        val moves = moveLists[0]
        val count = generate(moves, capturesOnly = false)
        if (count == 0) return null
        // Equally good moves keep this order, so shuffling them varies the computer's play.
        shuffle(moves, count)

        var best = moves[0]
        if (count > 1) {
            val end = timeSource.markNow() + timeBudget
            for (depth in 1..maxDepth) {
                // The first plies always finish, so there is always a sensible move to play.
                if (depth > MIN_DEPTH) deadline = end
                try {
                    val score = searchRoot(moves, count, depth)
                    best = moves[0]
                    if (abs(score) >= WIN - MAX_PLY) break
                } catch (_: OutOfTime) {
                    break
                }
            }
        }

        return unpack(best)
    }

    /**
     * Scores every legal move in [state] for the side to move, all searched equally deep, within
     * [timeBudget]. It doesn't look as far ahead as [bestMove], which can skip moves it knows are worse.
     */
    fun scoreMoves(state: GameState, timeBudget: Duration, maxDepth: Int = MAX_DEPTH): Map<Move, Int> {
        prepare(state)
        val moves = moveLists[0]
        val count = generate(moves, capturesOnly = false)
        val scores = IntArray(count)
        val latest = IntArray(count)

        val end = timeSource.markNow() + timeBudget
        for (depth in 1..maxDepth) {
            if (depth > MIN_DEPTH) deadline = end
            try {
                for (i in 0 until count) latest[i] = scoreRootMove(moves[i], depth, alpha = -INFINITY)
            } catch (_: OutOfTime) {
                break
            }
            latest.copyInto(scores)
            if (scores.all { abs(it) >= WIN - MAX_PLY }) break
        }

        return (0 until count).associate { unpack(moves[it]) to scores[it] }
    }

    private fun prepare(state: GameState) {
        load(state)
        tableKeys.fill(0)
        tableValues.fill(0)
        nodes = 0
        deadline = null
    }

    private fun scoreRootMove(move: Int, depth: Int, alpha: Int): Int {
        play(move, ply = 0)
        try {
            return scoreAfterMove(depth - 1, alpha, INFINITY, ply = 0)
        } finally {
            undo(move, ply = 0)
        }
    }

    /** Searches every move, moves the best one to the front of [moves] and returns its score. */
    private fun searchRoot(moves: IntArray, count: Int, depth: Int): Int {
        var alpha = -INFINITY
        var bestIndex = 0
        for (i in 0 until count) {
            val score = scoreRootMove(moves[i], depth, alpha)
            if (score > alpha) {
                alpha = score
                bestIndex = i
            }
        }
        val best = moves[bestIndex]
        for (i in bestIndex downTo 1) moves[i] = moves[i - 1]
        moves[0] = best
        return alpha
    }

    /** The score for the side that just moved. After a pass the same side moves again. */
    private fun scoreAfterMove(depth: Int, alpha: Int, beta: Int, ply: Int): Int =
        if (passed[ply]) search(depth, alpha, beta, ply + 1) else -search(depth, -beta, -alpha, ply + 1)

    /** Scores the position for the side to move. */
    private fun search(depth: Int, alpha: Int, beta: Int, ply: Int): Int {
        if (whiteCheckers == 0) return if (side == 1) ply - WIN else WIN - ply
        if (blackCheckers == 0) return if (side == 1) WIN - ply else ply - WIN
        if (++nodes and CLOCK_MASK == 0 && deadline?.hasPassedNow() == true) throw OutOfTime()
        if (depth <= 0 || ply >= MAX_PLY) return settle(alpha, beta, ply)

        val slot = (hash and (TABLE_SIZE - 1L)).toInt()
        var tableMove = 0
        if (tableKeys[slot] == hash && tableValues[slot] != 0L) {
            val entry = tableValues[slot]
            tableMove = entryMove(entry)
            if (entryDepth(entry) >= depth) {
                val score = fromTable(entryScore(entry), ply)
                when (entryBound(entry)) {
                    EXACT -> return score
                    LOWER -> if (score >= beta) return score
                    UPPER -> if (score <= alpha) return score
                }
            }
        }

        val moves = moveLists[ply]
        val count = generate(moves, capturesOnly = false)
        order(moves, count, tableMove)

        var a = alpha
        var best = -INFINITY
        var bestMove = 0
        for (i in 0 until count) {
            val move = moves[i]
            play(move, ply)
            val score = try {
                scoreAfterMove(depth - 1, a, beta, ply)
            } finally {
                undo(move, ply)
            }
            if (score > best) {
                best = score
                bestMove = move
            }
            if (best > a) a = best
            if (a >= beta) break
        }

        val bound = if (best >= beta) LOWER else if (best <= alpha) UPPER else EXACT
        tableKeys[slot] = hash
        tableValues[slot] = entry(bestMove, depth, bound, toTable(best, ply))
        return best
    }

    /** At the end of the search: plays out captures only, so no position is judged half way through a trade. */
    private fun settle(alpha: Int, beta: Int, ply: Int): Int {
        val standing = evaluate()
        if (standing >= beta || ply >= MAX_PLY) return standing

        var a = maxOf(alpha, standing)
        var best = standing
        val moves = moveLists[ply]
        val count = generate(moves, capturesOnly = true)
        order(moves, count, tableMove = 0)
        for (i in 0 until count) {
            val move = moves[i]
            play(move, ply)
            val score = when {
                whiteCheckers == 0 || blackCheckers == 0 -> WIN - ply - 1
                passed[ply] -> settle(a, beta, ply + 1)
                else -> -settle(-beta, -a, ply + 1)
            }
            undo(move, ply)
            if (score > best) best = score
            if (best > a) a = best
            if (a >= beta) break
        }
        return best
    }

    /**
     * Checkers first, then room: moving is mandatory and only goes forward, so the side with more rows
     * left ahead of its checkers can wait while the other has to run them off the board.
     */
    private fun evaluate(): Int {
        var room = 0
        for (square in 0 until SQUARES) {
            val stack = board[square]
            if (stack > 0) room += stack * (BOARD_SIZE - square / BOARD_SIZE)
            else if (stack < 0) room += stack * (square / BOARD_SIZE + 1)
        }
        val score = (whiteCheckers - blackCheckers) * CHECKER_VALUE + room * ROOM_VALUE
        return score * side
    }

    // The rules, on the array.

    private fun load(state: GameState) {
        board.fill(0)
        whiteCheckers = 0
        blackCheckers = 0
        hash = 0L
        for ((square, stack) in state.board) {
            setStack(square.row * BOARD_SIZE + square.col, if (stack.owner == Player.White) stack.size else -stack.size)
        }
        side = 1
        if (state.toMove == Player.Black) switchSide()
    }

    private fun setStack(square: Int, stack: Int) {
        val old = board[square]
        if (old > 0) whiteCheckers -= old else blackCheckers += old
        if (stack > 0) whiteCheckers += stack else blackCheckers -= stack
        hash = hash xor keyOf(square, old) xor keyOf(square, stack)
        board[square] = stack
    }

    private fun switchSide() {
        side = -side
        hash = hash xor SIDE_KEY
    }

    /** Fills [into] with the side to move's legal moves, or just its captures, and returns how many. */
    private fun generate(into: IntArray, capturesOnly: Boolean): Int {
        var count = 0
        for (square in 0 until SQUARES) {
            val stack = board[square] * side
            if (stack <= 0) continue
            for (direction in DIRECTIONS.indices) {
                val step = if (DIRECTIONS[direction].isOrthogonal) 2 else 1
                var moved = step
                while (moved <= stack) {
                    if (isLegal(square, direction, moved, capturesOnly)) into[count++] = pack(square, direction, moved)
                    moved += step
                }
            }
        }
        return count
    }

    private fun hasMove(): Boolean {
        for (square in 0 until SQUARES) {
            val stack = board[square] * side
            if (stack <= 0) continue
            for (direction in DIRECTIONS.indices) {
                val step = if (DIRECTIONS[direction].isOrthogonal) 2 else 1
                var moved = step
                while (moved <= stack) {
                    if (isLegal(square, direction, moved, capturesOnly = false)) return true
                    moved += step
                }
            }
        }
        return false
    }

    private fun isLegal(from: Int, direction: Int, moved: Int, capturesOnly: Boolean): Boolean {
        val forward = D_ROW[direction] == side
        val to = target(from, direction, moved)
        if (to < 0) return forward && !capturesOnly
        val there = board[to] * side
        return if (there < 0) -there <= moved else forward && !capturesOnly
    }

    private fun play(move: Int, ply: Int) {
        val from = fromOf(move)
        val moved = countOf(move)
        val to = target(from, directionOf(move), moved)
        captured[ply] = 0
        setStack(from, board[from] - moved * side)
        if (to >= 0) {
            val there = board[to]
            if (there * side < 0) {
                captured[ply] = there
                setStack(to, moved * side)
            } else {
                setStack(to, there + moved * side)
            }
        }
        switchSide()
        passed[ply] = whiteCheckers > 0 && blackCheckers > 0 && !hasMove()
        if (passed[ply]) switchSide()
    }

    private fun undo(move: Int, ply: Int) {
        if (!passed[ply]) switchSide()
        val from = fromOf(move)
        val moved = countOf(move)
        val to = target(from, directionOf(move), moved)
        if (to >= 0) setStack(to, if (captured[ply] != 0) captured[ply] else board[to] - moved * side)
        setStack(from, board[from] + moved * side)
    }

    /** The table's move first, then the biggest captures, so alpha-beta prunes more. */
    private fun order(moves: IntArray, count: Int, tableMove: Int) {
        for (i in 1 until count) {
            val move = moves[i]
            val rank = rank(move, tableMove)
            var j = i - 1
            while (j >= 0 && rank(moves[j], tableMove) < rank) {
                moves[j + 1] = moves[j]
                j--
            }
            moves[j + 1] = move
        }
    }

    private fun rank(move: Int, tableMove: Int): Int {
        if (move == tableMove) return Int.MAX_VALUE
        val to = target(fromOf(move), directionOf(move), countOf(move))
        if (to < 0) return -countOf(move)
        return maxOf(0, -board[to] * side)
    }

    private fun shuffle(moves: IntArray, count: Int) {
        for (i in count - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            moves[i] = moves[j].also { moves[j] = moves[i] }
        }
    }

    /** The legal moves in [state] and the positions they lead to, for checking against [DipoleRules]. */
    internal fun movesAndResults(state: GameState): Map<Move, GameState> {
        load(state)
        val moves = moveLists[0]
        if (whiteCheckers == 0 || blackCheckers == 0) return emptyMap()
        return (0 until generate(moves, capturesOnly = false)).associate { i ->
            play(moves[i], ply = 0)
            val result = current()
            undo(moves[i], ply = 0)
            check(current() == state) { "Undoing ${unpack(moves[i])} didn't restore the position" }
            unpack(moves[i]) to result
        }
    }

    private fun current() = GameState(
        board = board.indices.filter { board[it] != 0 }.associate {
            val owner = if (board[it] > 0) Player.White else Player.Black
            Square(it / BOARD_SIZE, it % BOARD_SIZE) to Stack(owner, abs(board[it]))
        },
        toMove = if (side == 1) Player.White else Player.Black,
    )

    private class OutOfTime : RuntimeException()

    companion object {

        private const val SQUARES = BOARD_SIZE * BOARD_SIZE
        private const val MAX_MOVES = 8 * DipoleRules.STARTING_STACK
        private const val MAX_PLY = 64
        private const val MAX_DEPTH = 40
        private const val MIN_DEPTH = 3
        private const val CLOCK_MASK = 1023

        private const val INFINITY = 1_000_000
        private const val WIN = 100_000

        /** What one checker is worth in the scores. */
        const val CHECKER_VALUE = 100
        private const val ROOM_VALUE = 3

        private const val TABLE_SIZE = 1 shl 17
        private const val EXACT = 1
        private const val LOWER = 2
        private const val UPPER = 3

        private val DIRECTIONS = Direction.entries.toTypedArray()
        private val D_ROW = IntArray(DIRECTIONS.size) { DIRECTIONS[it].dRow }

        /** Where each move lands: a square, or -1 off the board. Indexed by [pack]. */
        private val TARGETS = IntArray(1 shl 13) { move ->
            val from = fromOf(move)
            val direction = DIRECTIONS[directionOf(move)]
            val row = from / BOARD_SIZE + direction.dRow * countOf(move)
            val col = from % BOARD_SIZE + direction.dCol * countOf(move)
            if (row in 0 until BOARD_SIZE && col in 0 until BOARD_SIZE) row * BOARD_SIZE + col else -1
        }

        // Random numbers for the position's hash: one per square and stack, and one for the side to move.
        private val KEYS = Random(20_261_216).let { random -> LongArray(SQUARES * KEYS_PER_SQUARE) { random.nextLong() } }
        private val SIDE_KEY = Random(1_612).nextLong()
        private const val KEYS_PER_SQUARE = 2 * DipoleRules.STARTING_STACK + 1

        private fun keyOf(square: Int, stack: Int): Long =
            if (stack == 0) 0L else KEYS[square * KEYS_PER_SQUARE + stack + DipoleRules.STARTING_STACK]

        /** A move as one number: the starting square, the direction and how many checkers move. */
        private fun pack(from: Int, direction: Int, count: Int): Int = from or (direction shl 6) or (count shl 9)
        private fun fromOf(move: Int) = move and 63
        private fun directionOf(move: Int) = (move shr 6) and 7
        private fun countOf(move: Int) = move shr 9
        private fun target(from: Int, direction: Int, count: Int) = TARGETS[pack(from, direction, count)]
        private fun unpack(move: Int) =
            Move(Square(fromOf(move) / BOARD_SIZE, fromOf(move) % BOARD_SIZE), DIRECTIONS[directionOf(move)], countOf(move))

        // A table entry: the best move, the depth searched, the kind of score and the score.
        private fun entry(move: Int, depth: Int, bound: Int, score: Int): Long =
            move.toLong() or (depth.toLong() shl 13) or (bound.toLong() shl 20) or ((score + INFINITY).toLong() shl 22)
        private fun entryMove(entry: Long) = (entry and 0x1FFF).toInt()
        private fun entryDepth(entry: Long) = ((entry shr 13) and 0x7F).toInt()
        private fun entryBound(entry: Long) = ((entry shr 20) and 3).toInt()
        private fun entryScore(entry: Long) = (entry shr 22).toInt() - INFINITY

        // A win is worth more the sooner it comes. The table counts that from the position, not the root.
        private fun toTable(score: Int, ply: Int) =
            if (score > WIN - 2 * MAX_PLY) score + ply else if (score < 2 * MAX_PLY - WIN) score - ply else score
        private fun fromTable(score: Int, ply: Int) =
            if (score > WIN - 2 * MAX_PLY) score - ply else if (score < 2 * MAX_PLY - WIN) score + ply else score
    }
}
